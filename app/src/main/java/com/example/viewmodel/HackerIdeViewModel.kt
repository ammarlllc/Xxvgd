package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ModifiedScreenshotCode
import com.example.data.ScreenshotModifierRepository
import com.example.data.WandboxCompilerClient
import com.example.model.CodeLanguage
import com.example.model.CodeSnippet
import com.example.model.ExecutionUiState
import com.example.model.TypingSpeed
import com.example.model.TypingStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val TAG = "HackerIdeViewModel"

sealed interface ScreenshotUiState {
    data object Idle : ScreenshotUiState
    data class Generating(val charsReceived: Int) : ScreenshotUiState
    data class Success(val result: ModifiedScreenshotCode) : ScreenshotUiState
    data class Error(val message: String) : ScreenshotUiState
}

data class HackerIdeUiState(
    val activeLanguage: CodeLanguage = CodeLanguage.PYTHON,
    val codeBuffers: Map<CodeLanguage, String> = mapOf(
        CodeLanguage.PYTHON to CodeLanguage.PYTHON.defaultCode,
        CodeLanguage.GO to CodeLanguage.GO.defaultCode
    ),
    val stdinText: String = "",
    val showStdinBox: Boolean = false,
    val humanTypeOnPasteEnabled: Boolean = true,
    val typingSpeed: TypingSpeed = TypingSpeed.HUMAN,
    val typingStatus: TypingStatus = TypingStatus(),
    val executionState: ExecutionUiState = ExecutionUiState.Idle,
    val selectedScreenshotUri: Uri? = null,
    val selectedScreenshotBitmap: Bitmap? = null,
    val screenshotTargetLanguage: CodeLanguage = CodeLanguage.PYTHON,
    val modificationInstruction: String = "",
    val screenshotUiState: ScreenshotUiState = ScreenshotUiState.Idle,
    val statusToastMessage: String? = null,
    // Prank Showcase + Side Compiler state
    val isPrankScreenMode: Boolean = true,
    val isSideCompilerOpen: Boolean = false,
    val displayedCoins: Long = 17L,
    val isCoinsBoosting: Boolean = false
) {
    val currentCode: String
        get() = codeBuffers[activeLanguage].orEmpty()
}

