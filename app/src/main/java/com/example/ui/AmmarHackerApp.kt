package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.CodeLanguage
import com.example.model.TypingSpeed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.HackerIdeViewModel

const val ROUTE_COMPILER = "compiler"
const val ROUTE_SCREENSHOT = "screenshot"
const val ROUTE_SNIPPETS = "snippets"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val accent: Color
)

private val NAV_TABS = listOf(
    NavTab(
        route = ROUTE_COMPILER,
        labelRes = R.string.tab_compiler,
        selectedIcon = Icons.Rounded.Terminal,
        unselectedIcon = Icons.Outlined.Terminal,
        accent = NeonEmerald
    ),
    NavTab(
        route = ROUTE_SCREENSHOT,
        labelRes = R.string.tab_screenshot,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        accent = ElectricViolet
    ),
    NavTab(
        route = ROUTE_SNIPPETS,
        labelRes = R.string.tab_vault,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        accent = CyberCyan
    )
)

@Composable
fun AmmarHackerApp(
    viewModel: HackerIdeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusToastMessage) {
        val msg = state.statusToastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToastMessage()
        }
    }

    if (state.isPrankScreenMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            PrankShowcaseScreen(
                state = state,
                onToggleSideCompiler = viewModel::toggleSideCompiler,
                onSelectLanguage = viewModel::selectLanguage,
                onCodeEdited = viewModel::onEditorTextEdited,
                onSmartPaste = { text ->
                    viewModel.pasteFromClipboardHumanStyle(text)
                },
                onToggleHumanType = viewModel::toggleHumanTypeOnPaste,
                onCycleSpeed = {
                    val speeds = TypingSpeed.entries
                    val next = speeds[(speeds.indexOf(state.typingSpeed) + 1) % speeds.size]
                    viewModel.setTypingSpeed(next)
                },
                onRunCode = viewModel::runCurrentCode,
                onResetCoins = viewModel::resetPrankCoins,
                onFinishTyping = viewModel::finishTypingInstantly,
                onOpenFullIde = { viewModel.setPrankScreenMode(false) }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )
        }
        return
    }

    BackHandler {
        viewModel.setPrankScreenMode(true)
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_COMPILER

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonEmerald.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.maxDimension * 0.45f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyberCyan.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.9f, size.height * 0.25f),
                        radius = size.maxDimension * 0.40f
                    )
                )
            }
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CyberTopHeader(
                    activeLanguage = state.activeLanguage,
                    isTyping = state.typingStatus.isTyping,
                    onBackToPrankPic = { viewModel.setPrankScreenMode(true) }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = tab.accent,
                                    selectedTextColor = tab.accent,
                                    indicatorColor = tab.accent.copy(alpha = 0.16f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = tab.accent,
                                    selectedTextColor = tab.accent,
                                    indicatorColor = tab.accent.copy(alpha = 0.16f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_COMPILER,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable(ROUTE_COMPILER) {
                            CompilerScreen(
                                state = state,
                                onSelectLanguage = viewModel::selectLanguage,
                                onCodeEdited = viewModel::onEditorTextEdited,
                                onSmartPaste = { text ->
                                    viewModel.pasteFromClipboardHumanStyle(text)
                                },
                                onToggleHumanType = viewModel::toggleHumanTypeOnPaste,
                                onCycleSpeed = {
                                    val speeds = TypingSpeed.entries
                                    val next = speeds[(speeds.indexOf(state.typingSpeed) + 1) % speeds.size]
                                    viewModel.setTypingSpeed(next)
                                },
                                onToggleStdin = viewModel::toggleStdinBox,
                                onStdinChanged = viewModel::updateStdin,
                                onRunCode = viewModel::runCurrentCode,
                                onClearEditor = viewModel::clearEditor,
                                onResetCode = viewModel::resetToStarterCode,
                                onTogglePauseTyping = viewModel::togglePauseTyping,
                                onFinishTyping = viewModel::finishTypingInstantly,
                                onStopTyping = viewModel::stopTyping
                            )
                        }

                        composable(ROUTE_SCREENSHOT) {
                            ScreenshotModifierScreen(
                                state = state,
                                onScreenshotPicked = { uri ->
                                    viewModel.onScreenshotSelected(context, uri)
                                },
                                onTargetLanguageSelected = viewModel::setScreenshotTargetLanguage,
                                onInstructionChanged = viewModel::updateModificationInstruction,
                                onGenerateModifiedCode = viewModel::generateModifiedCodeFromScreenshot,
                                onTypeCodeIntoEditor = { code, lang ->
                                    navigateToTab(ROUTE_COMPILER)
                                    viewModel.startHumanTyping(
                                        targetCode = code,
                                        language = lang,
                                        replaceAll = true,
                                        sourceLabel = "AI SS Modifier"
                                    )
                                }
                            )
                        }

                        composable(ROUTE_SNIPPETS) {
                            SnippetsScreen(
                                onLoadSnippet = { snippet ->
                                    navigateToTab(ROUTE_COMPILER)
                                    viewModel.loadSnippetWithHumanTyping(snippet)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CyberTopHeader(
    activeLanguage: CodeLanguage,
    isTyping: Boolean,
    onBackToPrankPic: () -> Unit
) {
    val accent = if (activeLanguage == CodeLanguage.PYTHON) NeonEmerald else CyberCyan

    Surface(
        color = ObsidianSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, SteelBorder.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.brand_header),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.brand_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToPrankPic,
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("back_to_prank_pic_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Screenshot,
                        contentDescription = "Open prank screenshot",
                        tint = NeonEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Prank Pic",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTyping) DeepEmerald else ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = if (isTyping) "TYPING..." else activeLanguage.shortBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}
