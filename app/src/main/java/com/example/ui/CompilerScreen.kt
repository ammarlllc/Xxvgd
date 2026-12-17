package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CodeLanguage
import com.example.model.ExecutionUiState
import com.example.model.TypingSpeed
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.DeepCyan
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceLow
import com.example.ui.theme.ObsidianSurfaceMid
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.HackerIdeUiState

@Composable
fun CompilerScreen(
    state: HackerIdeUiState,
    onSelectLanguage: (CodeLanguage) -> Unit,
    onCodeEdited: (String) -> Unit,
    onSmartPaste: (String?) -> Unit,
    onToggleHumanType: (Boolean) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleStdin: () -> Unit,
    onStdinChanged: (String) -> Unit,
    onRunCode: () -> Unit,
    onClearEditor: () -> Unit,
    onResetCode: () -> Unit,
    onTogglePauseTyping: () -> Unit,
    onFinishTyping: () -> Unit,
    onStopTyping: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val activeAccent by animateColorAsState(
        targetValue = if (state.activeLanguage == CodeLanguage.PYTHON) NeonEmerald else CyberCyan,
        label = "accentColor"
    )
    val mainScrollState = rememberScrollState()
    val editorVerticalScroll = rememberScrollState()
    val editorHorizontalScroll = rememberScrollState()

    val codeLines = remember(state.currentCode) {
        state.currentCode.split('\n').ifEmpty { listOf("") }
    }

    // Auto-scroll editor to follow human-like live typing
    LaunchedEffect(state.typingStatus.currentLine, state.typingStatus.isTyping) {
        if (state.typingStatus.isTyping && editorVerticalScroll.maxValue > 0) {
            val targetScroll = (editorVerticalScroll.maxValue *
                (state.typingStatus.currentLine.toFloat() / state.typingStatus.totalLines.coerceAtLeast(1)))
                .toInt()
            editorVerticalScroll.animateScrollTo(targetScroll)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(mainScrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Language Switcher (Python & Go) + Speed/Mode Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CodeLanguage.entries.forEach { language ->
                val isSelected = state.activeLanguage == language
                val langColor = if (language == CodeLanguage.PYTHON) NeonEmerald else CyberCyan
                val containerColor = when {
                    isSelected && language == CodeLanguage.PYTHON -> DeepEmerald
                    isSelected && language == CodeLanguage.GO -> DeepCyan
                    else -> ObsidianSurfaceMid
                }

                Surface(
                    onClick = { onSelectLanguage(language) },
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) langColor else SteelBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lang_tab_${language.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) langColor else TextMuted)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${language.displayName} (${language.fileName})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) langColor else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2. Action Toolbar (Smart Paste, Live Type toggle, Speed, Stdin, Reset, Clear)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = { onSmartPaste(clipboard.getText()?.text) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = ObsidianSurfaceHigh,
                    contentColor = activeAccent
                ),
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("smart_paste_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPasteGo,
                    contentDescription = stringResource(R.string.smart_paste),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.smart_paste),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            FilterChip(
                selected = state.humanTypeOnPasteEnabled,
                onClick = { onToggleHumanType(!state.humanTypeOnPasteEnabled) },
                label = {
                    Text(
                        text = stringResource(R.string.human_type_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = activeAccent.copy(alpha = 0.16f),
                    selectedLabelColor = activeAccent,
                    selectedLeadingIconColor = activeAccent
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("human_type_toggle")
            )

            OutlinedButton(
                onClick = onCycleSpeed,
                border = BorderStroke(1.dp, SteelBorder),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("typing_speed_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Typing speed",
                    tint = AmberWarning,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = state.typingSpeed.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }

            FilterChip(
                selected = state.showStdinBox,
                onClick = onToggleStdin,
                label = { Text("stdin") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ObsidianSurfaceHigh,
                    selectedLabelColor = CyberCyan
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("stdin_toggle")
            )

            IconButton(
                onClick = onResetCode,
                modifier = Modifier.testTag("reset_code_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Load starter template",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onClearEditor,
                modifier = Modifier.testTag("clear_editor_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.clear_editor),
                    tint = CrimsonError,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 3. Human-Like Live Typing Status HUD
        AnimatedVisibility(visible = state.typingStatus.isTyping) {
            LiveTypingHudCard(
                currentLine = state.typingStatus.currentLine,
                totalLines = state.typingStatus.totalLines,
                progress = state.typingStatus.progress,
                isPaused = state.typingStatus.isPaused,
                sourceLabel = state.typingStatus.sourceLabel,
                accentColor = activeAccent,
                onTogglePause = onTogglePauseTyping,
                onFinishNow = onFinishTyping,
                onStop = onStopTyping
            )
        }

        // 4. Cyber Code Editor with Line Numbers & Syntax Highlighting
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            border = BorderStroke(
                width = 1.dp,
                color = if (state.typingStatus.isTyping) activeAccent.copy(alpha = 0.7f) else SteelBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                // Editor Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurfaceMid)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(CrimsonError))
                        Box(Modifier.size(9.dp).clip(CircleShape).background(AmberWarning))
                        Box(Modifier.size(9.dp).clip(CircleShape).background(NeonEmerald))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "~/ammar_hacker/${state.activeLanguage.fileName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "${codeLines.size} lines",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                // Editor Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 330.dp)
                        .verticalScroll(editorVerticalScroll)
                        .padding(vertical = 10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Line Numbers Column
                        Column(
                            modifier = Modifier
                                .width(42.dp)
                                .padding(end = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            codeLines.forEachIndexed { idx, _ ->
                                val lineNumber = idx + 1
                                val isActiveTypingLine =
                                    state.typingStatus.isTyping && state.typingStatus.currentLine == lineNumber
                                Text(
                                    text = "$lineNumber",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = if (isActiveTypingLine) activeAccent else TextMuted,
                                        fontWeight = if (isActiveTypingLine) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }

                        // Vertical divider
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height((codeLines.size * 20).coerceAtLeast(220).dp)
                                .background(SteelBorder.copy(alpha = 0.6f))
                        )

                        // Editable Syntax-Highlighted Code Field
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(editorHorizontalScroll)
                                .padding(horizontal = 10.dp)
                        ) {
                            val visualTransformation = remember(state.activeLanguage) {
                                CodeSyntaxVisualTransformation(state.activeLanguage)
                            }
                            if (state.currentCode.isEmpty()) {
                                Text(
                                    text = "// Paste ${state.activeLanguage.displayName} code here — watch it type 1-by-1...",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = TextMuted
                                    )
                                )
                            }
                            BasicTextField(
                                value = state.currentCode,
                                onValueChange = onCodeEdited,
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = TextPrimary
                                ),
                                cursorBrush = SolidColor(activeAccent),
                                visualTransformation = visualTransformation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 220.dp)
                                    .testTag("code_editor_input")
                            )
                        }
                    }
                }
            }
        }

        // 5. Optional Standard Input (stdin) Field
        AnimatedVisibility(visible = state.showStdinBox) {
            OutlinedTextField(
                value = state.stdinText,
                onValueChange = onStdinChanged,
                label = { Text(stringResource(R.string.stdin_label)) },
                placeholder = { Text("Enter input lines passed to program...") },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    color = TextPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = activeAccent,
                    unfocusedBorderColor = SteelBorder,
                    focusedContainerColor = ObsidianSurfaceLow,
                    unfocusedContainerColor = ObsidianSurfaceLow
                ),
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stdin_input")
            )
        }

        // 6. Compile & Run Primary CTA
        val isRunning = state.executionState is ExecutionUiState.Running
        Button(
            onClick = onRunCode,
            enabled = !isRunning,
            colors = ButtonDefaults.buttonColors(
                containerColor = activeAccent,
                contentColor = ObsidianBg,
                disabledContainerColor = activeAccent.copy(alpha = 0.4f),
                disabledContentColor = ObsidianBg
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("run_code_button")
        ) {
            if (isRunning) {
                CircularProgressIndicator(
                    color = ObsidianBg,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Compiling & Executing ${state.activeLanguage.displayName}...",
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "COMPILE & RUN ${state.activeLanguage.displayName.uppercase()}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        // 7. Terminal Output Console
        TerminalConsoleCard(
            executionState = state.executionState,
            accentColor = activeAccent,
            onCopyOutput = { text ->
                clipboard.setText(AnnotatedString(text))
            }
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LiveTypingHudCard(
    currentLine: Int,
    totalLines: Int,
    progress: Float,
    isPaused: Boolean,
    sourceLabel: String,
    accentColor: Color,
    onTogglePause: () -> Unit,
    onFinishNow: () -> Unit,
    onStop: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceHigh,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_typing_hud")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .alpha(if (isPaused) 0.4f else pulseAlpha)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = if (isPaused) "PAUSED • $sourceLabel" else "HUMAN TYPING • $sourceLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                }
                Text(
                    text = "Line $currentLine / $totalLines",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                color = accentColor,
                trackColor = ObsidianBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    border = BorderStroke(1.dp, SteelBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pause_resume_typing_button")
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.AutoMirrored.Rounded.PlaylistPlay else Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isPaused) stringResource(R.string.resume_typing) else stringResource(R.string.pause_typing),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                OutlinedButton(
                    onClick = onFinishNow,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("finish_typing_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.finish_typing),
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                }

                IconButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("stop_typing_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.stop_typing),
                        tint = CrimsonError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TerminalConsoleCard(
    executionState: ExecutionUiState,
    accentColor: Color,
    onCopyOutput: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurfaceLow,
        border = BorderStroke(1.dp, SteelBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("terminal_output_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.output_console),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                if (executionState is ExecutionUiState.Completed) {
                    val result = executionState.result
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (result.isSuccess) DeepEmerald else DeepCrimson,
                            border = BorderStroke(
                                1.dp,
                                if (result.isSuccess) NeonEmerald.copy(alpha = 0.6f) else CrimsonError.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (result.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (result.isSuccess) NeonEmerald else CrimsonError,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "EXIT ${result.exitCode} • ${result.durationMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (result.isSuccess) NeonEmerald else CrimsonError
                                )
                            }
                        }

                        val copyableText = listOf(result.compilerMessage, result.stdout, result.stderr)
                            .filter { it.isNotBlank() }
                            .joinToString("\n")

                        if (copyableText.isNotBlank()) {
                            IconButton(
                                onClick = { onCopyOutput(copyableText) },
                                modifier = Modifier.testTag("copy_output_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy terminal output",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            when (executionState) {
                ExecutionUiState.Idle -> {
                    Text(
                        text = "Ready. Tap COMPILE & RUN to execute Python or Go code on the live sandbox.",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }

                is ExecutionUiState.Running -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = executionState.compilerName,
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberWarning
                        )
                    }
                }

                is ExecutionUiState.Completed -> {
                    val res = executionState.result
                    Text(
                        text = "Compiler: ${res.compilerUsed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    if (res.compilerMessage.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(DeepCrimson.copy(alpha = 0.55f))
                                .border(1.dp, CrimsonError.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = res.compilerMessage,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = CrimsonError
                                )
                            )
                        }
                    }

                    if (res.stdout.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBg)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = res.stdout,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = NeonEmerald
                                )
                            )
                        }
                    }

                    if (res.stderr.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(DeepCrimson.copy(alpha = 0.4f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = res.stderr,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = CrimsonError
                                )
                            )
                        }
                    }

                    if (res.stdout.isBlank() && res.stderr.isBlank() && res.compilerMessage.isBlank()) {
                        Text(
                            text = "(Program finished with no output)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                }

                is ExecutionUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DeepCrimson.copy(alpha = 0.5f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = executionState.message,
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonError
                        )
                    }
                }
            }
        }
    }
}
