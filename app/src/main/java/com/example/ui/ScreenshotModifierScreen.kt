package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CodeLanguage
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.DeepCyan
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceLow
import com.example.ui.theme.ObsidianSurfaceMid
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.HackerIdeUiState
import com.example.viewmodel.ScreenshotUiState

private val QUICK_MOD_PRESETS = listOf(
    "Cyber Dark Redesign" to "Transform this page into a dark cyberpunk UI with glowing neon accents, cleaner cards, and a status header.",
    "Modern Minimalist" to "Modify this screen with minimalist spacing, high-contrast typography, and streamlined primary actions.",
    "Add Auth & Search" to "Upgrade this page by adding a search bar, filter chips, and an interactive user action bar.",
    "Dashboard Pro" to "Convert this page layout into an analytics dashboard with KPI metric tiles and structured action buttons."
)

@Composable
fun ScreenshotModifierScreen(
    state: HackerIdeUiState,
    onScreenshotPicked: (Uri) -> Unit,
    onTargetLanguageSelected: (CodeLanguage) -> Unit,
    onInstructionChanged: (String) -> Unit,
    onGenerateModifiedCode: () -> Unit,
    onTypeCodeIntoEditor: (String, CodeLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onScreenshotPicked(uri)
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Screenshot Upload Dropzone
        Surface(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (state.selectedScreenshotBitmap != null) ElectricViolet else SteelBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pick_screenshot_card")
        ) {
            if (state.selectedScreenshotBitmap != null) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        bitmap = state.selectedScreenshotBitmap.asImageBitmap(),
                        contentDescription = "Selected app screenshot preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 260.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBg)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Screenshot loaded (${state.selectedScreenshotBitmap.width}x${state.selectedScreenshotBitmap.height})",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftViolet
                        )
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = ElectricViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Change SS", color = ElectricViolet)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DeepViolet,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Screenshot,
                                contentDescription = "Upload screenshot",
                                tint = ElectricViolet,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.pick_screenshot),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Drop any mobile or web app screenshot. AI will inspect its layout, redesign the page, and generate runnable Python or Go code.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // 2. Target Output Language
        Text(
            text = "TARGET CODE LANGUAGE",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CodeLanguage.entries.forEach { lang ->
                val selected = state.screenshotTargetLanguage == lang
                val accent = if (lang == CodeLanguage.PYTHON) NeonEmerald else CyberCyan
                FilterChip(
                    selected = selected,
                    onClick = { onTargetLanguageSelected(lang) },
                    label = {
                        Text(
                            text = "${lang.displayName} (${lang.fileName})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (lang == CodeLanguage.PYTHON) DeepEmerald else DeepCyan,
                        selectedLabelColor = accent,
                        selectedLeadingIconColor = accent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ss_lang_${lang.name.lowercase()}")
                )
            }
        }

        // 3. Modification Instructions + Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_MOD_PRESETS.forEach { (label, prompt) ->
                SuggestionChip(
                    onClick = { onInstructionChanged(prompt) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = ObsidianSurfaceMid,
                        labelColor = SoftViolet
                    ),
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        OutlinedTextField(
            value = state.modificationInstruction,
            onValueChange = onInstructionChanged,
            label = { Text("How should this app page be modified?") },
            placeholder = { Text("e.g. Redesign with dark cyber theme, add search & stat cards...") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricViolet,
                unfocusedBorderColor = SteelBorder,
                focusedContainerColor = ObsidianSurfaceLow,
                unfocusedContainerColor = ObsidianSurfaceLow
            ),
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ss_modification_input")
        )

        // 4. Generate Modified Code CTA
        val isGenerating = state.screenshotUiState is ScreenshotUiState.Generating
        Button(
            onClick = onGenerateModifiedCode,
            enabled = state.selectedScreenshotBitmap != null && !isGenerating,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricViolet,
                contentColor = ObsidianBg,
                disabledContainerColor = ObsidianSurfaceHigh,
                disabledContentColor = TextMuted
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("generate_ss_code_button")
        ) {
            if (isGenerating) {
                val chars = (state.screenshotUiState as ScreenshotUiState.Generating).charsReceived
                CircularProgressIndicator(
                    color = ObsidianBg,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (chars > 0) "Modifying Page ($chars chars)..." else "Inspecting Screenshot...",
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.modify_and_generate),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        // 5. AI Result Card
        when (val ssState = state.screenshotUiState) {
            ScreenshotUiState.Idle -> Unit
            is ScreenshotUiState.Generating -> Unit
            is ScreenshotUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepCrimson.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ssState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonError,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            is ScreenshotUiState.Success -> {
                val res = ssState.result
                val accent = if (res.targetLanguage == CodeLanguage.PYTHON) NeonEmerald else CyberCyan

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceMid,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ss_result_card")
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = res.detectedScreenTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accent
                                )
                                Text(
                                    text = res.detectedScreenSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(res.modifiedCode)) },
                                modifier = Modifier.testTag("copy_ss_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy modified code",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (res.modificationsApplied.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "MODIFICATIONS APPLIED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricViolet
                                )
                                res.modificationsApplied.forEach { mod ->
                                    Text(
                                        text = "• $mod",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        // Syntax-tinted Code Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianBg)
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = highlightCode(res.modifiedCode, res.targetLanguage),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            )
                        }

                        Button(
                            onClick = {
                                onTypeCodeIntoEditor(res.modifiedCode, res.targetLanguage)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("type_ss_code_into_editor_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Keyboard,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.type_into_editor),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
