package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import com.example.model.CodeLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ScreenshotModifierRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ModifiedScreenshotCode(
    val detectedScreenTitle: String,
    val detectedScreenSummary: String,
    val modificationsApplied: List<String>,
    val targetLanguage: CodeLanguage,
    val modifiedCode: String
)

class ScreenshotModifierRepository {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "detectedScreenTitle" to Schema.string(
                description = "Short title describing the app screen shown in the screenshot"
            ),
            "detectedScreenSummary" to Schema.string(
                description = "Concise summary of the layout, components, and purpose observed in the screenshot"
            ),
            "modificationsApplied" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 bullet points listing the concrete UI and code upgrades applied"
            ),
            "modifiedCode" to Schema.string(
                description = "Complete, clean, well-formatted, syntactically valid runnable source code in the requested target language recreating and modifying the app page"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = this@ScreenshotModifierRepository.responseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            """
            You are an expert UI reverse-engineer and senior Python & Go software architect inside the Ammar Hacker IDE.
            Given an app screenshot and modification instructions:
            1. Carefully inspect every visible UI section, navigation bar, card, button, input field, text label, and color palette in the screenshot.
            2. Design an upgraded, modernized, modified version of that exact page based on the user's modification request.
            3. Output complete, clean, runnable code in the requested language:
               - For Python: produce a self-contained runnable Python script that defines the modified page's structured UI/HTML+CSS layout (or Python UI component tree) AND includes a clean main entry point that prints the rendered component tree / HTML preview summary so it executes cleanly in a standard Python 3 runtime without missing third-party packages.
               - For Go: produce a complete `package main` Go program using only the Go standard library (`fmt`, `html/template`, `strings`, `net/http` handlers if helpful) that builds the modified page UI and prints the rendered structure/summary in `main()` so it compiles and runs cleanly with zero external dependencies.
            4. Keep code well-indented, readable, and realistic so when typed line-by-line it looks crisp.
            """.trimIndent()
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri, maxDimension: Int = 1280): Bitmap =
        withContext(Dispatchers.IO) {
            val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    ?: context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                    ?: throw IllegalArgumentException("Could not decode selected screenshot")
            }

            val width = rawBitmap.width
            val height = rawBitmap.height
            if (width <= maxDimension && height <= maxDimension) {
                return@withContext rawBitmap
            }

            val scale = minOf(
                maxDimension.toFloat() / width.toFloat(),
                maxDimension.toFloat() / height.toFloat()
            )
            val targetW = (width * scale).toInt().coerceAtLeast(1)
            val targetH = (height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
        }

    suspend fun analyzeAndModifyScreenshot(
        bitmap: Bitmap,
        targetLanguage: CodeLanguage,
        modificationInstruction: String,
        onStreamProgress: (Int) -> Unit
    ): ModifiedScreenshotCode {
        val instruction = modificationInstruction.trim().ifBlank {
            "Redesign and modernize this app page with cleaner hierarchy, dark cyber-pro aesthetics, improved spacing, and interactive action handlers."
        }

        val promptContent = content {
            image(bitmap)
            text(
                """
                Analyze the uploaded app screenshot and generate modified ${targetLanguage.displayName} code for this page.
                User Modification Request: $instruction
                Target Language: ${targetLanguage.displayName} (${targetLanguage.fileName})
                Ensure the generated code recreates the page structure from the screenshot with the requested modifications applied, and runs cleanly in a standard ${targetLanguage.displayName} environment.
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI model returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val title = json.optString("detectedScreenTitle", "Modified App Page")
        val summary = json.optString("detectedScreenSummary", "Analyzed UI layout from screenshot.")
        val modsArray = json.optJSONArray("modificationsApplied")
        val mods = buildList {
            if (modsArray != null) {
                for (i in 0 until modsArray.length()) {
                    val item = modsArray.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        val code = json.optString("modifiedCode", "")
        if (code.isBlank()) {
            throw IllegalStateException("AI model did not return modified code.")
        }

        return ModifiedScreenshotCode(
            detectedScreenTitle = title,
            detectedScreenSummary = summary,
            modificationsApplied = mods,
            targetLanguage = targetLanguage,
            modifiedCode = code
        )
    }
}