class HackerIdeViewModel(
    private val compilerClient: WandboxCompilerClient = WandboxCompilerClient(),
    private val screenshotRepo: ScreenshotModifierRepository = ScreenshotModifierRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HackerIdeUiState())
    val uiState: StateFlow<HackerIdeUiState> = _uiState.asStateFlow()

    private var typingJob: Job? = null
    private var pendingTargetFullText: String = ""
    private var pendingLanguage: CodeLanguage = CodeLanguage.PYTHON

    fun clearToastMessage() {
        _uiState.update { it.copy(statusToastMessage = null) }
    }

    fun selectLanguage(language: CodeLanguage) {
        if (_uiState.value.activeLanguage == language) return
        if (_uiState.value.typingStatus.isTyping) {
            finishTypingInstantly()
        }
        _uiState.update {
            it.copy(
                activeLanguage = language,
                executionState = ExecutionUiState.Idle
            )
        }
    }

    fun toggleHumanTypeOnPaste(enabled: Boolean) {
        _uiState.update { it.copy(humanTypeOnPasteEnabled = enabled) }
    }

    fun setTypingSpeed(speed: TypingSpeed) {
        _uiState.update { it.copy(typingSpeed = speed) }
    }

    fun toggleStdinBox() {
        _uiState.update { it.copy(showStdinBox = !it.showStdinBox) }
    }

    fun updateStdin(input: String) {
        _uiState.update { it.copy(stdinText = input) }
    }

    fun clearEditor() {
        stopTyping()
        val lang = _uiState.value.activeLanguage
        _uiState.update { state ->
            state.copy(
                codeBuffers = state.codeBuffers + (lang to ""),
                executionState = ExecutionUiState.Idle
            )
        }
    }

    fun resetToStarterCode() {
        val lang = _uiState.value.activeLanguage
        startHumanTyping(
            targetCode = lang.defaultCode,
            language = lang,
            replaceAll = true,
            sourceLabel = "Starter ${lang.displayName}"
        )
    }

    /**
     * Called whenever the TextField text changes.
     * Detects large clipboard pastes (>= 10 new characters or multi-line paste)
     * when Human-Type Paste mode is enabled, and animates the pasted code
     * line-by-line & character-by-character so it looks like a human coder typing live.
     */
    fun onEditorTextEdited(newText: String) {
        val currentState = _uiState.value
        val lang = currentState.activeLanguage
        val oldText = currentState.codeBuffers[lang].orEmpty()

        // If typing animation is running and user edits manually, accept the manual edit cleanly
        if (currentState.typingStatus.isTyping) {
            stopTyping()
            _uiState.update { it.copy(codeBuffers = it.codeBuffers + (lang to newText)) }
            return
        }

        val addedChars = newText.length - oldText.length
        val looksLikePaste = currentState.humanTypeOnPasteEnabled &&
            addedChars >= 10 &&
            (newText.count { it == '\n' } > oldText.count { it == '\n' } || addedChars >= 18)

        if (looksLikePaste) {
            // Find common prefix & suffix to isolate the exact pasted block
            val prefixLen = commonPrefixLength(oldText, newText)
            val suffixLen = commonSuffixLength(oldText, newText, prefixLen)
            val prefix = newText.substring(0, prefixLen)
            val pastedChunk = newText.substring(prefixLen, newText.length - suffixLen)
            val suffix = newText.substring(newText.length - suffixLen)

            startHumanTypingSegment(
                prefix = prefix,
                typedSegment = pastedChunk,
                suffix = suffix,
                language = lang,
                sourceLabel = "Live Paste"
            )
        } else {
            _uiState.update { it.copy(codeBuffers = it.codeBuffers + (lang to newText)) }
        }
    }

    fun pasteFromClipboardHumanStyle(clipboardText: String?, replaceAll: Boolean = false) {
        val text = clipboardText?.takeIf { it.isNotBlank() }
        if (text == null) {
            _uiState.update { it.copy(statusToastMessage = "Clipboard is empty — copy some Python or Go code first.") }
            return
        }

        val lang = _uiState.value.activeLanguage
        val existing = _uiState.value.currentCode
        if (replaceAll || existing.isBlank()) {
            startHumanTyping(
                targetCode = text,
                language = lang,
                replaceAll = true,
                sourceLabel = "Clipboard Paste"
            )
        } else {
            val prefix = if (existing.endsWith("\n")) existing else "$existing\n"
            startHumanTypingSegment(
                prefix = prefix,
                typedSegment = text,
                suffix = "",
                language = lang,
                sourceLabel = "Clipboard Paste"
            )
        }
    }

    fun loadSnippetWithHumanTyping(snippet: CodeSnippet) {
        _uiState.update {
            it.copy(
                activeLanguage = snippet.language,
                executionState = ExecutionUiState.Idle
            )
        }
        startHumanTyping(
            targetCode = snippet.code,
            language = snippet.language,
            replaceAll = true,
            sourceLabel = snippet.title
        )
    }

    fun startHumanTyping(
        targetCode: String,
        language: CodeLanguage,
        replaceAll: Boolean = true,
        sourceLabel: String = "Auto Typer"
    ) {
        val prefix = if (replaceAll) "" else _uiState.value.codeBuffers[language].orEmpty()
        startHumanTypingSegment(
            prefix = prefix,
            typedSegment = targetCode,
            suffix = "",
            language = language,
            sourceLabel = sourceLabel
        )
    }

    private fun startHumanTypingSegment(
        prefix: String,
        typedSegment: String,
        suffix: String,
        language: CodeLanguage,
        sourceLabel: String
    ) {
        typingJob?.cancel()
        pendingLanguage = language
        pendingTargetFullText = prefix + typedSegment + suffix

        val totalLines = typedSegment.lines().size.coerceAtLeast(1)
        val totalChars = typedSegment.length

        // Set editor initially to prefix + suffix before animating typedSegment line-by-line
        _uiState.update { state ->
            state.copy(
                activeLanguage = language,
                codeBuffers = state.codeBuffers + (language to (prefix + suffix)),
                typingStatus = TypingStatus(
                    isTyping = true,
                    isPaused = false,
                    currentLine = 1,
                    totalLines = totalLines,
                    charsTyped = 0,
                    totalChars = totalChars,
                    sourceLabel = sourceLabel
                )
            )
        }

        typingJob = viewModelScope.launch {
            val builder = StringBuilder()
            var lineNum = 1
            var charIndex = 0
            val lines = typedSegment.split('\n')

            for ((idx, line) in lines.withIndex()) {
                // Lead-in whitespace indentation types slightly faster like IDE auto-indent
                val leadingSpaces = line.takeWhile { it == ' ' || it == '\t' }
                val remainder = line.drop(leadingSpaces.length)

                if (leadingSpaces.isNotEmpty()) {
                    while (_uiState.value.typingStatus.isPaused) {
                        delay(80L)
                    }
                    builder.append(leadingSpaces)
                    charIndex += leadingSpaces.length
                    _uiState.update { state ->
                        state.copy(
                            codeBuffers = state.codeBuffers + (language to (prefix + builder.toString() + suffix)),
                            typingStatus = state.typingStatus.copy(
                                currentLine = lineNum,
                                charsTyped = charIndex
                            )
                        )
                    }
                    delay(24L)
                }

                for (ch in remainder) {
                    while (_uiState.value.typingStatus.isPaused) {
                        delay(80L)
                    }

                    builder.append(ch)
                    charIndex++

                    _uiState.update { state ->
                        state.copy(
                            codeBuffers = state.codeBuffers + (language to (prefix + builder.toString() + suffix)),
                            typingStatus = state.typingStatus.copy(
                                currentLine = lineNum,
                                charsTyped = charIndex
                            )
                        )
                    }

                    val speed = _uiState.value.typingSpeed
                    val baseDelay = Random.nextLong(speed.minCharMs, speed.maxCharMs + 1)
                    val extraPause = when (ch) {
                        '(', ')', '{', '}', '[', ']', ':', '=', ';' -> speed.punctuationPauseMs
                        else -> 0L
                    }
                    delay(baseDelay + extraPause)
                }

                if (idx < lines.lastIndex) {
                    while (_uiState.value.typingStatus.isPaused) {
                        delay(80L)
                    }
                    builder.append('\n')
                    charIndex++
                    lineNum++

                    _uiState.update { state ->
                        state.copy(
                            codeBuffers = state.codeBuffers + (language to (prefix + builder.toString() + suffix)),
                            typingStatus = state.typingStatus.copy(
                                currentLine = lineNum,
                                charsTyped = charIndex
                            )
                        )
                    }
                    delay(_uiState.value.typingSpeed.linePauseMs)
                }
            }

            _uiState.update { state ->
                state.copy(
                    codeBuffers = state.codeBuffers + (language to pendingTargetFullText),
                    typingStatus = TypingStatus()
                )
            }
        }
    }

    fun togglePauseTyping() {
        _uiState.update { state ->
            if (!state.typingStatus.isTyping) state
            else state.copy(
                typingStatus = state.typingStatus.copy(isPaused = !state.typingStatus.isPaused)
            )
        }
    }

    fun finishTypingInstantly() {
        typingJob?.cancel()
        typingJob = null
        val target = pendingTargetFullText
        val lang = pendingLanguage
        if (target.isNotEmpty()) {
            _uiState.update { state ->
                state.copy(
                    codeBuffers = state.codeBuffers + (lang to target),
                    typingStatus = TypingStatus()
                )
            }
        } else {
            _uiState.update { it.copy(typingStatus = TypingStatus()) }
        }
    }

    fun stopTyping() {
        typingJob?.cancel()
        typingJob = null
        _uiState.update { it.copy(typingStatus = TypingStatus()) }
    }

    private var coinAnimJob: Job? = null

    fun setPrankScreenMode(enabled: Boolean) {
        _uiState.update { it.copy(isPrankScreenMode = enabled) }
    }

    fun toggleSideCompiler(open: Boolean) {
        _uiState.update { it.copy(isSideCompilerOpen = open) }
    }

    fun resetPrankCoins() {
        coinAnimJob?.cancel()
        _uiState.update {
            it.copy(
                displayedCoins = 17L,
                isCoinsBoosting = false
            )
        }
    }

    fun runCurrentCode() {
        val state = _uiState.value
        if (state.typingStatus.isTyping) {
            finishTypingInstantly()
        }
        val lang = _uiState.value.activeLanguage
        val code = _uiState.value.currentCode
        val stdin = _uiState.value.stdinText

        if (code.isBlank()) {
            _uiState.update {
                it.copy(executionState = ExecutionUiState.Error("Editor is empty. Paste or write ${lang.displayName} code first."))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(executionState = ExecutionUiState.Running(lang, "Connecting to ${lang.displayName} sandbox..."))
            }
            try {
                val result = compilerClient.compileAndRun(
                    language = lang,
                    code = code,
                    stdin = stdin
                )
                _uiState.update { it.copy(executionState = ExecutionUiState.Completed(result)) }

                if (result.isSuccess && _uiState.value.isPrankScreenMode) {
                    val target = computeTargetCoins(_uiState.value.displayedCoins, result.stdout)
                    animateCoinsTo(target)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Compile/run failed", e)
                _uiState.update {
                    it.copy(
                        executionState = ExecutionUiState.Error(
                            e.localizedMessage ?: "Failed to compile and run ${lang.displayName} code."
                        )
                    )
                }
            }
        }
    }

    private fun computeTargetCoins(current: Long, stdout: String): Long {
        val explicitMatch = Regex("""(?:COINS|coins)\s*[:=]\s*(\d+)""").find(stdout)
        val explicitVal = explicitMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
        if (explicitVal != null && explicitVal > 0L) {
            return if (explicitVal > current) explicitVal else current + explicitVal
        }
        val anyBigNum = Regex("""\b(\d{3,9})\b""").findAll(stdout)
            .mapNotNull { it.groupValues.getOrNull(1)?.toLongOrNull() }
            .maxOrNull()
        if (anyBigNum != null && anyBigNum > current) {
            return anyBigNum
        }
        return current + 125_000L
    }

    private fun animateCoinsTo(targetCoins: Long) {
        coinAnimJob?.cancel()
        val startCoins = _uiState.value.displayedCoins
        if (targetCoins <= startCoins) return

        coinAnimJob = viewModelScope.launch {
            _uiState.update { it.copy(isCoinsBoosting = true) }
            val steps = 42
            val totalDurationMs = 2_200L
            val stepDelay = totalDurationMs / steps
            for (step in 1..steps) {
                val t = step.toFloat() / steps.toFloat()
                // Ease-out cubic curve so coins surge fast then lock smoothly onto final figure
                val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                val value = startCoins + ((targetCoins - startCoins) * eased).toLong()
                _uiState.update { it.copy(displayedCoins = value) }
                delay(stepDelay)
            }
            _uiState.update {
                it.copy(
                    displayedCoins = targetCoins,
                    isCoinsBoosting = false
                )
            }
        }
    }

    // --- Screenshot-to-Modified-Code Flow ---

    fun onScreenshotSelected(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = screenshotRepo.loadScaledBitmap(context, uri)
                _uiState.update {
                    it.copy(
                        selectedScreenshotUri = uri,
                        selectedScreenshotBitmap = bitmap,
                        screenshotUiState = ScreenshotUiState.Idle
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load screenshot", e)
                _uiState.update {
                    it.copy(
                        screenshotUiState = ScreenshotUiState.Error(
                            "Unable to read selected screenshot: ${e.localizedMessage ?: "Unknown error"}"
                        )
                    )
                }
            }
        }
    }

    fun setScreenshotTargetLanguage(language: CodeLanguage) {
        _uiState.update { it.copy(screenshotTargetLanguage = language) }
    }

    fun updateModificationInstruction(instruction: String) {
        _uiState.update { it.copy(modificationInstruction = instruction) }
    }

    fun generateModifiedCodeFromScreenshot() {
        val state = _uiState.value
        val bitmap = state.selectedScreenshotBitmap
        if (bitmap == null) {
            _uiState.update {
                it.copy(screenshotUiState = ScreenshotUiState.Error("Please select an app screenshot first."))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(screenshotUiState = ScreenshotUiState.Generating(0)) }
            try {
                val result = screenshotRepo.analyzeAndModifyScreenshot(
                    bitmap = bitmap,
                    targetLanguage = state.screenshotTargetLanguage,
                    modificationInstruction = state.modificationInstruction,
                    onStreamProgress = { charCount ->
                        _uiState.update { it.copy(screenshotUiState = ScreenshotUiState.Generating(charCount)) }
                    }
                )
                _uiState.update { it.copy(screenshotUiState = ScreenshotUiState.Success(result)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Screenshot analysis timed out", e)
                _uiState.update {
                    it.copy(screenshotUiState = ScreenshotUiState.Error("AI analysis timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Screenshot analysis failed", e)
                _uiState.update {
                    it.copy(
                        screenshotUiState = ScreenshotUiState.Error(
                            e.localizedMessage ?: "Screenshot analysis failed."
                        )
                    )
                }
            }
        }
    }

    private fun commonPrefixLength(a: String, b: String): Int {
        val minLen = minOf(a.length, b.length)
        var i = 0
        while (i < minLen && a[i] == b[i]) i++
        return i
    }

    private fun commonSuffixLength(a: String, b: String, prefixLen: Int): Int {
        var i = 0
        val maxA = a.length - prefixLen
        val maxB = b.length - prefixLen
        val maxSuffix = minOf(maxA, maxB)
        while (i < maxSuffix && a[a.length - 1 - i] == b[b.length - 1 - i]) i++
        return i
    }
}
