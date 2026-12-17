package com.example.data

import android.util.Log
import com.example.model.CodeLanguage
import com.example.model.CompileResult
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "CompilerClient"
private const val WANDBOX_BASE = "https://wandbox.org/api"
private const val GODBOLT_BASE = "https://godbolt.org/api"
private const val GO_PLAYGROUND_URL = "https://go.dev/_/compile"
private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"

@JsonClass(generateAdapter = true)
data class WandboxCompilerInfo(
    val name: String,
    val language: String,
    val version: String? = null,
    @Json(name = "display-name") val displayName: String? = null
)

@JsonClass(generateAdapter = true)
data class WandboxCompileRequest(
    val compiler: String,
    val code: String,
    val stdin: String = ""
)

@JsonClass(generateAdapter = true)
data class WandboxCompileResponse(
    val status: String? = null,
    @Json(name = "program_output") val programOutput: String? = null,
    @Json(name = "program_error") val programError: String? = null,
    @Json(name = "program_message") val programMessage: String? = null,
    @Json(name = "compiler_output") val compilerOutput: String? = null,
    @Json(name = "compiler_error") val compilerError: String? = null,
    @Json(name = "compiler_message") val compilerMessage: String? = null,
    val signal: String? = null
)

class WandboxCompilerClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val requestAdapter = moshi.adapter(WandboxCompileRequest::class.java)
    private val responseAdapter = moshi.adapter(WandboxCompileResponse::class.java)
    private val listAdapter = moshi.adapter<List<WandboxCompilerInfo>>(
        Types.newParameterizedType(List::class.java, WandboxCompilerInfo::class.java)
    )

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var cachedPythonCompilers: List<String> = emptyList()

    @Volatile
    private var cachedGoCompilers: List<String> = emptyList()

    private val fallbackPythonCompilers = listOf(
        "cpython-3.13.18",
        "cpython-3.12.16",
        "cpython-3.11.18",
        "cpython-3.14.10"
    )

    private val fallbackGoCompilers = listOf(
        "go-1.24.13",
        "go-1.23.12",
        "go-1.22.8"
    )

    suspend fun compileAndRun(
        language: CodeLanguage,
        code: String,
        stdin: String = ""
    ): CompileResult = withContext(Dispatchers.IO) {
        when (language) {
            CodeLanguage.PYTHON -> compilePythonWithFailover(code, stdin)
            CodeLanguage.GO -> compileGoWithFailover(code, stdin)
        }
    }

    private fun compilePythonWithFailover(code: String, stdin: String): CompileResult {
        for (compilerId in listOf("python313", "python312")) {
            try {
                return executeOnGodbolt(CodeLanguage.PYTHON, compilerId, code, stdin)
            } catch (e: Exception) {
                Log.w(TAG, "Godbolt $compilerId failed, trying next", e)
            }
        }
        return executeOnWandbox(CodeLanguage.PYTHON, code, stdin)
    }

    private fun compileGoWithFailover(code: String, stdin: String): CompileResult {
        if (stdin.isBlank()) {
            try {
                return executeOnGoPlayground(code)
            } catch (e: Exception) {
                Log.w(TAG, "Go Playground failed, trying Wandbox", e)
            }
        }
        return try {
            executeOnWandbox(CodeLanguage.GO, code, stdin)
        } catch (e: Exception) {
            Log.w(TAG, "Wandbox Go failed, falling back to Go Playground", e)
            executeOnGoPlayground(code)
        }
    }

    private fun executeOnGodbolt(
        language: CodeLanguage,
        compilerId: String,
        code: String,
        stdin: String
    ): CompileResult {
        val startTime = System.currentTimeMillis()
        val payloadJson = JSONObject().apply {
            put("source", code)
            put("options", JSONObject().apply {
                put("compilerOptions", JSONObject().apply {
                    put("executorRequest", true)
                })
                put("executeParameters", JSONObject().apply {
                    put("args", JSONArray())
                    put("stdin", stdin)
                })
            })
        }.toString()

        val request = Request.Builder()
            .url("$GODBOLT_BASE/compiler/$compilerId/compile")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .post(payloadJson.toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val elapsed = System.currentTimeMillis() - startTime
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Godbolt returned HTTP ${response.code}")
            }

            val json = JSONObject(rawBody)
            val exitCodeInt = json.optInt("code", -1)
            val didExecute = json.optBoolean("didExecute", false)
            val timedOut = json.optBoolean("timedOut", false)

            val stdout = extractLines(json.optJSONArray("stdout"))
            val stderr = extractLines(json.optJSONArray("stderr"))
            val buildStderr = json.optJSONObject("buildResult")?.let {
                extractLines(it.optJSONArray("stderr"))
            }.orEmpty()

            if (exitCodeInt == -1 && stderr.contains("not found", ignoreCase = true)) {
                throw IllegalStateException("Compiler $compilerId not found on Godbolt")
            }

            val compilerMsg = if (!didExecute && buildStderr.isNotBlank()) buildStderr else ""
            val finalStderr = buildString {
                if (stderr.isNotBlank()) append(stderr)
                if (timedOut) {
                    if (isNotEmpty()) append("\n")
                    append("Execution timed out.")
                }
            }

            return CompileResult(
                language = language,
                compilerUsed = "godbolt:$compilerId",
                exitCode = exitCodeInt.toString(),
                stdout = stdout,
                stderr = finalStderr,
                compilerMessage = compilerMsg,
                durationMs = elapsed,
                isSuccess = exitCodeInt == 0 && !timedOut && compilerMsg.isBlank()
            )
        }
    }

    private fun extractLines(array: JSONArray?): String {
        if (array == null || array.length() == 0) return ""
        return buildString {
            for (i in 0 until array.length()) {
                val line = array.optJSONObject(i)?.optString("text").orEmpty()
                if (i > 0) append("\n")
                append(line)
            }
        }
    }

    private fun executeOnGoPlayground(code: String): CompileResult {
        val startTime = System.currentTimeMillis()
        val formBody = FormBody.Builder()
            .add("version", "2")
            .add("body", code)
            .add("withVet", "true")
            .build()

        val request = Request.Builder()
            .url(GO_PLAYGROUND_URL)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .post(formBody)
            .build()

        client.newCall(request).execute().use { response ->
            val elapsed = System.currentTimeMillis() - startTime
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Go Playground returned HTTP ${response.code}")
            }

            val json = JSONObject(rawBody)
            val errors = json.optString("Errors", "")
            val events = json.optJSONArray("Events")
            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            if (events != null) {
                for (i in 0 until events.length()) {
                    val ev = events.optJSONObject(i) ?: continue
                    val msg = ev.optString("Message", "")
                    val kind = ev.optString("Kind", "stdout")
                    if (kind == "stderr") {
                        stderrBuilder.append(msg)
                    } else {
                        stdoutBuilder.append(msg)
                    }
                }
            }

            val hasError = errors.isNotBlank()
            return CompileResult(
                language = CodeLanguage.GO,
                compilerUsed = "go-playground (go1.x)",
                exitCode = if (hasError) "1" else "0",
                stdout = stdoutBuilder.toString().trimEnd('\n'),
                stderr = stderrBuilder.toString().trimEnd('\n'),
                compilerMessage = errors,
                durationMs = elapsed,
                isSuccess = !hasError
            )
        }
    }

    private fun resolveWandboxCandidates(language: CodeLanguage): List<String> {
        val cached = when (language) {
            CodeLanguage.PYTHON -> cachedPythonCompilers
            CodeLanguage.GO -> cachedGoCompilers
        }
        if (cached.isNotEmpty()) return cached

        try {
            val request = Request.Builder()
                .url("$WANDBOX_BASE/list.json")
                .header("User-Agent", USER_AGENT)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val allCompilers = listAdapter.fromJson(body).orEmpty()

                    val py = allCompilers
                        .filter {
                            it.language.equals("Python", ignoreCase = true) &&
                                it.name.startsWith("cpython-3.", ignoreCase = true) &&
                                !it.name.contains("head", ignoreCase = true)
                        }
                        .sortedWith(compareByDescending { parseSemver(it.name.removePrefix("cpython-")) })
                        .map { it.name }

                    val go = allCompilers
                        .filter {
                            it.language.equals("Go", ignoreCase = true) &&
                                it.name.startsWith("go-1.", ignoreCase = true) &&
                                !it.name.contains("head", ignoreCase = true)
                        }
                        .sortedWith(compareByDescending { parseSemver(it.name.removePrefix("go-")) })
                        .map { it.name }

                    if (py.isNotEmpty()) cachedPythonCompilers = py
                    if (go.isNotEmpty()) cachedGoCompilers = go
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to fetch compiler list from Wandbox, using fallbacks", e)
        }

        return when (language) {
            CodeLanguage.PYTHON -> cachedPythonCompilers.ifEmpty { fallbackPythonCompilers }
            CodeLanguage.GO -> cachedGoCompilers.ifEmpty { fallbackGoCompilers }
        }
    }

    private fun parseSemver(versionStr: String): Long {
        val parts = versionStr.split('.').mapNotNull { it.toLongOrNull() }
        val major = parts.getOrElse(0) { 0L }
        val minor = parts.getOrElse(1) { 0L }
        val patch = parts.getOrElse(2) { 0L }
        return major * 1_000_000L + minor * 1_000L + patch
    }

    private fun executeOnWandbox(
        language: CodeLanguage,
        code: String,
        stdin: String
    ): CompileResult {
        val candidates = resolveWandboxCandidates(language)
        var lastException: Exception? = null

        for (compilerName in candidates.take(3)) {
            try {
                val startTime = System.currentTimeMillis()
                val payload = requestAdapter.toJson(
                    WandboxCompileRequest(
                        compiler = compilerName,
                        code = code,
                        stdin = stdin
                    )
                )
                val request = Request.Builder()
                    .url("$WANDBOX_BASE/compile.json")
                    .header("User-Agent", USER_AGENT)
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val elapsed = System.currentTimeMillis() - startTime
                    val rawBody = response.body?.string().orEmpty()

                    if (response.code == 400 || response.code == 404 || rawBody.contains("Unknown compiler")) {
                        lastException = IllegalStateException("Compiler $compilerName unavailable (${response.code})")
                        return@use
                    }

                    if (!response.isSuccessful) {
                        throw IllegalStateException("Compiler server returned HTTP ${response.code}")
                    }

                    val parsed = responseAdapter.fromJson(rawBody)
                        ?: throw IllegalStateException("Invalid response from compiler server")

                    if (parsed.programError?.contains("catatonit") == true) {
                        lastException = IllegalStateException("Runner $compilerName broken on Wandbox")
                        return@use
                    }

                    val compilerMsg = listOfNotNull(
                        parsed.compilerError?.takeIf { it.isNotBlank() },
                        parsed.compilerOutput?.takeIf { it.isNotBlank() },
                        parsed.compilerMessage?.takeIf { it.isNotBlank() }
                    ).distinct().joinToString("\n")

                    val stdout = parsed.programOutput.orEmpty().ifBlank {
                        if (parsed.programError.isNullOrBlank()) parsed.programMessage.orEmpty() else ""
                    }
                    val stderr = buildString {
                        if (!parsed.programError.isNullOrBlank()) append(parsed.programError)
                        if (!parsed.signal.isNullOrBlank()) {
                            if (isNotEmpty()) append("\n")
                            append("Signal: ${parsed.signal}")
                        }
                    }

                    val exitCode = parsed.status ?: if (compilerMsg.isNotBlank()) "1" else "0"
                    val isSuccess = exitCode == "0" && parsed.compilerError.isNullOrBlank()

                    return CompileResult(
                        language = language,
                        compilerUsed = compilerName,
                        exitCode = exitCode,
                        stdout = stdout,
                        stderr = stderr,
                        compilerMessage = compilerMsg,
                        durationMs = elapsed,
                        isSuccess = isSuccess
                    )
                }
            } catch (e: Exception) {
                lastException = e
                Log.w(TAG, "Wandbox attempt with $compilerName failed", e)
            }
        }

        throw lastException ?: IllegalStateException("Unable to reach Python/Go compiler backend.")
    }
}
