package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CodeLanguage
import com.example.model.ExecutionUiState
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
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private const val SS_WIDTH = 623f
private const val SS_HEIGHT = 1280f
private const val SS_ASPECT = SS_WIDTH / SS_HEIGHT

@Composable
fun PrankShowcaseScreen(
    state: HackerIdeUiState,
    onToggleSideCompiler: (Boolean) -> Unit,
    onSelectLanguage: (CodeLanguage) -> Unit,
    onCodeEdited: (String) -> Unit,
    onSmartPaste: (String?) -> Unit,
    onToggleHumanType: (Boolean) -> Unit,
    onCycleSpeed: () -> Unit,
    onRunCode: () -> Unit,
    onResetCoins: () -> Unit,
    onFinishTyping: () -> Unit,
    onOpenFullIde: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = state.isSideCompilerOpen) {
        onToggleSideCompiler(false)
    }

    val picWeight by animateFloatAsState(
        targetValue = if (state.isSideCompilerOpen) 0.42f else 1f,
        animationSpec = tween(durationMillis = 320),
        label = "picWeight"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (state.isSideCompilerOpen) ObsidianBg else Color(0xFFFAF7EE))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left / Full Pane: Exact Profile Screenshot with seamless live coin overlay
            Box(
                modifier = Modifier
                    .weight(picWeight)
                    .fillMaxHeight()
                    .background(if (state.isSideCompilerOpen) ObsidianBg else Color(0xFFFAF7EE))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onToggleSideCompiler(!state.isSideCompilerOpen)
                    }
                    .testTag("prank_screenshot_surface"),
                contentAlignment = Alignment.Center
            ) {
                ScreenshotWithLiveCoins(
                    displayedCoins = state.displayedCoins,
                    isBoosting = state.isCoinsBoosting,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Right Pane: Slide-open Side Compiler (Python & Go + 1-by-1 line paste typer)
            AnimatedVisibility(
                visible = state.isSideCompilerOpen,
                enter = expandHorizontally(expandFrom = Alignment.End, animationSpec = tween(300)) + fadeIn(),
                exit = shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = tween(250)) + fadeOut(),
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
            ) {
                SideCompilerPanel(
                    state = state,
                    onClose = { onToggleSideCompiler(false) },
                    onSelectLanguage = onSelectLanguage,
                    onCodeEdited = onCodeEdited,
                    onSmartPaste = onSmartPaste,
                    onToggleHumanType = onToggleHumanType,
                    onCycleSpeed = onCycleSpeed,
                    onRunCode = onRunCode,
                    onResetCoins = onResetCoins,
                    onFinishTyping = onFinishTyping,
                    onOpenFullIde = onOpenFullIde
                )
            }
        }
    }
}

@Composable
private fun ScreenshotWithLiveCoins(
    displayedCoins: Long,
    isBoosting: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val formattedCoins = remember(displayedCoins) {
        NumberFormat.getNumberInstance(Locale.US).format(displayedCoins)
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val containerW = constraints.maxWidth.toFloat()
        val containerH = constraints.maxHeight.toFloat()
        val containerAspect = if (containerH > 0f) containerW / containerH else SS_ASPECT

        // Compute exact rendered bounds of the 720x1600 screenshot with ContentScale.Fit
        val renderedW: Float
        val renderedH: Float
        if (containerAspect > SS_ASPECT) {
            renderedH = containerH
            renderedW = renderedH * SS_ASPECT
        } else {
            renderedW = containerW
            renderedH = renderedW / SS_ASPECT
        }

        val renderedWDp = with(density) { renderedW.toDp() }
        val renderedHDp = with(density) { renderedH.toDp() }

        Box(
            modifier = Modifier
                .width(renderedWDp)
                .height(renderedHDp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.prank_profile_ss),
                contentDescription = "Profile page screenshot",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Exact pixel coordinates on 623x1280:
            // Recharge card white region x=240..558, y=340..368; '>' chevron starts at x=564
            val patchLeftPx = (renderedW * (240f / SS_WIDTH)).roundToInt()
            val patchTopPx = (renderedH * (340f / SS_HEIGHT)).roundToInt()
            val patchWidthDp = with(density) { (renderedW * ((558f - 240f) / SS_WIDTH)).toDp() }
            val patchHeightDp = with(density) { (renderedH * ((368f - 340f) / SS_HEIGHT)).toDp() }
            val coinIconSizeDp = with(density) { (renderedW * (21f / SS_WIDTH)).toDp() }
            val fontSizeSp = with(density) { (renderedW * (20f / SS_WIDTH)).toSp() }

            val coinTextColor by animateColorAsState(
                targetValue = if (isBoosting) Color(0xFFD98200) else Color(0xFF7B7F85),
                animationSpec = tween(250),
                label = "coinColor"
            )

            Row(
                modifier = Modifier
                    .offset { IntOffset(patchLeftPx, patchTopPx) }
                    .width(patchWidthDp)
                    .height(patchHeightDp)
                    .background(Color.White),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.prank_coin_icon),
                    contentDescription = "Coins",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(coinIconSizeDp)
                )
                Spacer(modifier = Modifier.width(with(density) { (renderedW * (5f / SS_WIDTH)).toDp() }))
                Text(
                    text = formattedCoins,
                    color = coinTextColor,
                    fontSize = fontSizeSp,
                    lineHeight = fontSizeSp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                            includeFontPadding = false
                        )
                    ),
                    maxLines = 1,
                    modifier = Modifier
                        .padding(end = with(density) { (renderedW * (7f / SS_WIDTH)).toDp() })
                        .testTag("prank_coin_counter")
                )
            }
        }
    }
}

