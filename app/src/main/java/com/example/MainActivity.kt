package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.DialectlyDatabase
import com.example.data.repository.FirebaseTranslationAiRepository
import com.example.data.repository.HistoryRepository
import com.example.util.configureAppCheck
import com.example.ui.screens.IdiomModeScreen
import com.example.ui.screens.LanguagesScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.TranslateScreen
import com.example.ui.state.AppTab
import com.example.ui.state.DialectlyViewModel
import com.example.ui.theme.DialectlyTheme
import com.example.util.TtsSpeaker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = DialectlyDatabase.getInstance(applicationContext)
        val historyRepository = HistoryRepository(db.translationRecordDao())
        val aiRepository = FirebaseTranslationAiRepository(applicationContext)

        setContent {
            DialectlyTheme {
                val viewModel: DialectlyViewModel = viewModel(
                    factory = DialectlyViewModel.Factory(aiRepository, historyRepository)
                )
                DialectlyApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val navItems = listOf(
    NavItem(AppTab.TRANSLATE, R.string.nav_translate, Icons.Rounded.Translate, Icons.Outlined.Translate, "nav_translate"),
    NavItem(AppTab.IDIOM, R.string.nav_idiom, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_idiom"),
    NavItem(AppTab.LANGUAGES, R.string.nav_languages, Icons.Rounded.Public, Icons.Outlined.Public, "nav_languages"),
    NavItem(AppTab.SAVED, R.string.nav_saved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_saved"),
)

@Composable
private fun DialectlyApp(viewModel: DialectlyViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val controls by viewModel.controls.collectAsStateWithLifecycle()
    val translateState by viewModel.translateState.collectAsStateWithLifecycle()
    val idiomState by viewModel.idiomState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    val ttsSpeaker = remember(context) { TtsSpeaker(context) }
    DisposableEffect(ttsSpeaker) {
        onDispose { ttsSpeaker.shutdown() }
    }

    val copiedMessage = stringResource(R.string.copied_toast)
    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Dialectly", text))
        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
    }

    if (controls.activeTab != AppTab.TRANSLATE) {
        BackHandler { viewModel.selectTab(AppTab.TRANSLATE) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = controls.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { item ->
                            val selected = controls.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.tag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(targetState = controls.activeTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            AppTab.TRANSLATE -> TranslateScreen(
                                controls = controls,
                                uiState = translateState,
                                onSourceTextChange = viewModel::updateSourceText,
                                onModeChange = viewModel::selectMode,
                                onSelectSource = viewModel::selectSourceLanguage,
                                onSelectTarget = viewModel::selectTargetLanguage,
                                onSwap = viewModel::swapLanguages,
                                onTranslate = viewModel::translateNow,
                                onToggleFavorite = viewModel::toggleCurrentTranslateFavorite,
                                onCopy = copyToClipboard,
                                onSpeak = { text, lang -> ttsSpeaker.speak(text, lang) },
                                onOpenIdiomStudio = { viewModel.selectTab(AppTab.IDIOM) },
                            )

                            AppTab.IDIOM -> IdiomModeScreen(
                                controls = controls,
                                uiState = idiomState,
                                onInputChange = viewModel::updateIdiomInput,
                                onIntensityChange = viewModel::selectIdiomIntensity,
                                onSelectTarget = viewModel::selectTargetLanguage,
                                onConvert = viewModel::convertToIdioms,
                                onToggleFavorite = viewModel::toggleCurrentIdiomFavorite,
                                onCopy = copyToClipboard,
                                onSpeak = { text, lang -> ttsSpeaker.speak(text, lang) },
                            )

                            AppTab.LANGUAGES -> LanguagesScreen(
                                activeTargetLanguage = controls.targetLanguage,
                                activeTargetDialect = controls.targetDialect,
                                onSelectDialect = viewModel::useDialectAsTargetAndTranslate,
                            )

                            AppTab.SAVED -> SavedScreen(
                                history = history,
                                favorites = favorites,
                                onToggleFavorite = viewModel::toggleRecordFavorite,
                                onDelete = viewModel::deleteRecord,
                                onClearHistory = viewModel::clearHistory,
                                onReloadRecord = viewModel::loadFromRecord,
                                onCopy = copyToClipboard,
                            )
                        }
                    }
                }
            }
        }
    }
}