@Composable
private fun SideCompilerPanel(
    state: HackerIdeUiState,
    onClose: () -> Unit,
    onSelectLanguage: (CodeLanguage) -> Unit,
    onCodeEdited: (String) -> Unit,
    onSmartPaste: (String?) -> Unit,
    onToggleHumanType: (Boolean) -> Unit,
    onCycleSpeed: () -> Unit,
    onRunCode: () -> Unit,
    onResetCoins: () -> Unit,
    onFinishTyping: () -> Unit,
    onOpenFullIde: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val activeAccent = if (state.activeLanguage == CodeLanguage.PYTHON) NeonEmerald else CyberCyan
    val panelScroll = rememberScrollState()

    Surface(
        color = ObsidianBg,
        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("side_compiler_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: Brand + Full IDE + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AMMAR HACKER",
                        style = MaterialTheme.typography.titleMedium,
                        color = activeAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "Live Compiler",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = onOpenFullIde,
                    modifier = Modifier.testTag("open_full_ide_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeveloperMode,
                        contentDescription = "Open full IDE and SS modifier",
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_side_compiler_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close compiler",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Language Switcher (PY | GO)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CodeLanguage.entries.forEach { language ->
                    val selected = state.activeLanguage == language
                    val langColor = if (language == CodeLanguage.PYTHON) NeonEmerald else CyberCyan
                    val bg = when {
                        selected && language == CodeLanguage.PYTHON -> DeepEmerald
                        selected && language == CodeLanguage.GO -> DeepCyan
                        else -> ObsidianSurfaceMid
                    }
                    Surface(
                        onClick = { onSelectLanguage(language) },
                        shape = RoundedCornerShape(10.dp),
                        color = bg,
                        border = BorderStroke(1.dp, if (selected) langColor else SteelBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("side_lang_${language.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = language.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) langColor else TextSecondary
                            )
                        }
                    }
                }
            }

            // Paste + Human-Type + Speed + Reset Coins Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = { onSmartPaste(clipboard.getText()?.text) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ObsidianSurfaceHigh,
                        contentColor = activeAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("side_smart_paste_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPasteGo,
                        contentDescription = "Smart paste",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Paste", style = MaterialTheme.typography.labelMedium)
                }

                FilterChip(
                    selected = state.humanTypeOnPasteEnabled,
                    onClick = { onToggleHumanType(!state.humanTypeOnPasteEnabled) },
                    label = { Text("1-by-1", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = activeAccent.copy(alpha = 0.16f),
                        selectedLabelColor = activeAccent,
                        selectedLeadingIconColor = activeAccent
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                OutlinedButton(
                    onClick = onCycleSpeed,
                    border = BorderStroke(1.dp, SteelBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "Speed",
                        tint = AmberWarning,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(state.typingSpeed.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }

                IconButton(
                    onClick = onResetCoins,
                    modifier = Modifier.testTag("reset_coins_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset coins to 17",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Typing status bar when pasting 1-by-1
            AnimatedVisibility(visible = state.typingStatus.isTyping) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Line ${state.typingStatus.currentLine}/${state.typingStatus.totalLines}",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeAccent
                            )
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { state.typingStatus.progress },
                                color = activeAccent,
                                trackColor = ObsidianBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                        IconButton(onClick = onFinishTyping) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = "Finish typing now",
                                tint = activeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Scrollable Editor + Output area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(panelScroll),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 260.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        val visualTransformation = remember(state.activeLanguage) {
                            CodeSyntaxVisualTransformation(state.activeLanguage)
                        }
                        BasicTextField(
                            value = state.currentCode,
                            onValueChange = onCodeEdited,
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = TextPrimary
                            ),
                            cursorBrush = SolidColor(activeAccent),
                            visualTransformation = visualTransformation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp)
                                .testTag("side_code_editor")
                        )
                    }
                }

                // Compact Terminal Output
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceLow,
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CONSOLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "Coins: ${NumberFormat.getNumberInstance(Locale.US).format(state.displayedCoins)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarning
                            )
                        }

                        when (val exec = state.executionState) {
                            ExecutionUiState.Idle -> {
                                Text(
                                    text = "Run ${state.activeLanguage.displayName} code to inject coins.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            is ExecutionUiState.Running -> {
                                Text(
                                    text = exec.compilerName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarning
                                )
                            }
                            is ExecutionUiState.Completed -> {
                                val res = exec.result
                                val outText = listOf(res.compilerMessage, res.stdout, res.stderr)
                                    .filter { it.isNotBlank() }
                                    .joinToString("\n")
                                    .ifBlank { "(exit ${res.exitCode})" }
                                Text(
                                    text = outText,
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = if (res.isSuccess) NeonEmerald else CrimsonError
                                    )
                                )
                            }
                            is ExecutionUiState.Error -> {
                                Text(
                                    text = exec.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonError
                                )
                            }
                        }
                    }
                }
            }

            // RUN CTA
            val isRunning = state.executionState is ExecutionUiState.Running
            Button(
                onClick = onRunCode,
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = activeAccent,
                    contentColor = ObsidianBg,
                    disabledContainerColor = activeAccent.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("side_run_button")
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        color = ObsidianBg,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("RUNNING...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "RUN ${state.activeLanguage.shortBadge} & BOOST COINS",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
