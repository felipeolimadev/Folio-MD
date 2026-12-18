package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.*

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import com.felipeserver.nous_readitlater.ui.components.LocalReaderReduceMotion
import com.felipeserver.nous_readitlater.ui.components.ReaderFloatingNavigationBar
import com.felipeserver.nous_readitlater.ui.components.ReaderNavigationItem
import com.felipeserver.nous_readitlater.ui.components.ReaderNavigationSearchLabels
import com.felipeserver.nous_readitlater.ui.components.ReaderToolbarAction
import com.felipeserver.nous_readitlater.ui.components.ReaderToolbarActionGroup
import coil3.compose.AsyncImage
import com.felipeserver.nous_readitlater.data.ArticleDetails
import com.felipeserver.nous_readitlater.data.FolioCollectionEntity
import com.felipeserver.nous_readitlater.data.FolioTagEntity
import com.felipeserver.nous_readitlater.data.ArticleRepository
import com.felipeserver.nous_readitlater.data.ProcessorId
import com.felipeserver.nous_readitlater.data.SavedArticle
import com.felipeserver.nous_readitlater.data.SharedInputParser
import com.felipeserver.nous_readitlater.data.SourceKind
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

internal enum class ReaderScreen { Library, Notes, Archive, Settings, Search, Article }
private enum class AppThemeChoice(val label: String, val storedValue: String) {
    System("Sistema", "system"), Light("Claro", "light"), Dark("Escuro", "dark");
    companion object { fun from(value: String?) = entries.firstOrNull { it.storedValue == value } ?: System }
}
private enum class CapturePhase { Saving, Saved, Failed }
private data class CaptureFeedback(val shareId: String, val phase: CapturePhase, val message: String? = null)
private enum class UndoKind { Archive, Delete }
private data class PendingUndo(val article: Article, val kind: UndoKind)
private data class PendingDeleteConfirmation(val article: Article)
internal enum class ReadingFilter(val label: String) { All("Todos"), Unread("Não lidos"), Completed("Lidos") }
private enum class SearchFilter(val label: String) { All("Tudo"), Titles("Títulos"), Sources("Sites") }
private enum class ArticleSort(val label: String, val shortLabel: String) {
    Newest("Mais recentes", "Recentes"),
    Oldest("Mais antigos", "Antigos"),
    Title("Título A-Z", "A-Z"),
}

/**
 * Liquid Glass rendering level.
 *
 * - [Real] (L1): samples the backdrop through Haze (blur + refraction) when the device/API supports it.
 * - [Translucent] (L2): dense tint + vertical specular gradient + 1dp border, with **no backdrop blur**.
 *   Used for popups, separate windows and dialogs where backdrop sampling is not possible or not desired.
 */
internal enum class SurfaceLevel { Real, Translucent }

/** Mirrors the system animator duration scale (0 = animations off). */

internal data class Article(
    val id: String,
    val title: String,
    val source: String,
    val detail: String,
    val minutes: Int,
    val reading: Boolean = false,
    val complete: Boolean = false,
    val markdown: String = "",
    val saved: SavedArticle? = null,
    val savedAt: Long = saved?.createdAt ?: 0L,
    val thumbnailFile: java.io.File? = null,
    val archivedAt: Long? = null,
)

private val articleDayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale("pt", "BR"))
private val articleDateFullFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pt", "BR"))
private val articleMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("pt", "BR"))

private fun Article.savedAtMillis(): Long = savedAt
private fun Article.savedDate() = Instant.ofEpochMilli(savedAtMillis()).atZone(ZoneId.systemDefault()).toLocalDate()
private fun Article.matchesQuery(query: String): Boolean {
    val fields = "$title $source $detail"
    return query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        .all { fields.contains(it, ignoreCase = true) }
}

private val starterArticleUrls = listOf(
    "https://ourworldindata.org/technology-long-run",
    "https://ourworldindata.org/data-insights/internet-use-became-the-norm-for-humanity-only-very-recently",
    "https://www.theguardian.com/science/2024/feb/20/solar-storms-ice-cores-and-nuns-teeth-inside-the-new-science-of-history",
    "https://www.theguardian.com/science/2024/apr/27/we-live-in-a-golden-time-of-exploration-astronomer-lisa-kaltenegger-on-the-hunt-for-signs-of-extraterrestrial-life",
    "https://waitbutwhy.com/2017/04/neuralink.html",
)
class MainActivity : ComponentActivity() {
    private var pendingShare by mutableStateOf<PendingShare?>(null)
    private var captureDestination by mutableStateOf<String?>(null)
    private var queueOpenRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        acceptShareIntent(intent)
        enableEdgeToEdge()
        setContent {
            var themeChoice by rememberSaveable {
                mutableStateOf(AppThemeChoice.from(getSharedPreferences("nous_preferences", MODE_PRIVATE).getString("theme", "system")))
            }
            val glassRefractionPercent = FolioRefractionPercent
            val glassReadabilityPercent = FolioReadabilityPercent
            var readerUseSerif by rememberSaveable {
                mutableStateOf(
                    getSharedPreferences("nous_preferences", MODE_PRIVATE)
                        .getBoolean("reader_use_serif", true),
                )
            }
            var readerFontSizeSp by rememberSaveable {
                mutableStateOf(
                    getSharedPreferences("nous_preferences", MODE_PRIVATE)
                        .getInt("reader_font_size_sp", 17)
                        .coerceIn(14, 22),
                )
            }
            var readerLineSpacingValue by rememberSaveable {
                mutableStateOf(
                    ReaderLineSpacing.fromStoredValue(
                        getSharedPreferences("nous_preferences", MODE_PRIVATE)
                            .getString("reader_line_spacing", ReaderLineSpacing.Comfortable.storedValue),
                    ).storedValue,
                )
            }
            var readerTheme by rememberSaveable {
                mutableStateOf(ReaderThemeStore.read(this@MainActivity))
            }
            var reduceTransparency by rememberSaveable {
                mutableStateOf(
                    getSharedPreferences("nous_preferences", MODE_PRIVATE)
                        .getBoolean("glass_reduce_transparency", false),
                )
            }
            val reduceMotion = remember {
                android.provider.Settings.Global.getFloat(
                    contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) == 0f
            }
            val useDarkTheme = when (themeChoice) {
                AppThemeChoice.System -> isSystemInDarkTheme()
                AppThemeChoice.Light -> false
                AppThemeChoice.Dark -> true
            }
            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                )
                onDispose {}
            }
            val readerContent: @Composable () -> Unit = {
                CompositionLocalProvider(
                    LocalReduceMotion provides reduceMotion,
                    LocalReaderReduceMotion provides reduceMotion,

                ) {
                FolioTheme(
                    darkTheme = useDarkTheme,
                    reduceTransparency = reduceTransparency,
                    reduceMotion = reduceMotion,

                ) {
                    val repository = (application as ReaderApplication).articleRepository
                    com.felipeserver.nous_readitlater.sync.GoogleFirstLaunchOnboarding(repository) {
                        ReaderApp(
                            repository = repository,
                            pendingShare = pendingShare,
                            captureDestination = captureDestination,
                            queueOpenRequest = queueOpenRequest,
                            onCaptureDestinationConsumed = { captureDestination = null },
                            themeChoice = themeChoice,
                            darkTheme = useDarkTheme,
                            glassRefractionPercent = glassRefractionPercent,
                            glassReadabilityPercent = glassReadabilityPercent,
                            readerUseSerif = readerUseSerif,
                            readerFontSizeSp = readerFontSizeSp,
                            readerLineSpacing = ReaderLineSpacing.fromStoredValue(readerLineSpacingValue),
                            readerTheme = readerTheme,
                            reduceTransparency = reduceTransparency,
                            onThemeChoice = { choice ->
                                themeChoice = choice
                                getSharedPreferences("nous_preferences", MODE_PRIVATE).edit().putString("theme", choice.storedValue).apply()
                            },
                            onReduceTransparencyChange = { enabled ->
                                reduceTransparency = enabled
                                getSharedPreferences("nous_preferences", MODE_PRIVATE).edit().putBoolean("glass_reduce_transparency", enabled).apply()
                            },

                            onReaderTypographyChange = { useSerif, fontSize, lineSpacing ->
                                val clampedFont = fontSize.coerceIn(14, 22)
                                readerUseSerif = useSerif
                                readerFontSizeSp = clampedFont
                                readerLineSpacingValue = lineSpacing.storedValue
                                getSharedPreferences("nous_preferences", MODE_PRIVATE)
                                    .edit()
                                    .putBoolean("reader_use_serif", useSerif)
                                    .putInt("reader_font_size_sp", clampedFont)
                                    .putString("reader_line_spacing", lineSpacing.storedValue)
                                    .apply()
                            },
                            onReaderThemeChange = { selected ->
                                readerTheme = selected
                                ReaderThemeStore.save(this@MainActivity, selected)
                            },
                            onShareConsumed = { shareId -> if (pendingShare?.id == shareId) pendingShare = null },
                        )
                    }
                }
                }
            }
            readerContent()
        }
    }

    override fun onResume() {
        super.onResume()
        com.felipeserver.nous_readitlater.sync.DriveSyncSession.enqueueNow(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptShareIntent(intent)
    }

    private fun acceptShareIntent(intent: Intent?) {
        if (intent?.action == com.felipeserver.nous_readitlater.data.CaptureFailureAlerts.OPEN_QUEUE) {
            queueOpenRequest++
            intent.action = null
            return
        }
        intent?.getStringExtra(EXTRA_CAPTURE_DESTINATION)?.let { destination ->
            // Navigation only; never re-capture or accept a URL from this extra.
            if (destination.isEmpty() || runCatching { java.util.UUID.fromString(destination) }.isSuccess) {
                captureDestination = destination
            }
            intent.removeExtra(EXTRA_CAPTURE_DESTINATION)
        }
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val sharedText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
            ?: return
        if (sharedText.length > MAX_SHARED_TEXT_CHARS || SharedInputParser.parse(sharedText) == null) return
        pendingShare = PendingShare(java.util.UUID.randomUUID().toString(), sharedText)
    }

    private companion object {
        const val MAX_SHARED_TEXT_CHARS = 1_000_000
    }
}
private data class PendingShare(val id: String, val text: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderApp(
    repository: ArticleRepository,
    pendingShare: PendingShare?,
    themeChoice: AppThemeChoice,
    darkTheme: Boolean,
    glassRefractionPercent: Int,
    glassReadabilityPercent: Int,
    readerUseSerif: Boolean,
    readerFontSizeSp: Int,
    readerLineSpacing: ReaderLineSpacing,
    readerTheme: ReaderThemeChoice = ReaderThemeChoice.System,
    reduceTransparency: Boolean,
    onThemeChoice: (AppThemeChoice) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit,


    onReaderTypographyChange: (Boolean, Int, ReaderLineSpacing) -> Unit,
    onReaderThemeChange: (ReaderThemeChoice) -> Unit = {},
    onShareConsumed: (String) -> Unit,
    captureDestination: String? = null,
    onCaptureDestinationConsumed: () -> Unit = {},
    queueOpenRequest: Int = 0,
) {
    val positionContext = LocalContext.current
    val positionStore = remember(positionContext) { ReaderPositionStore(positionContext) }
    val activeReader = remember { positionStore.activeArticle() }
    var screen by rememberSaveable { mutableStateOf(if (activeReader != null) ReaderScreen.Article else ReaderScreen.Library) }
    var previousScreen by rememberSaveable { mutableStateOf(ReaderScreen.Library) }
    var settingsReturnScreen by rememberSaveable { mutableStateOf(ReaderScreen.Library) }
    val searchTextFieldState = rememberTextFieldState()
    val query = searchTextFieldState.text.toString()
    val updateQuery: (String) -> Unit = { value ->
        searchTextFieldState.edit { replace(0, length, value) }
    }
    val clearQuery: () -> Unit = {
        searchTextFieldState.edit { replace(0, length, "") }
    }
    val searchBarState = rememberSearchBarState()
    var searchWasExpanded by remember { mutableStateOf(false) }
    var searchReturnScreen by rememberSaveable { mutableStateOf(ReaderScreen.Library) }
    LaunchedEffect(screen) {
        if (screen == ReaderScreen.Search) {
            searchWasExpanded = false
            searchBarState.animateToExpanded()
            searchWasExpanded = true
        } else {
            searchWasExpanded = false
            if (searchBarState.currentValue != SearchBarValue.Collapsed) {
                searchBarState.animateToCollapsed()
            }
        }
    }
    LaunchedEffect(screen, searchBarState.currentValue, searchWasExpanded) {
        if (
            screen == ReaderScreen.Search &&
            searchWasExpanded &&
            searchBarState.currentValue == SearchBarValue.Collapsed
        ) {
            searchWasExpanded = false
            clearQuery()
            screen = searchReturnScreen
        }
    }
    var showManualLinkSheet by rememberSaveable { mutableStateOf(false) }
    var openNotesFor by remember { mutableStateOf<String?>(null) }
    var selectedFilter by rememberSaveable { mutableStateOf(ReadingFilter.All) }
    var selectedCollectionIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var selectedTagIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var showLibraryFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showLibraryLabelManagerSheet by rememberSaveable { mutableStateOf(false) }
    var labelManagerArticleId by rememberSaveable { mutableStateOf<String?>(null) }
    var labelManagerError by remember { mutableStateOf<String?>(null) }
    var articleSort by rememberSaveable { mutableStateOf(ArticleSort.Newest) }
    var searchFilter by rememberSaveable { mutableStateOf(SearchFilter.All) }
    var selectedArticleId by rememberSaveable { mutableStateOf(activeReader) }
    var previewRefresh by remember { mutableStateOf(0) }
    var selectedProcessorId by rememberSaveable { mutableStateOf(ProcessorId.KLEAD.storedValue) }
    var selectedMarkdownRenderer by remember(selectedArticleId) { mutableStateOf(MarkdownRenderer.MATERIAL.storedValue) }
    var readerOpeningFraction by rememberSaveable { mutableStateOf(0f) }
    var readerControlsVisible by remember(screen, selectedArticleId) { mutableStateOf(true) }
    var showArticleMenu by remember { mutableStateOf(false) }
    var showReaderTypography by rememberSaveable(selectedArticleId) { mutableStateOf(false) }
    var showMessage by remember { mutableStateOf<String?>(null) }
    var pendingDeleteIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingUndo by remember { mutableStateOf<PendingUndo?>(null) }
    var pendingDeleteConfirmation by remember { mutableStateOf<PendingDeleteConfirmation?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    var processingProcessor by remember { mutableStateOf<String?>(null) }
    var processingError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val launchLabelAction: (suspend () -> Unit) -> Unit = { action ->
        scope.launch {
            try {
                action()
                labelManagerError = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IllegalArgumentException) {
                labelManagerError = "Escolha um nome válido e que ainda não esteja em uso."
            } catch (_: Exception) {
                labelManagerError = "Não foi possível salvar as alterações. Tente novamente."
            }
        }
    }
    val openLabelManager: (String?) -> Unit = { articleId ->
        showLibraryFilterSheet = false
        labelManagerArticleId = articleId
        labelManagerError = null
        showLibraryLabelManagerSheet = true
    }
    val application = LocalContext.current.applicationContext as? ReaderApplication
    val syncStatus by remember(application) {
        application?.let { com.felipeserver.nous_readitlater.sync.DriveSyncSession.observeSyncStatus(it) }
            ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsState(initial = null)
    val driveSyncing = syncStatus == "syncing"

    val setArticleRead: (Article, Boolean) -> Unit = { target, isRead ->
        scope.launch {
            try {
                repository.setRead(target.id, isRead)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                showMessage = exception.message ?: "Não foi possível atualizar o status de leitura."
            }
        }
    }

    val setArticleFavorite: (Article, Boolean) -> Unit = { target, isFavorite ->
        scope.launch {
            try {
                repository.setFavorite(target.id, isFavorite)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                showMessage = exception.message ?: "Não foi possível atualizar os favoritos."
            }
        }
    }

    LaunchedEffect(repository) {
        try {
            // Starter content is independent of OAuth configuration and account choice.
            // The repository remembers successes; unfinished URLs are retried on next entry.
            repository.seedArticles(starterArticleUrls)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            showMessage = "Não foi possível baixar os artigos iniciais. Confira sua conexão."
        }
    }

    val loadedArticles by repository.observeArticles().collectAsState(initial = null as List<SavedArticle>?)
    val savedArticles = loadedArticles.orEmpty()
    val loadedCollections by remember(repository) { repository.observeCollections() }
        .collectAsState(initial = null as List<FolioCollectionEntity>?)
    val loadedTags by remember(repository) { repository.observeTags() }
        .collectAsState(initial = null as List<FolioTagEntity>?)
    val collections = loadedCollections.orEmpty()
    val tags = loadedTags.orEmpty()
    LaunchedEffect(loadedCollections) {
        val available = loadedCollections ?: return@LaunchedEffect
        selectedCollectionIds = selectedCollectionIds.intersect(available.mapTo(mutableSetOf()) { it.id })
    }
    LaunchedEffect(loadedTags) {
        val available = loadedTags ?: return@LaunchedEffect
        selectedTagIds = selectedTagIds.intersect(available.mapTo(mutableSetOf()) { it.id })
    }
    val activeCollectionFilterIds = if (loadedCollections == null) emptySet() else selectedCollectionIds
    val activeTagFilterIds = if (loadedTags == null) emptySet() else selectedTagIds
    val selectedCollections = remember(collections, activeCollectionFilterIds) {
        collections.filter { it.id in activeCollectionFilterIds }
    }
    val selectedTags = remember(tags, activeTagFilterIds) {
        tags.filter { it.id in activeTagFilterIds }
    }
    val collectionMembershipFlow = remember(repository, selectedCollections) {
        val flows = selectedCollections.map { repository.observeCollectionArticles(it.id) }
        if (flows.isEmpty()) flowOf<Map<String, Set<String>>>(emptyMap())
        else combine(flows) { articleLists: Array<List<SavedArticle>> ->
            selectedCollections.mapIndexed { index, collection ->
                collection.id to articleLists[index].mapTo(linkedSetOf()) { it.id }
            }.toMap()
        }
    }
    val tagMembershipFlow = remember(repository, selectedTags) {
        val flows = selectedTags.map { repository.observeTagArticles(it.id) }
        if (flows.isEmpty()) flowOf<Map<String, Set<String>>>(emptyMap())
        else combine(flows) { articleLists: Array<List<SavedArticle>> ->
            selectedTags.mapIndexed { index, tag ->
                tag.id to articleLists[index].mapTo(linkedSetOf()) { it.id }
            }.toMap()
        }
    }
    val collectionArticleIds by collectionMembershipFlow.collectAsState(initial = emptyMap())
    val tagArticleIds by tagMembershipFlow.collectAsState(initial = emptyMap())
    val assignedCollectionFlow = remember(repository, labelManagerArticleId) {
        labelManagerArticleId?.let(repository::observeArticleCollections)
            ?: flowOf(emptyList<FolioCollectionEntity>())
    }
    val assignedTagFlow = remember(repository, labelManagerArticleId) {
        labelManagerArticleId?.let(repository::observeArticleTags)
            ?: flowOf(emptyList<FolioTagEntity>())
    }
    val assignedCollections by assignedCollectionFlow.collectAsState(initial = emptyList())
    val assignedTags by assignedTagFlow.collectAsState(initial = emptyList())
    val assignedCollectionIds = remember(assignedCollections) { assignedCollections.mapTo(mutableSetOf()) { it.id } }
    val assignedTagIds = remember(assignedTags) { assignedTags.mapTo(mutableSetOf()) { it.id } }
    LaunchedEffect(loadedArticles, screen, selectedArticleId) {
        if (screen == ReaderScreen.Article && loadedArticles != null && selectedArticleId != null && savedArticles.none { it.id == selectedArticleId } && selectedArticleId == activeReader) {
            screen = ReaderScreen.Library
        }
    }
    val articles = remember(savedArticles, previewRefresh) {
        savedArticles.map { saved ->
            val host = if (saved.sourceKind == SourceKind.LINK) {
                saved.url?.let { runCatching { java.net.URI(it).host?.removePrefix("www.") }.getOrNull() }
            } else null
            val formattedSource = host?.takeIf(String::isNotBlank)
                ?: if (saved.sourceKind == SourceKind.LINK) "Link salvo" else "Nota de texto"
            Article(
                id = saved.id,
                title = saved.title,
                source = formattedSource,
                detail = saved.author?.trim().orEmpty(),
                minutes = (saved.primaryMarkdown.split(Regex("\\s+")).size / 200).coerceAtLeast(1),
                savedAt = saved.createdAt,
                markdown = saved.primaryMarkdown,
                saved = saved,
                complete = saved.isRead,
                thumbnailFile = repository.previewFile(saved.id),
                archivedAt = saved.archivedAt,
            )
        }
    }
    val activeArticles = remember(articles, pendingDeleteIds) {
        articles.filter { it.archivedAt == null && it.id !in pendingDeleteIds }
    }
    val archivedArticles = remember(articles, pendingDeleteIds) {
        articles.filter { it.archivedAt != null && it.id !in pendingDeleteIds }
            .sortedByDescending { it.archivedAt }
    }

    val archiveArticle: (Article) -> Unit = { target ->

        scope.launch {
            try {
                repository.archive(target.id)
                val result = snackbarHostState.showSnackbar("Artigo arquivado", "Desfazer", withDismissAction = true)
                if (result == SnackbarResult.ActionPerformed) {
                    repository.restore(target.id)
                    snackbarHostState.showSnackbar("Artigo restaurado", duration = SnackbarDuration.Short)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                showMessage = exception.message ?: "Não foi possível arquivar este artigo."
            }
        }
    }
    val restoreArticle: (Article) -> Unit = { target ->
        scope.launch {
            try {
                repository.restore(target.id)
                snackbarHostState.showSnackbar("Artigo restaurado")
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                showMessage = exception.message ?: "Não foi possível restaurar este artigo."
            }
        }
    }
    val deleteArticle: (Article) -> Unit = { target ->
        if (target.id !in pendingDeleteIds) pendingDeleteConfirmation = PendingDeleteConfirmation(target)
    }
    val confirmDeleteArticle: () -> Unit = {
        pendingDeleteConfirmation?.article?.let { target ->

            pendingDeleteIds = pendingDeleteIds + target.id
            pendingUndo = PendingUndo(target, UndoKind.Delete)
        }
        pendingDeleteConfirmation = null
    }
    val undoPendingAction: () -> Unit = {
        val action = pendingUndo
        if (action != null) {
            if (action.kind == UndoKind.Delete) {
                pendingDeleteIds = pendingDeleteIds - action.article.id
                pendingUndo = null
                scope.launch {
                    snackbarHostState.showSnackbar("Artigo restaurado", duration = SnackbarDuration.Short)
                }
            } else scope.launch {
                try {
                    repository.restore(action.article.id)
                    pendingUndo = null
                    snackbarHostState.showSnackbar("Artigo restaurado", duration = SnackbarDuration.Short)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    showMessage = exception.message ?: "Não foi possível desfazer a ação."
                }
            }
        }
    }
    val dismissPendingAction: () -> Unit = {
        val action = pendingUndo
        if (action == null) Unit
        else if (action.kind == UndoKind.Archive) pendingUndo = null
        else scope.launch {
            try {
                if (action.article.saved != null) repository.delete(action.article.id)
                pendingDeleteIds = pendingDeleteIds - action.article.id
                pendingUndo = null
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                pendingDeleteIds = pendingDeleteIds - action.article.id
                pendingUndo = null
                showMessage = exception.message ?: "Não foi possível excluir este artigo."
            }
        }
    }
    LaunchedEffect(pendingUndo) {
        val action = pendingUndo ?: return@LaunchedEffect
        if (action.kind == UndoKind.Delete) {
            delay(5_000L)
            if (pendingUndo == action) dismissPendingAction()
        }
    }

    val article = articles.firstOrNull { it.id == selectedArticleId } ?: articles.firstOrNull().takeUnless { screen == ReaderScreen.Article }
    val detailsFlow = remember(article?.id, repository) {
        article?.let { repository.observeArticleDetails(it.id) } ?: flowOf(null)
    }
    val articleDetails by detailsFlow.collectAsState(initial = null)
    val articleKey = article?.id
    val currentArticleDetails = articleDetails?.takeIf { it.article.id == articleKey }
    LaunchedEffect(articles, selectedArticleId) {
        if (selectedArticleId == null && articles.isNotEmpty()) selectedArticleId = articles.first().id
    }
    var captureFeedback by remember { mutableStateOf<CaptureFeedback?>(null) }

    LaunchedEffect(articleKey, currentArticleDetails?.article?.primaryProcessor) {
        selectedProcessorId = currentArticleDetails?.article?.primaryProcessor ?: ProcessorId.KLEAD.storedValue
    }


    LaunchedEffect(pendingShare?.id) {
        val share = pendingShare ?: return@LaunchedEffect
        captureFeedback = CaptureFeedback(share.id, CapturePhase.Saving)
        try {
            val id = repository.captureSharedContent(share.text)
            selectedArticleId = id
            readerOpeningFraction = 0f
            previousScreen = ReaderScreen.Library
            screen = ReaderScreen.Article
            selectedProcessorId = ProcessorId.KLEAD.storedValue
            captureFeedback = CaptureFeedback(share.id, CapturePhase.Saved)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            captureFeedback = CaptureFeedback(
                shareId = share.id,
                phase = CapturePhase.Failed,
                message = exception.message ?: "Tente compartilhar o link novamente.",
            )
        } finally {
            onShareConsumed(share.id)
        }
    }

    LaunchedEffect(captureFeedback?.shareId, captureFeedback?.phase) {
        val feedback = captureFeedback ?: return@LaunchedEffect
        if (feedback.phase == CapturePhase.Saving) return@LaunchedEffect
        delay(if (feedback.phase == CapturePhase.Saved) 1_800L else 5_000L)
        if (captureFeedback == feedback) captureFeedback = null
    }
    val reprocess: (String) -> Unit = { processorId ->
        val processor = ProcessorId.entries.firstOrNull { it.storedValue == processorId }
        if (processor != null) scope.launch {
            processingProcessor = processorId
            processingError = null
            try {
                articleKey?.let {
                    repository.reprocess(it, processor, selectResult = true)
                }
            }
            catch (exception: Exception) { processingError = exception.message ?: "Falha ao reprocessar este artigo." }
            finally { processingProcessor = null }
        }
    }
    val onProcessorSelected: (String) -> Unit = { processorId ->
        selectedProcessorId = processorId
    }
    val onOpenArticle: (Article) -> Unit = { selected ->
        selectedArticleId = selected.id
        readerOpeningFraction = selected.saved?.readProgress ?: 0f
        application?.backgroundScope?.launch {
            repository.setReadingProgress(selected.id, selected.saved?.readProgress ?: 0f, System.currentTimeMillis())
        }
        previousScreen = screen
        screen = ReaderScreen.Article
    }
    LaunchedEffect(captureDestination, loadedArticles) {
        val destination = captureDestination ?: return@LaunchedEffect
        if (loadedArticles == null) return@LaunchedEffect
        val target = articles.firstOrNull { it.id == destination }
        if (target != null) {
            selectedArticleId = target.id
            readerOpeningFraction = target.saved?.readProgress ?: 0f
            previousScreen = ReaderScreen.Library
            screen = ReaderScreen.Article
            application?.backgroundScope?.launch {
                repository.setReadingProgress(target.id, target.saved?.readProgress ?: 0f, System.currentTimeMillis())
            }
        } else {
            screen = ReaderScreen.Library
            clearQuery()
        }
        onCaptureDestinationConsumed()
    }
    val closeSettings: () -> Unit = {
        screen = settingsReturnScreen.takeUnless { it == ReaderScreen.Settings } ?: ReaderScreen.Library
    }
    BackHandler(enabled = screen == ReaderScreen.Settings, onBack = closeSettings)
    val closeSearch: () -> Unit = {
        searchWasExpanded = false
        scope.launch {
            searchBarState.animateToCollapsed()
            clearQuery()
            screen = searchReturnScreen
        }
    }
    BackHandler(enabled = screen == ReaderScreen.Article || screen == ReaderScreen.Archive || screen == ReaderScreen.Notes) {
        screen = when (screen) {
            ReaderScreen.Article -> previousScreen
            ReaderScreen.Archive, ReaderScreen.Notes -> ReaderScreen.Library
            else -> screen
        }
    }

    val isReader = screen == ReaderScreen.Article && article != null
    val readingId = if (isReader) article?.id else null
    LaunchedEffect(screen, selectedArticleId) {
        positionStore.setActiveArticle(selectedArticleId.takeIf { screen == ReaderScreen.Article })
    }
    // Keep exact progress local to the reading session. Only the dock observes rounded
    // presentation state; scrolling must not invalidate the entire ReaderApp composition.
    val readerProgress = remember(readingId) { mutableStateOf((article?.saved?.readProgress ?: 0f) * 100f) }
    val readerProgressDisplay = remember(readerProgress) {
        derivedStateOf { readerProgress.value.roundToInt().toFloat() }
    }
    LaunchedEffect(readingId, article?.saved?.readProgress) {
        if (readingId != null) readerProgress.value = maxOf(readerProgress.value, (article?.saved?.readProgress ?: 0f) * 100f)
    }
    var readerActionsExpanded by remember(readingId) { mutableStateOf(false) }
    var readerActionPanel by remember(readingId) { mutableStateOf<ReaderActionPanel?>(null) }
    val actionMarkdown = if (isReader) currentArticleDetails?.article?.primaryMarkdown ?: article?.saved?.primaryMarkdown.orEmpty() else ""
    val readerListState = key(readingId) { rememberLazyListState() }
    val readerDocument = if (isReader && article != null) rememberReaderDocument(
        actionMarkdown, article.saved?.id, article.title, article.saved?.author,
    ) else null
    val readerSelection = remember(readingId, readerDocument?.index?.identity) { SelectionState() }
    var readerFocusItem by remember(readingId, readerDocument?.index?.identity) { mutableStateOf<Int?>(null) }
    val readerSearch = remember(readingId) { ReaderSearchSession() }
    LaunchedEffect(readingId, openNotesFor) {
        if (readingId != null && readingId == openNotesFor) {
            readerActionPanel = ReaderActionPanel.Notes
            openNotesFor = null
        }
    }
    val articleNotes by remember(readingId, repository) {
        readingId?.let { repository.observeAnnotations(it) } ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    val savedHighlightFragments by produceState<Map<Int, List<String>>>(emptyMap(), readerDocument?.navigation, articleNotes) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            readerHighlightFragments(articleNotes, readerDocument?.navigation)
        }
    }
    val jumpReduceMotion = LocalReduceMotion.current
    val jumpTopClearance = with(LocalDensity.current) { 76.dp.roundToPx() }
    var selectedQuote by remember(readingId) { mutableStateOf<String?>(null) }
    fun jumpToReaderItem(item: Int, highlight: Boolean = false, close: Boolean = true) {
        val index = readerDocument?.index ?: return
        if (item !in 0 until index.itemCount) return
        readerFocusItem = item.takeIf { highlight }
        if (close) { readerActionPanel = null; readerActionsExpanded = false }
        scope.launch {
            val offset = if (item == 0) 0 else -jumpTopClearance
            if (jumpReduceMotion) readerListState.scrollToItem(item, offset)
            else readerListState.animateScrollToItem(item, offset)
        }
    }

    var speechActivated by remember(readingId) { mutableStateOf(false) }
    val speech = rememberReaderSpeech(readerDocument?.navigation, readingId, speechActivated)
    val selectionActions = rememberFolioDockSelectionActions(readerSelection,
        onNote = { quote ->
            selectedQuote = quote
            readerActionPanel = ReaderActionPanel.Notes
            readerActionsExpanded = false
        },
        onHighlight = { quote, block ->
            if (quote.length > 12000) {
                showMessage = "Selecione um trecho de até 12.000 caracteres."
            } else readingId?.let { id -> scope.launch {
                try {
                    repository.saveAnnotation(id, quote, "", locateQuote(quote, block, readerDocument?.navigation) ?: block)
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (_: Exception) { showMessage = "Não foi possível salvar o destaque." }
            } }
        },
        highlightMatches = { quote, block ->
            matchingReaderHighlightIds(quote, block, articleNotes, readerDocument?.navigation)
        },
        onRemoveHighlight = { ids ->
            readingId?.let { id -> scope.launch {
                try {
                    repository.deleteHighlights(id, ids)
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (_: Exception) { showMessage = "Não foi possível remover o destaque." }
            } }
        },
    )
    LaunchedEffect(selectionActions.isNotEmpty()) {
        if (selectionActions.isNotEmpty()) readerActionsExpanded = false
    }
    LaunchedEffect(readerActionPanel, showArticleMenu, showReaderTypography) {
        if (readerActionPanel != null || showArticleMenu || showReaderTypography) readerSelection.clear()
    }
    LaunchedEffect(speech, speech.playing, speech.follow, speech.currentItem) {
        if (speech.playing && speech.follow && speech.currentItem > 0) {
            readerFocusItem = speech.currentItem
            readerListState.scrollToItem(speech.currentItem)
        }
    }

    BackHandler(enabled = readerActionsExpanded || readerActionPanel != null) {
        if (readerActionPanel != null) { readerActionPanel = null; selectedQuote = null } else readerActionsExpanded = false
    }
    val persistedReadingProgress = remember(readingId) { mutableStateOf((article?.saved?.readProgress ?: 0f) * 100f) }
    androidx.compose.runtime.SideEffect {
        persistedReadingProgress.value = (article?.saved?.readProgress ?: 0f) * 100f
    }
    LaunchedEffect(readingId) {
        if (readingId == null) return@LaunchedEffect
        snapshotFlow { readerProgress.value }.collectLatest { progress ->
            if (progress - persistedReadingProgress.value >= 1f) {
                delay(2_000)
                repository.setReadingProgress(readingId, progress / 100f)
            }
        }
    }
    val lifecycle = (LocalContext.current as? androidx.lifecycle.LifecycleOwner)?.lifecycle
    DisposableEffect(readingId, lifecycle) {
        fun flushProgress() {
            val progress = readerProgress.value
            if (readingId != null && progress > persistedReadingProgress.value) {
                application?.backgroundScope?.launch { repository.setReadingProgress(readingId, progress / 100f) }
            }
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) flushProgress()
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            flushProgress()
        }
    }
    val showReaderControls = readerControlsVisible || showArticleMenu || showReaderTypography
    val reduceReaderMotion = LocalReduceMotion.current
    val bars = WindowInsets.statusBars.asPaddingValues()
    val navigation = WindowInsets.navigationBars.asPaddingValues()
    val dockBottomInset = navigation.calculateBottomPadding()
    val useHaze = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val settingsScrollState = rememberScrollState()
    LaunchedEffect(queueOpenRequest) {
        if (queueOpenRequest > 0) {
            if (screen != ReaderScreen.Settings) settingsReturnScreen = screen
            screen = ReaderScreen.Settings
            settingsScrollState.scrollTo(0)
        }
    }
    val libraryListState = rememberLazyListState()
    val archiveListState = rememberLazyListState()
    val notesListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    // Hysteresis prevents rapid toggling while the list hovers around the compact boundary.
    val compactEnterPx = with(LocalDensity.current) { 32.dp.roundToPx() }
    val compactExitPx = with(LocalDensity.current) { 12.dp.roundToPx() }
    val navigationListState = when (screen) {
        ReaderScreen.Library -> libraryListState
        ReaderScreen.Archive -> archiveListState
        ReaderScreen.Notes -> notesListState
        ReaderScreen.Search -> searchListState
        else -> null
    }
    var compactNavigation by remember(navigationListState) {
        mutableStateOf(navigationListState?.let { it.firstVisibleItemIndex > 0 || it.firstVisibleItemScrollOffset >= compactEnterPx } ?: false)
    }
    LaunchedEffect(navigationListState, compactEnterPx, compactExitPx) {
        val state = navigationListState ?: return@LaunchedEffect
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }.collect { (index, offset) ->
            compactNavigation = when {
                index > 0 || offset >= compactEnterPx -> true
                offset <= compactExitPx -> false
                else -> compactNavigation
            }
        }
    }

    val screenDock: @Composable (Modifier) -> Unit = { dockModifier ->
        var lastMinutes by remember { mutableIntStateOf(0) }
        var lastProgress by remember { mutableStateOf(0f) }
        val minutes = if (isReader) article?.minutes ?: lastMinutes else lastMinutes
        val progress = if (isReader) readerProgressDisplay.value else lastProgress
        SideEffect {
            if (isReader) { lastMinutes = minutes; lastProgress = progress }
        }
        AnimatedVisibility(
            visible = !isReader || showReaderControls || selectionActions.isNotEmpty(),
            enter = if (reduceReaderMotion) EnterTransition.None else fadeIn(),
            exit = if (reduceReaderMotion) ExitTransition.None else fadeOut(),
            modifier = dockModifier,
        ) {
            ReaderFloatingToolbar(
                selected = if (isReader) previousScreen else screen,
                bottomInset = dockBottomInset,
                compact = compactNavigation,
                query = "",
                searchExpanded = false,
                onQueryChange = {},
                onSearchOpen = {
                    if (!isReader) {
                        searchReturnScreen = screen
                        screen = ReaderScreen.Search
                    }
                },
                onSearchClose = {},
                onSearchCollapseToTabs = {},
                onSelect = { destination -> if (!isReader) screen = destination },
                readerMode = isReader,
                readingContent = { modifier, height, alpha ->
                    ReadingProgressIndicator(
                        progress = progress, articleMinutes = minutes, bottomInset = 0.dp,
                        useHaze = useHaze, darkTheme = darkTheme,
                        refractionPercent = glassRefractionPercent, readabilityPercent = glassReadabilityPercent,
                        modifier = modifier, embedded = true, collapsedHeight = height, contentAlpha = alpha,
                        expanded = isReader && readerActionsExpanded,
                        selectionActions = if (isReader) selectionActions else emptyList(),
                        onToggleExpanded = { if (isReader) readerActionsExpanded = !readerActionsExpanded },
                        speechPlaying = speech.playing,
                        onSpeech = { if (isReader) { speechActivated = true; readerActionPanel = ReaderActionPanel.Speech } },
                        onPanel = { if (isReader) readerActionPanel = it },
                    )
                },
            )
        }
    }

    val screenScaffold: @Composable () -> Unit = {
      Scaffold(
        topBar = {
            if (screen in setOf(ReaderScreen.Library, ReaderScreen.Notes, ReaderScreen.Archive)) {
                CompactGlassHeader(
                    compact = compactNavigation,
                    syncing = driveSyncing && screen == ReaderScreen.Library,
                    activeUnread = activeArticles.count { !it.complete },
                    onSettings = { settingsReturnScreen = screen; screen = ReaderScreen.Settings },
                    onAddLink = { showManualLinkSheet = true },
                    modifier = Modifier.padding(top = bars.calculateTopPadding() + 12.dp),
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = navigation.calculateBottomPadding() + if (isReader) 72.dp else 100.dp),
            ) { data ->
                FolioSnackbar(
                    data = data,
                    useHaze = useHaze,
                    darkTheme = darkTheme,
                    refractionPercent = glassRefractionPercent,
                    readabilityPercent = glassReadabilityPercent,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        },
    ) { scaffoldPadding ->
        val topInset = if (isReader) bars.calculateTopPadding() else 0.dp
        Box(
            Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            fadeIn(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)) togetherWith
                                fadeOut(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy))
                        },
                        label = "screen-transition",
                    ) { destination ->
                    if (destination == ReaderScreen.Article && article == null) {
                        EmptyState("Baixando artigos", "Os artigos iniciais aparecerão aqui quando forem carregados.", Modifier.padding(top = topInset))
                    } else when (destination) {
                ReaderScreen.Library -> LibraryScreen(
                    listState = libraryListState,
                    articles = activeArticles,
                    repository = repository,
                    statusBarInset = topInset,
                    onPreviewReady = { previewRefresh++ },
                    filter = selectedFilter,
                    onFilterChange = { selectedFilter = it },
                    sort = articleSort,
                    onSort = { articleSort = it },
                    query = query,
                    onQueryChange = updateQuery,
                    selectedCollectionIds = activeCollectionFilterIds,
                    selectedTagIds = activeTagFilterIds,
                    collectionArticleIds = collectionArticleIds,
                    tagArticleIds = tagArticleIds,
                    onOpenFilters = { showLibraryFilterSheet = true },
                    onManageLabels = openLabelManager,
                    onOpenArticle = onOpenArticle,
                    onArchiveArticle = archiveArticle,
                    onDeleteArticle = deleteArticle,
                )
                ReaderScreen.Notes -> LibraryAnnotationsScreen(repository, articles, notesListState, topInset, onOpen = { target ->
                    openNotesFor = target.id
                    onOpenArticle(target)
                })
                ReaderScreen.Search -> Unit
                ReaderScreen.Archive -> ArchiveScreen(
                    listState = archiveListState,
                    articles = archivedArticles,
                    repository = repository,
                    statusBarInset = topInset,
                    onPreviewReady = { previewRefresh++ },
                    onOpenArticle = onOpenArticle,
                    onRestoreArticle = restoreArticle,
                    onDeleteArticle = deleteArticle,
                )
                ReaderScreen.Article -> article?.let { currentArticle -> ArticleScreen(
                    article = currentArticle,
                    articleDetails = currentArticleDetails,
                    externalScrollState = readerListState,
                    externalDocument = readerDocument,
                    focusItem = readerFocusItem,
                    savedHighlightFragments = savedHighlightFragments,
                    selectionState = readerSelection,
                    statusBarInset = topInset,
                    selectedProcessorId = selectedProcessorId,
                    selectedMarkdownRenderer = selectedMarkdownRenderer,
                    showArticleMenu = showArticleMenu && captureFeedback == null,
                    showTypographySheet = showReaderTypography && captureFeedback == null,
                    processingProcessor = processingProcessor,
                    processingError = processingError,
                    favorite = currentArticle.saved?.isFavorite == true,
                    isRead = currentArticle.complete,
                    progress = maxOf(readerOpeningFraction, currentArticle.saved?.readProgress ?: 0f) * 100f,
                    onReaderControlsVisibilityChange = { readerControlsVisible = it },
                    onReaderScroll = { readerActionsExpanded = false },
                    useSerif = readerUseSerif,
                    fontSizeSp = readerFontSizeSp,
                    lineSpacing = readerLineSpacing,
                    readerTheme = readerTheme,
                    onTypographyChange = onReaderTypographyChange,
                    onReaderThemeChange = onReaderThemeChange,
                    onTypographySheetChange = { showReaderTypography = it },
                    onFavorite = { setArticleFavorite(currentArticle, currentArticle.saved?.isFavorite != true) },
                    onBack = { screen = previousScreen },
                    onToggleRead = { setArticleRead(currentArticle, !currentArticle.complete) },
                    onMenu = { showArticleMenu = true },
                    onDismissMenu = { showArticleMenu = false },
                    onArchiveToggle = {
                        if (currentArticle.archivedAt == null) archiveArticle(currentArticle) else restoreArticle(currentArticle)
                        screen = previousScreen
                    },
                    onProgress = { value -> readerProgress.value = maxOf(readerProgress.value, value) },
                    onReadToEnd = { setArticleRead(currentArticle, true) },
                    onSelectProcessor = onProcessorSelected,
                    onSelectMarkdownRenderer = { selectedMarkdownRenderer = it.storedValue },
                    onReprocess = { reprocess(ProcessorId.KLEAD.storedValue) },
                    onUseAsPrimary = {
                        scope.launch {
                        try { repository.selectPrimary(currentArticle.id, selectedProcessorId); showMessage = "Resultado definido como conteúdo principal." }
                        catch (exception: Exception) { showMessage = exception.message ?: "Não foi possível selecionar este resultado." }
                        }
                    },
                ) }
                ReaderScreen.Settings -> Unit
                    }
                    }
                }
            }
            if (!useHaze) {
                if (isReader && article != null) {
                        AnimatedVisibility(
                            visible = showReaderControls,
                            enter = if (reduceReaderMotion) EnterTransition.None else fadeIn(),
                            exit = if (reduceReaderMotion) ExitTransition.None else fadeOut(),
                            modifier = Modifier.align(Alignment.TopCenter),
                        ) {
                            ReaderTopActions(
                                onBack = { screen = previousScreen },
                                showTypographySheet = showReaderTypography && captureFeedback == null,
                                isRead = article.complete,
                                onTypography = { showReaderTypography = true },
                                onToggleRead = { setArticleRead(article, !article.complete) },
                                showArticleMenu = showArticleMenu && captureFeedback == null,
                                onMenu = { showArticleMenu = true },
                                onDismissMenu = { showArticleMenu = false },
                                article = article,
                                articleDetails = currentArticleDetails,
                                selectedProcessorId = selectedProcessorId,
                                selectedMarkdownRenderer = selectedMarkdownRenderer,
                                processingProcessor = processingProcessor,
                                processingError = processingError,
                                favorite = article.saved?.isFavorite == true,
                                isLinkArticle = article.saved?.sourceKind == SourceKind.LINK,
                                savedUrl = article.saved?.url,
                                onFavorite = { setArticleFavorite(article, article.saved?.isFavorite != true) },
                                onSelectProcessor = onProcessorSelected,
                                onSelectMarkdownRenderer = { selectedMarkdownRenderer = it.storedValue },
                                onReprocess = { reprocess(ProcessorId.KLEAD.storedValue) },
                                onUseAsPrimary = {
                                    scope.launch {
                                        try { articleKey?.let { repository.selectPrimary(it, selectedProcessorId) } }
                                        catch (exception: Exception) { showMessage = exception.message ?: "Não foi possível selecionar este resultado." }
                                    }
                                },
                                useRealGlass = false,
                                refractionPercent = glassRefractionPercent,
                                readabilityPercent = glassReadabilityPercent,
                                onArchiveToggle = {
                                    if (article.archivedAt == null) archiveArticle(article) else restoreArticle(article)
                                    screen = previousScreen
                                },
                                modifier = Modifier.padding(top = bars.calculateTopPadding()),
                            )
                        }
                }
                if (isReader || screen in setOf(ReaderScreen.Library, ReaderScreen.Notes, ReaderScreen.Archive)) screenDock(Modifier.align(Alignment.BottomCenter))
            }
            if (!useHaze) pendingUndo?.takeIf { it.kind == UndoKind.Delete }?.let { action ->
                UndoActionBar(
                    message = if (action.kind == UndoKind.Delete) "Artigo excluído" else "Artigo arquivado",
                    onUndo = undoPendingAction,
                    onDismiss = dismissPendingAction,
                    useHaze = false,
                    darkTheme = darkTheme,
                    refractionPercent = glassRefractionPercent,
                    readabilityPercent = glassReadabilityPercent,
                    level = SurfaceLevel.Translucent,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp)
                        .padding(bottom = navigation.calculateBottomPadding() + 88.dp),
                )
            }
        }
      }
    }

    val readerOverlays: @Composable () -> Unit = {
        if (screen == ReaderScreen.Search) {
            ExpandedFullScreenSearchBar(
                state = searchBarState,
                inputField = {
                    SearchBarDefaults.InputField(
                        textFieldState = searchTextFieldState,
                        searchBarState = searchBarState,
                        onSearch = {},
                        placeholder = { Text("Título, autor ou site") },
                        leadingIcon = {
                            IconButton(onClick = closeSearch) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
                            }
                        },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                IconButton(onClick = clearQuery) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Limpar busca")
                                }
                            }
                        },
                    )
                },
                content = {
                    SearchScreen(
                        listState = searchListState,
                        query = query,
                        filter = searchFilter,
                        articles = activeArticles,
                        repository = repository,
                        onPreviewReady = { previewRefresh++ },
                        onQueryChange = updateQuery,
                        onFilter = { searchFilter = it },
                        onOpenArticle = onOpenArticle,
                        onArchiveArticle = archiveArticle,
                        onDeleteArticle = deleteArticle,
                    )
                },
            )
        }
        val panel = readerActionPanel
        if (isReader && article != null && captureFeedback == null) {
            AnimatedVisibility(
                visible = panel == ReaderActionPanel.Search,
                enter = if (reduceReaderMotion) EnterTransition.None else expandVertically(expandFrom = Alignment.Bottom, animationSpec = androidx.compose.animation.core.spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy)) + fadeIn(androidx.compose.animation.core.tween(160)),
                exit = if (reduceReaderMotion) ExitTransition.None else shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = androidx.compose.animation.core.tween(180)) + fadeOut(androidx.compose.animation.core.tween(160)),
                modifier = Modifier.fillMaxSize(),
            ) {
                ReaderArticleSearchScreen(
                    title = article.title, navigation = readerDocument?.navigation, search = readerSearch,
                    onJump = ::jumpToReaderItem, onDismiss = { readerActionPanel = null },
                )
            }
        }
        if (isReader && article != null && panel != null && panel != ReaderActionPanel.Search && captureFeedback == null) {
            ReaderActionSheet(
                panel = panel, articleId = article.id, title = article.title,
                navigation = readerDocument?.navigation,
                currentItem = readerListState.firstVisibleItemIndex,
                speech = speech, repository = repository, search = readerSearch,
                initialQuote = selectedQuote,
                onQuoteConsumed = { selectedQuote = null },
                onJump = ::jumpToReaderItem,
                onDismiss = { readerActionPanel = null; selectedQuote = null },
            )
        }
        if (showManualLinkSheet && captureFeedback == null) {
            ManualLinkSheet(onDismiss = { showManualLinkSheet = false }, onAccepted = { message ->
                showManualLinkSheet = false
                scope.launch { snackbarHostState.showSnackbar(message) }
            })
        }
        if (showLibraryFilterSheet && captureFeedback == null) {
            ModalBottomSheet(
                onDismissRequest = { showLibraryFilterSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = FolioPalette.Surface,
                contentColor = FolioPalette.Ink,
                tonalElevation = 0.dp,
                scrimColor = Color.Black.copy(alpha = .38f),
                dragHandle = {
                    Box(
                        Modifier.padding(vertical = 10.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(FolioPalette.Border),
                    )
                },
            ) {
                LibraryFilterSheetContent(
                    articles = activeArticles,
                    filter = selectedFilter,
                    collections = collections,
                    tags = tags,
                    selectedCollectionIds = selectedCollectionIds,
                    selectedTagIds = selectedTagIds,
                    onFilterChange = { selectedFilter = it },
                    onCollectionToggle = { id, checked ->
                        selectedCollectionIds = if (checked) selectedCollectionIds + id else selectedCollectionIds - id
                    },
                    onTagToggle = { id, checked ->
                        selectedTagIds = if (checked) selectedTagIds + id else selectedTagIds - id
                    },
                    onClear = {
                        selectedFilter = ReadingFilter.All
                        selectedCollectionIds = emptySet()
                        selectedTagIds = emptySet()
                    },
                    onManage = { openLabelManager(null) },
                )
            }
        }
        if (showLibraryLabelManagerSheet && captureFeedback == null) {
            ModalBottomSheet(
                onDismissRequest = {
                    showLibraryLabelManagerSheet = false
                    labelManagerArticleId = null
                    labelManagerError = null
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = FolioPalette.Surface,
                contentColor = FolioPalette.Ink,
                tonalElevation = 0.dp,
                scrimColor = Color.Black.copy(alpha = .38f),
                dragHandle = {
                    Box(
                        Modifier.padding(vertical = 10.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(FolioPalette.Border),
                    )
                },
            ) {
                LibraryLabelManagerSheetContent(
                    articleId = labelManagerArticleId,
                    collections = collections,
                    tags = tags,
                    assignedCollectionIds = assignedCollectionIds,
                    assignedTagIds = assignedTagIds,
                    errorMessage = labelManagerError,
                    onClearError = { labelManagerError = null },
                    onToggleCollection = { id, included ->
                        labelManagerArticleId?.let { articleId ->
                            launchLabelAction { repository.setArticleCollection(articleId, id, included) }
                        }
                    },
                    onToggleTag = { id, included ->
                        labelManagerArticleId?.let { articleId ->
                            launchLabelAction { repository.setArticleTag(articleId, id, included) }
                        }
                    },
                    onCreateCollection = { name -> launchLabelAction { repository.createCollection(name) } },
                    onRenameCollection = { id, name -> launchLabelAction { repository.renameCollection(id, name) } },
                    onDeleteCollection = { id -> launchLabelAction { repository.deleteCollection(id) } },
                    onCreateTag = { name -> launchLabelAction { repository.createTag(name) } },
                    onRenameTag = { id, name -> launchLabelAction { repository.renameTag(id, name) } },
                    onDeleteTag = { id -> launchLabelAction { repository.deleteTag(id) } },
                )
            }
        }
        showMessage?.takeIf { captureFeedback == null }?.let { message ->
            FolioAlertDialog(onDismiss = { showMessage = null }, title = null,
                confirm = "Fechar", onConfirm = { showMessage = null },
                accent = FolioPalette.Olive, confirmInk = MaterialTheme.colorScheme.onPrimary) {
                Text(message, color = FolioPalette.Ink, style = MaterialTheme.typography.bodyLarge)
            }
        }
        pendingDeleteConfirmation?.takeIf { captureFeedback == null }?.let { confirmation ->
            FolioAlertDialog(onDismiss = { pendingDeleteConfirmation = null }, title = "Excluir artigo?",
                confirm = "Excluir", onConfirm = confirmDeleteArticle, dismiss = "Cancelar",
                destructive = true, destructiveAccent = FolioPalette.Clay,
                confirmInk = MaterialTheme.colorScheme.onPrimary) {
                Text("\"${confirmation.article.title}\" será removido definitivamente após o período de desfazer.",
                    color = FolioPalette.Secondary)
            }
        }
    }

    if (screen == ReaderScreen.Settings) {
        // A separate, opaque destination. On palette change discard recorded backdrop layers
        // rather than showing a frame of the old palette through the new ink.
        key(darkTheme) {
            FolioScene(
                modifier = Modifier.fillMaxSize(),
                background = {
                    SettingsScreen(
                        themeChoice = themeChoice,
                        darkTheme = darkTheme,
                        onThemeChoice = onThemeChoice,
                        reduceTransparency = reduceTransparency,
                        onReduceTransparencyChange = onReduceTransparencyChange,
                        statusBarInset = bars.calculateTopPadding(),
                        syncRepository = repository,


                        onBack = closeSettings,
                        scrollState = settingsScrollState,
                        queueOpenRequest = queueOpenRequest,
                    )
                },
                content = { readerOverlays() },
            )
        }
    } else if (useHaze) {
        FolioScene(
            modifier = Modifier.fillMaxSize(),
            background = { screenScaffold() },
            content = {
                Box(Modifier.fillMaxSize()) {
                    if (isReader && article != null) {
                        AnimatedVisibility(
                            visible = showReaderControls,
                            enter = if (reduceReaderMotion) EnterTransition.None else fadeIn(),
                            exit = if (reduceReaderMotion) ExitTransition.None else fadeOut(),
                            modifier = Modifier.align(Alignment.TopCenter),
                        ) {
                            ReaderTopActions(
                                onBack = { screen = previousScreen },
                                showTypographySheet = showReaderTypography && captureFeedback == null,
                                isRead = article.complete,
                                onTypography = { showReaderTypography = true },
                                onToggleRead = { setArticleRead(article, !article.complete) },
                                showArticleMenu = showArticleMenu && captureFeedback == null,
                                onMenu = { showArticleMenu = true },
                                onDismissMenu = { showArticleMenu = false },
                                article = article,
                                articleDetails = currentArticleDetails,
                                selectedProcessorId = selectedProcessorId,
                                selectedMarkdownRenderer = selectedMarkdownRenderer,
                                processingProcessor = processingProcessor,
                                processingError = processingError,
                                favorite = article.saved?.isFavorite == true,
                                isLinkArticle = article.saved?.sourceKind == SourceKind.LINK,
                                savedUrl = article.saved?.url,
                                onFavorite = { setArticleFavorite(article, article.saved?.isFavorite != true) },
                                onSelectProcessor = onProcessorSelected,
                                onSelectMarkdownRenderer = { selectedMarkdownRenderer = it.storedValue },
                                onReprocess = { reprocess(ProcessorId.KLEAD.storedValue) },
                                onUseAsPrimary = {
                                    scope.launch {
                                        try { articleKey?.let { repository.selectPrimary(it, selectedProcessorId) } }
                                        catch (exception: Exception) { showMessage = exception.message ?: "Não foi possível selecionar este resultado." }
                                    }
                                },
                                useRealGlass = true,
                                refractionPercent = glassRefractionPercent,
                                readabilityPercent = glassReadabilityPercent,
                                onArchiveToggle = {
                                    if (article.archivedAt == null) archiveArticle(article) else restoreArticle(article)
                                    screen = previousScreen
                                },
                                modifier = Modifier.padding(top = bars.calculateTopPadding()),
                            )
                        }
                    } else {
                    }
                    if (isReader || screen in setOf(ReaderScreen.Library, ReaderScreen.Notes, ReaderScreen.Archive)) screenDock(Modifier.align(Alignment.BottomCenter))
                    pendingUndo?.takeIf { it.kind == UndoKind.Delete }?.let { action ->
                        UndoActionBar(
                            message = if (action.kind == UndoKind.Delete) "Artigo removido" else "Artigo arquivado",
                            onUndo = undoPendingAction,
                            onDismiss = dismissPendingAction,
                            useHaze = screen == ReaderScreen.Settings,
                            darkTheme = darkTheme,
                            refractionPercent = glassRefractionPercent,
                            readabilityPercent = glassReadabilityPercent,
                            level = if (screen == ReaderScreen.Settings) SurfaceLevel.Real else SurfaceLevel.Translucent,
                            modifier = Modifier.align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp)
                                .padding(bottom = navigation.calculateBottomPadding() + 88.dp),
                        )
                    }
                    CaptureStatusBar(
                        feedback = captureFeedback,
                        useHaze = true,
                        darkTheme = darkTheme,
                        refractionPercent = glassRefractionPercent,
                        readabilityPercent = glassReadabilityPercent,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = bars.calculateTopPadding()),
                    )
                    readerOverlays()
                }
            },
        )
    } else {
        FolioScene(modifier = Modifier.fillMaxSize(), background = { screenScaffold() }, content = {
            CaptureStatusBar(
                feedback = captureFeedback,
                useHaze = false,
                darkTheme = darkTheme,
                refractionPercent = glassRefractionPercent,
                readabilityPercent = glassReadabilityPercent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = bars.calculateTopPadding()),
            )
            readerOverlays()
        })
    }


}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainDestinationTopBar(
    screen: ReaderScreen,
    syncing: Boolean,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
) {
    val title = when (screen) {
        ReaderScreen.Library -> "Biblioteca"
        ReaderScreen.Notes -> "Notas"
        ReaderScreen.Archive -> "Arquivo"
        else -> ""
    }
    TopAppBar(
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge)
        },
        actions = {
            if (syncing) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(horizontal = 8.dp).size(20.dp),
                    strokeWidth = 2.dp,
                )
            }
            IconButton(onClick = onSearch) {
                Icon(Icons.Outlined.Search, contentDescription = "Buscar artigos")
            }
            if (screen == ReaderScreen.Library) {
                IconButton(onClick = onAdd) {
                    Icon(Icons.Filled.Add, contentDescription = "Adicionar artigo")
                }
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "Ajustes")
            }
        },
        windowInsets = TopAppBarDefaults.windowInsets,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}


@Composable
internal fun MainNavigationBar(
    selected: ReaderScreen,
    onSelect: (ReaderScreen) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        readerNavigationItems.forEach { item ->
            val destination = ReaderScreen.valueOf(item.id)
            val isSelected = destination == selected
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(destination) },
                modifier = Modifier.semantics { contentDescription = item.label },
                icon = {
                    Icon(
                        if (isSelected) item.selectedIcon else item.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(item.label, maxLines = 2, textAlign = TextAlign.Center) },
                alwaysShowLabel = true,
            )
        }
    }
}


private fun materialPreviewArticle(
    id: String,
    url: String,
    title: String,
    source: String,
    author: String,
    minutes: Int,
    createdAt: String,
    read: Boolean,
): Article {
    val savedAt = Instant.parse(createdAt).toEpochMilli()
    val saved = SavedArticle(
        id = id,
        url = url,
        title = title,
        author = author,
        excerpt = null,
        sourceKind = SourceKind.LINK,
        snapshotFile = null,
        primaryMarkdown = "# $title\n\nConteúdo de demonstração para a prévia da Biblioteca.",
        primaryProcessor = null,
        createdAt = savedAt,
        error = null,
        isRead = read,
    )
    return Article(
        id = id,
        title = title,
        source = source,
        detail = author,
        minutes = minutes,
        complete = read,
        markdown = saved.primaryMarkdown,
        saved = saved,
        savedAt = savedAt,
    )
}

@Composable
internal fun MaterialLibraryDestinationPreview(darkTheme: Boolean) {
    val articles = remember {
        listOf(
            materialPreviewArticle(
                "preview-neuralink", "https://waitbutwhy.com/2017/04/neuralink.html",
                "Neuralink and the Brain's Magical Future", "waitbutwhy.com", "Tim Urban", 189,
                "2026-12-18T10:30:00Z", false,
            ),
            materialPreviewArticle(
                "preview-exploration", "https://www.theguardian.com/science/2024/apr/27/exploration",
                "We live in a golden time of exploration: astronomer Lisa Kaltenegger on the hunt for signs of extraterrestrial life",
                "theguardian.com", "Emma Beddington", 10, "2026-12-18T09:15:00Z", true,
            ),
            materialPreviewArticle(
                "preview-solar", "https://www.theguardian.com/science/2024/feb/20/solar-storms",
                "Solar storms, ice cores and nuns' teeth: the new science of history",
                "theguardian.com", "Jacob Mikanowski", 24, "2026-12-18T08:30:00Z", false,
            ),
            materialPreviewArticle(
                "preview-internet", "https://ourworldindata.org/data-insights/internet-use",
                "Internet use became the norm for humanity only very recently",
                "ourworldindata.org", "Simon van Teutem", 12, "2026-12-18T07:00:00Z", false,
            ),
            materialPreviewArticle(
                "preview-technology", "https://ourworldindata.org/technology-long-run",
                "Technology over the long run: zoom out to see how dramatically the world can change within a lifetime",
                "ourworldindata.org", "Max Roser", 10, "2026-12-18T06:00:00Z", false,
            ),
        )
    }
    FolioTheme(
        darkTheme = darkTheme,
        reduceTransparency = true,
        reduceMotion = true,
        dynamicColor = false,
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).testTag("preview-root")) {
            Scaffold(
                topBar = {
                    CompactGlassHeader(compact = false, activeUnread = articles.count { !it.complete }, onSettings = {}, onAddLink = {})
                },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Box(Modifier.fillMaxSize().padding(innerPadding)) {
                    LibraryScreen(
                        listState = rememberLazyListState(),
                        articles = articles,
                        repository = null,
                        statusBarInset = 0.dp,
                        onPreviewReady = {},
                        query = "",
                        onQueryChange = {},
                        filter = ReadingFilter.All,
                        sort = ArticleSort.Newest,
                        onSort = {},
                        onOpenArticle = {},
                        onArchiveArticle = {},
                        onDeleteArticle = {},
                    )
                    ReaderFloatingToolbar(ReaderScreen.Library, 0.dp, onSelect = {}, modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
}

@Composable
private fun CaptureStatusBar(
    feedback: CaptureFeedback?,
    useHaze: Boolean,
    darkTheme: Boolean,
    refractionPercent: Int,
    readabilityPercent: Int,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val reduceTransparency = LocalReduceTransparency.current
    // L1 keeps Haze's own material fill; the L2 fallback is pinned to a 0.88 veil so the
    // Secondary subtitle keeps >= 4.5:1 against the densest veil.
    val effectiveVeilAlpha = if (reduceTransparency) 0.98f else 0.88f
    val subtitleLegible = effectiveVeilAlpha >= 0.86f
    AnimatedVisibility(
        visible = feedback != null,
        modifier = modifier,
        enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
        exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
    ) {
        val status = feedback ?: return@AnimatedVisibility
        val isSaving = status.phase == CapturePhase.Saving
        FloatingMaterialContainer(
            useHaze = useHaze,
            darkTheme = darkTheme,
            refractionPercent = refractionPercent,
            readabilityPercent = readabilityPercent,
            level = SurfaceLevel.Real,
            shape = RoundedCornerShape(18.dp),
            veilAlphaOverride = 0.88f,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnimatedContent(
                        targetState = status.phase,
                        transitionSpec = {
                            if (reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                            else fadeIn() togetherWith fadeOut()
                        },
                        label = "capture-status-indicator",
                    ) { phase ->
                        when (phase) {
                            CapturePhase.Saving -> FolioLoadingIndicator(size = 30.dp, color = FolioPalette.Olive, label = "Salvando artigo")
                            CapturePhase.Saved -> Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(FolioPalette.OfflineSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = FolioPalette.Offline,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            CapturePhase.Failed -> Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(FolioPalette.Muted),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = FolioPalette.Clay,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                    AnimatedContent(
                        targetState = status.phase,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            if (reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                            else fadeIn() togetherWith fadeOut()
                        },
                        label = "capture-status-copy",
                    ) { phase ->
                        Column {
                            Text(
                                text = when (phase) {
                                    CapturePhase.Saving -> "Adicionando artigo"
                                    CapturePhase.Saved -> "Artigo pronto para ler"
                                    CapturePhase.Failed -> "Não foi possível salvar"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = FolioPalette.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (subtitleLegible) {
                                Text(
                                    text = when (phase) {
                                        CapturePhase.Saving -> "Capturando e preparando para leitura offline"
                                        CapturePhase.Saved -> "Salvo neste dispositivo. Disponível offline."
                                        CapturePhase.Failed -> status.message ?: "Tente compartilhar o link novamente."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FolioPalette.Secondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = isSaving,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
                    exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = FolioPalette.Olive,
                        trackColor = FolioPalette.OliveSoft,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    listState: androidx.compose.foundation.lazy.LazyListState,
    articles: List<Article>,
    repository: ArticleRepository?,
    statusBarInset: Dp,
    onPreviewReady: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    filter: ReadingFilter,
    sort: ArticleSort,
    onSort: (ArticleSort) -> Unit,
    onFilterChange: (ReadingFilter) -> Unit = {},
    selectedCollectionIds: Set<String> = emptySet(),
    selectedTagIds: Set<String> = emptySet(),
    collectionArticleIds: Map<String, Set<String>> = emptyMap(),
    tagArticleIds: Map<String, Set<String>> = emptyMap(),
    onOpenFilters: () -> Unit = {},
    onManageLabels: (String?) -> Unit = {},
    onOpenArticle: (Article) -> Unit,
    onArchiveArticle: (Article) -> Unit,
    onDeleteArticle: (Article) -> Unit,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val filtered = remember(
        articles, filter, sort, query, selectedCollectionIds, selectedTagIds,
        collectionArticleIds, tagArticleIds,
    ) {
        val matching = when (filter) {
            ReadingFilter.All -> articles
            ReadingFilter.Unread -> articles.filterNot { it.complete }
            ReadingFilter.Completed -> articles.filter { it.complete }
        }
        val organized = matching.filter { item ->
            matchesOrganizationFilters(
                item.id, selectedCollectionIds, selectedTagIds,
                collectionArticleIds, tagArticleIds,
            )
        }
        val terms = query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        val searched = organized.filter { item ->
            val fields = "${item.title} ${item.source} ${item.detail}"
            terms.all { fields.contains(it, ignoreCase = true) }
        }
        when (sort) {
            ArticleSort.Newest -> searched.sortedByDescending { it.saved?.createdAt ?: 0L }
            ArticleSort.Oldest -> searched.sortedBy { it.saved?.createdAt ?: 0L }
            ArticleSort.Title -> searched.sortedBy { it.title.lowercase() }
        }
    }
    val visibleArticles = filtered
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(Color.Transparent),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = statusBarInset + 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item(key = "filters_and_sort") {
            val totalCount = articles.size
            val unreadCount = articles.count { !it.complete }
            val readCount = articles.count { it.complete }
            val chipCounts = listOf(totalCount, unreadCount, readCount)
            var sortAnchor by remember { mutableStateOf(Rect.Zero) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    val selectedIndex = ReadingFilter.entries.indexOf(filter).coerceAtLeast(0)
                    val organizationFilterCount = selectedCollectionIds.size + selectedTagIds.size
                    FolioFilledButton(
                        onClick = onOpenFilters,
                        height = 40.dp,
                        horizontalPadding = 12.dp,
                        shape = MaterialTheme.shapes.medium,
                        label = "Abrir filtros. Estado: ${filter.label}; ${selectedCollectionIds.size} coleções e ${selectedTagIds.size} tags selecionadas.",
                        surface = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier,
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${filter.label} · ${chipCounts[selectedIndex]}" +
                                    if (organizationFilterCount > 0) " · +$organizationFilterCount" else "",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = FolioPalette.Ink,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = FolioPalette.Secondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Box(Modifier.onGloballyPositioned { sortAnchor = it.boundsInWindow() }) {
                    FolioFilledButton(
                        onClick = { sortMenuExpanded = true },
                        height = 40.dp, horizontalPadding = 12.dp, shape = MaterialTheme.shapes.medium, label = "Ordenar artigos. Ordem atual: ${sort.label}", surface = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier,
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = null,
                                tint = FolioPalette.Olive,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = sort.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = FolioPalette.Ink,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = FolioPalette.Secondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    if (sortMenuExpanded && sortAnchor != Rect.Zero) FolioDropdownMenu(sortAnchor, { sortMenuExpanded = false },
                        ArticleSort.entries.map { option ->
                            FolioMenuItem(option.label, if (sort == option) Icons.Outlined.Check else null, selected = sort == option) { onSort(option); sortMenuExpanded = false }
                        })
                }
            }
        }
        if (query.isNotBlank()) {
            item(key = "active_search_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${visibleArticles.size} ${if (visibleArticles.size == 1) "resultado" else "resultados"} para \"${query.trim()}\"",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioPalette.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    FolioTextButton("Limpar", { onQueryChange("") }, accent = FolioPalette.Olive)
                }
            }
        }
        if (articles.isEmpty()) {
            item(key = "empty") {
                EmptyState("Biblioteca vazia", "Adicione ou compartilhe um link para salvar seu primeiro artigo.")
            }
            item(key = "empty_manage_labels") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    FolioTextButton("Gerenciar coleções e tags", { onManageLabels(null) }, accent = FolioPalette.Olive)
                }
            }
        } else if (visibleArticles.isEmpty()) {
            item(key = "empty") { EmptyState("Nenhum artigo neste filtro", "Experimente outra seleção para continuar explorando.") }
        } else if (sort == ArticleSort.Title) {
            item(key = "title_spacer") { Spacer(Modifier.height(14.dp)) }
            items(visibleArticles, key = { it.id }) { item ->
                ArticleRow(item, onClick = { onOpenArticle(item) }, modifier = Modifier.animateItem(), repository = repository, onPreviewReady = onPreviewReady, onArchive = { onArchiveArticle(item) }, onDelete = { onDeleteArticle(item) }, onManageLabels = { onManageLabels(item.id) })
            }
        } else {
            val monthGroups = visibleArticles.groupBy { it.savedDate().withDayOfMonth(1) }
            monthGroups.forEach { (month, monthArticles) ->
                item(key = "month-${month}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = month.format(articleMonthFormatter).uppercase(Locale("pt", "BR")),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = FolioPalette.Tertiary,
                            maxLines = 1,
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            thickness = 1.dp,
                            color = FolioPalette.Border,
                        )
                    }
                }
                items(monthArticles, key = { it.id }) { item ->
                    ArticleRow(item, onClick = { onOpenArticle(item) }, modifier = Modifier.animateItem(), repository = repository, onPreviewReady = onPreviewReady, onArchive = { onArchiveArticle(item) }, onDelete = { onDeleteArticle(item) }, onManageLabels = { onManageLabels(item.id) })
                }
            }
        }
    }
}

@Composable
private fun ArchiveScreen(
    listState: androidx.compose.foundation.lazy.LazyListState,
    articles: List<Article>,
    repository: ArticleRepository,
    statusBarInset: Dp,
    onPreviewReady: () -> Unit,
    onOpenArticle: (Article) -> Unit,
    onRestoreArticle: (Article) -> Unit,
    onDeleteArticle: (Article) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(Color.Transparent),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = statusBarInset + 12.dp, bottom = 128.dp),
    ) {
        if (articles.isEmpty()) {
            item(key = "empty") {
                EmptyState("Nenhum artigo arquivado", "Artigos arquivados aparecerão aqui e poderão ser restaurados.")
            }
        } else {
            items(articles, key = { it.id }) { item ->
                ArticleRow(
                    article = item,
                    onClick = { onOpenArticle(item) },
                    modifier = Modifier.animateItem(),
                    repository = repository,
                    onPreviewReady = onPreviewReady,
                    onRestore = { onRestoreArticle(item) },
                    onDelete = { onDeleteArticle(item) },
                )
            }
        }
    }
}

@Composable
private fun SearchScreen(
    listState: androidx.compose.foundation.lazy.LazyListState,
    query: String,
    filter: SearchFilter,
    articles: List<Article>,
    repository: ArticleRepository,
    onPreviewReady: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilter: (SearchFilter) -> Unit,
    onOpenArticle: (Article) -> Unit,
    onArchiveArticle: (Article) -> Unit,
    onDeleteArticle: (Article) -> Unit,
) {
    val results = remember(query, filter, articles) {
        val terms = query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        articles.filter { article ->
            val field = when (filter) {
                SearchFilter.All -> "${article.title} ${article.source} ${article.detail}"
                SearchFilter.Titles -> article.title
                SearchFilter.Sources -> article.source
            }
            terms.all { field.contains(it, ignoreCase = true) }
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp),
    ) {
        FilterRow(
            labels = SearchFilter.entries.map { it.label },
            selectedIndex = SearchFilter.entries.indexOf(filter),
            onSelect = { onFilter(SearchFilter.entries[it]) },
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (query.isBlank()) "Artigos disponíveis"
                else "${results.size} ${if (results.size == 1) "resultado" else "resultados"}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            if (query.isNotBlank()) {
                TextButton(onClick = { onQueryChange("") }) { Text("Limpar") }
            }
        }
        if (results.isEmpty()) {
            EmptyState(
                if (query.isBlank()) "Sua biblioteca está vazia" else "Nada encontrado",
                if (query.isBlank()) "Salve um artigo para encontrá-lo aqui."
                else "Tente outro título, autor ou site.",
                Modifier.padding(top = 20.dp),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(results, key = { it.id }) { item ->
                    ArticleRow(
                        item,
                        onClick = { onOpenArticle(item) },
                        modifier = Modifier.animateItem(),
                        repository = repository,
                        onPreviewReady = onPreviewReady,
                        onArchive = { onArchiveArticle(item) },
                        onDelete = { onDeleteArticle(item) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArticleScreen(
    article: Article,
    articleDetails: ArticleDetails?,
    statusBarInset: Dp,
    selectedProcessorId: String,
    selectedMarkdownRenderer: String,
    showArticleMenu: Boolean,
    showTypographySheet: Boolean = false,
    processingProcessor: String?,
    processingError: String?,
    favorite: Boolean,
    isRead: Boolean,
    progress: Float,
    useSerif: Boolean,
    fontSizeSp: Int,
    lineSpacing: ReaderLineSpacing,
    readerTheme: ReaderThemeChoice = ReaderThemeChoice.System,
    onTypographyChange: (Boolean, Int, ReaderLineSpacing) -> Unit,
    onReaderThemeChange: (ReaderThemeChoice) -> Unit = {},
    onTypographySheetChange: (Boolean) -> Unit = {},
    onBack: () -> Unit = {},
    onToggleRead: () -> Unit = {},
    onMenu: () -> Unit = {},
    onDismissMenu: () -> Unit = {},
    onFavorite: () -> Unit,
    onArchiveToggle: () -> Unit,
    onProgress: (Float) -> Unit,
    onReaderControlsVisibilityChange: (Boolean) -> Unit = {},
    onReaderScroll: () -> Unit = {},
    onReadToEnd: () -> Unit,
    onSelectProcessor: (String) -> Unit,
    onSelectMarkdownRenderer: (MarkdownRenderer) -> Unit,
    onReprocess: () -> Unit,
    onUseAsPrimary: () -> Unit,
    externalScrollState: androidx.compose.foundation.lazy.LazyListState? = null,
    externalDocument: ReaderDocument? = null,
    focusItem: Int? = null,
    savedHighlightFragments: Map<Int, List<String>> = emptyMap(),
    onQuoteSelected: ((String) -> Unit)? = null,
    onHighlightSelected: ((String) -> Unit)? = null,
    onSpeakSelected: ((String) -> Unit)? = null,
    selectionState: SelectionState? = null,
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val positionStore = remember(context) { ReaderPositionStore(context) }
    val scrollState = externalScrollState ?: key(article.id) { rememberLazyListState() }

    val initialResumePercent = remember(article.id) { progress.coerceIn(0f, 100f) }
    val contentMarkdown = articleDetails?.article?.takeIf { it.id == article.id }?.primaryMarkdown ?: article.saved?.primaryMarkdown.orEmpty()
    val document = if (externalScrollState != null) externalDocument else rememberReaderDocument(contentMarkdown, article.saved?.id, article.title, article.saved?.author)
    val documentIndex = document?.index
    var restored by remember(article.id, documentIndex?.identity) { mutableStateOf(false) }
    val controlsDirectionThresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val density = LocalDensity.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val layoutKey = remember(useSerif, fontSizeSp, lineSpacing, density, configuration.screenWidthDp, configuration.screenHeightDp) {
        "material-markdown-lazy-v1|$useSerif|$fontSizeSp|$lineSpacing|${density.density}|${density.fontScale}|${configuration.screenWidthDp}|${configuration.screenHeightDp}"
    }
    fun currentFraction(index: ReaderDocumentIndex): Float {
        if (scrollState.layoutInfo.totalItemsCount == index.itemCount && scrollState.canScrollBackward && !scrollState.canScrollForward) return 1f
        val item = scrollState.firstVisibleItemIndex
        val size = scrollState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == item }?.size ?: 0
        return index.fractionAt(item, scrollState.firstVisibleItemScrollOffset, size)
    }
    val readProgress by remember(documentIndex, scrollState) {
        derivedStateOf { documentIndex?.let { currentFraction(it) * 100f } ?: initialResumePercent }
    }
    fun currentPosition(index: ReaderDocumentIndex) = LazyReaderPosition(
        index.identity, layoutKey, scrollState.firstVisibleItemIndex,
        scrollState.firstVisibleItemScrollOffset, currentFraction(index),
    )

    LaunchedEffect(article.id, documentIndex, layoutKey) {
        val index = documentIndex ?: return@LaunchedEffect
        if (isInspection || contentMarkdown.isBlank()) return@LaunchedEffect
        snapshotFlow { scrollState.layoutInfo.totalItemsCount }.first { it == index.itemCount }
        if (!restored) {
            val saved = positionStore.loadLazy(article.id)
            val legacy = positionStore.load(article.id)
            val fraction = legacy?.takeIf { it.range > 0 }?.let { it.offset.toFloat() / it.range }
                ?: initialResumePercent / 100f
            val (item, offset) = saved?.target(index, layoutKey) ?: (index.itemAtFraction(fraction) to 0)
            scrollState.scrollToItem(item, offset)
            restored = true
        }
        var lastCheckpoint = 0L
        var lastPosition: LazyReaderPosition? = null
        snapshotFlow { currentPosition(index) to scrollState.isScrollInProgress }
            .collect { (position, scrolling) ->
                val now = android.os.SystemClock.elapsedRealtime()
                if (position != lastPosition && (!scrolling || now - lastCheckpoint >= 500L)) {
                    positionStore.saveLazy(article.id, position)
                    lastPosition = position
                    lastCheckpoint = now
                }
            }
    }
    val positionLifecycle = (context as? androidx.lifecycle.LifecycleOwner)?.lifecycle
    DisposableEffect(article.id, scrollState, documentIndex, layoutKey, positionLifecycle) {
        fun savePosition() {
            if (!isInspection && restored && documentIndex != null &&
                scrollState.layoutInfo.totalItemsCount == documentIndex.itemCount) {
                positionStore.saveLazy(article.id, currentPosition(documentIndex))
            }
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) savePosition()
        }
        positionLifecycle?.addObserver(observer)
        onDispose {
            positionLifecycle?.removeObserver(observer)
            savePosition()
        }
    }
    val onControlsVisibilityChange by rememberUpdatedState(onReaderControlsVisibilityChange)
    val onScroll by rememberUpdatedState(onReaderScroll)
    val readerControlsScroll = remember(article.id, scrollState, controlsDirectionThresholdPx) {
        object : NestedScrollConnection {
            private var direction = 0
            private var distance = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || consumed.y == 0f) return Offset.Zero
                onScroll()
                if (!scrollState.canScrollBackward) {
                    onControlsVisibilityChange(true)
                    direction = 0
                    distance = 0f
                    return Offset.Zero
                }

                val nextDirection = consumed.y.compareTo(0f)
                if (nextDirection != direction) {
                    distance = 0f
                    direction = nextDirection
                }
                distance += kotlin.math.abs(consumed.y)
                val towardStart = direction > 0
                val threshold = if (towardStart) controlsDirectionThresholdPx * 2f / 3f else controlsDirectionThresholdPx.toFloat()
                if (distance >= threshold) {
                    onControlsVisibilityChange(towardStart)
                    distance = 0f
                }
                return Offset.Zero
            }
        }
    }
    val publishProgress by rememberUpdatedState(onProgress)
    LaunchedEffect(article.id, documentIndex) {
        snapshotFlow { if (restored && documentIndex != null) readProgress else null }
            .collect { value -> if (value != null) publishProgress(value) }
    }
    LaunchedEffect(article.id, documentIndex) {
        if (isInspection || article.saved == null || contentMarkdown.isBlank() || documentIndex == null) return@LaunchedEffect
        snapshotFlow { restored && scrollState.layoutInfo.totalItemsCount == documentIndex.itemCount && scrollState.canScrollBackward && !scrollState.canScrollForward }.first { it }
        onReadToEnd()
    }

    val savedUrl = article.saved?.url?.takeIf(String::isNotBlank)
    val isLinkArticle = article.saved?.sourceKind == SourceKind.LINK
    val domainHost = remember(savedUrl, isLinkArticle) {
        if (isLinkArticle) {
            savedUrl?.let { runCatching { java.net.URI(it).host?.removePrefix("www.") }.getOrNull() }
                ?.takeIf(String::isNotBlank)
                ?: "Link salvo"
        } else {
            "Nota de texto"
        }
    }
    val authorDisplay = remember(article.saved?.author, article.source, domainHost, isLinkArticle) {
        article.saved?.author?.takeIf(String::isNotBlank)?.let { "Por $it" }
            ?: article.source.takeIf { it.isNotBlank() && it != domainHost && it != "Link salvo" }
            ?: if (isLinkArticle) "Artigo salvo" else "Nota pessoal"
    }

    val readerHeader: @Composable () -> Unit = {
        Column(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Spacer(Modifier.height(64.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = { savedUrl?.let { openExternalUrl(context, it) } },
                    enabled = isLinkArticle && savedUrl != null,
                    shape = RoundedCornerShape(999.dp),
                    color = FolioPalette.OliveSoft,
                    border = BorderStroke(1.dp, FolioPalette.Olive.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = FolioPalette.Olive, modifier = Modifier.size(13.dp))
                        Text(
                            text = domainHost,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = FolioPalette.Olive,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isLinkArticle && savedUrl != null) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Abrir link original", tint = FolioPalette.Olive, modifier = Modifier.size(12.dp))
                        }
                    }
                }
                if (article.saved != null) {
                    Text(
                        text = article.savedDate().format(articleDateFullFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioPalette.Tertiary,
                        maxLines = 1,
                    )
                }
            }

            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = ReaderHeadingFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    lineHeight = 37.sp,
                    letterSpacing = (-0.5).sp,
                ),
                color = FolioPalette.Ink,
                modifier = Modifier.padding(top = 14.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = authorDisplay,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = FolioPalette.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.weight(1f))
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = FolioPalette.Tertiary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${article.minutes} min de leitura",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioPalette.Tertiary,
                    maxLines = 1,
                )
            }

            if (!isInspection && article.saved != null) {
                FolioArticleOfflineStatus(article.saved.id, contentMarkdown)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(36.dp).height(2.dp).background(FolioPalette.Olive))
                HorizontalDivider(Modifier.weight(1f), color = FolioPalette.Border)
            }
        }
    }

    val readerColors = readerColorScheme(readerTheme, MaterialTheme.colorScheme)
    Column(Modifier.fillMaxSize().background(readerColors.background).padding(top = statusBarInset)) {
        ReaderContentTheme(readerTheme) {
            MarkdownArticle(
                markdown = contentMarkdown,
                document = document,
                managedDocument = true,
                lazyListState = scrollState,
                focusItem = focusItem,
                savedHighlightFragments = savedHighlightFragments,
                onQuoteSelected = onQuoteSelected,
                onHighlightSelected = onHighlightSelected,
                onSpeakSelected = onSpeakSelected,
                selectionState = selectionState,
                header = readerHeader,
                articleId = article.saved?.id,
                renderer = MarkdownRenderer.fromStoredValue(selectedMarkdownRenderer),
                modifier = Modifier.fillMaxWidth().weight(1f).nestedScroll(readerControlsScroll),
                useSerif = useSerif,
                fontSizeSp = fontSizeSp,
                lineSpacing = lineSpacing,
            )
        }
    }

    if (showTypographySheet) {
        FolioBottomSheet(onDismiss = { onTypographySheetChange(false) }) {
            ReaderTypographySheetContent(
                useSerif = useSerif,
                fontSizeSp = fontSizeSp,
                lineSpacing = lineSpacing,
                readerTheme = readerTheme,
                onTypographyChange = onTypographyChange,
                onReaderThemeChange = onReaderThemeChange,
            )
        }
    }
}

@Composable
internal fun ReaderTopActions(
    onBack: () -> Unit,
    showTypographySheet: Boolean,
    isRead: Boolean,
    onTypography: () -> Unit,
    onToggleRead: () -> Unit,
    showArticleMenu: Boolean,
    onMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    article: Article,
    articleDetails: ArticleDetails?,
    selectedProcessorId: String,
    selectedMarkdownRenderer: String,
    processingProcessor: String?,
    processingError: String?,
    favorite: Boolean,
    isLinkArticle: Boolean,
    savedUrl: String?,
    onFavorite: () -> Unit,
    onArchiveToggle: () -> Unit,
    onSelectProcessor: (String) -> Unit,
    onSelectMarkdownRenderer: (MarkdownRenderer) -> Unit,
    onReprocess: () -> Unit,
    onUseAsPrimary: () -> Unit,
    useRealGlass: Boolean = true,
    refractionPercent: Int = 25,
    readabilityPercent: Int = 80,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReaderMaterialAction(label = "Voltar", useRealGlass = useRealGlass, refractionPercent = refractionPercent, readabilityPercent = readabilityPercent, onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = FolioPalette.Ink)
        }
        Spacer(Modifier.weight(1f))
        ReaderMaterialAction("Tipografia da leitura", showTypographySheet, useRealGlass, refractionPercent, readabilityPercent, onTypography) {
            Text("Aa", color = FolioPalette.Ink)
        }
        ReaderMaterialAction(if (isRead) "Marcar como n\u00e3o lido" else "Marcar como lido", isRead, useRealGlass, refractionPercent, readabilityPercent, onToggleRead) {
            Icon(Icons.Outlined.CheckCircle, null, tint = FolioPalette.Ink)
        }
        var articleMenuAnchor by remember { mutableStateOf(Rect.Zero) }
        Box(Modifier.onGloballyPositioned { articleMenuAnchor = it.boundsInWindow() }) {
            ReaderMaterialAction("Mais op\u00e7\u00f5es", showArticleMenu, useRealGlass, refractionPercent, readabilityPercent, onMenu) {
                Icon(Icons.Outlined.MoreHoriz, null, tint = FolioPalette.Ink)
            }
            if (showArticleMenu && articleMenuAnchor != Rect.Zero) {
                val menuItems = buildList<FolioMenuItem> {
                    if (isLinkArticle && savedUrl != null) {
                        add(FolioMenuItem("Abrir no navegador", Icons.AutoMirrored.Outlined.OpenInNew) { onDismissMenu(); openExternalUrl(context, savedUrl) })
                        add(FolioMenuItem("Compartilhar link", Icons.Outlined.Share) { onDismissMenu(); shareArticleLink(context, article.title, savedUrl) })
                    }
                    if (article.saved != null) add(FolioMenuItem(if (article.archivedAt != null) "Restaurar artigo" else "Arquivar artigo",
                        if (article.archivedAt != null) Icons.Outlined.Restore else Icons.Outlined.Archive) { onDismissMenu(); onArchiveToggle() })
                    if (isLinkArticle) {
                        val selectedResult = articleDetails?.results?.firstOrNull { it.processorId == ProcessorId.KLEAD.storedValue }
                        if (processingProcessor == null) {
                            add(FolioMenuItem("Reprocessar com Klead", Icons.Outlined.Refresh, section = "EXTRAÇÃO") { onReprocess(); onDismissMenu() })
                        }
                        (processingError ?: selectedResult?.lastError)?.let { message ->
                            add(FolioMenuItem(message, section = "ERRO") { onDismissMenu() })
                        }
                    }
                    add(FolioMenuItem(if (favorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder) { onFavorite(); onDismissMenu() })
                }
                FolioDropdownMenu(articleMenuAnchor, onDismissMenu, menuItems)
            }

        }
    }
}

@Composable
internal fun ReaderTypographySheetContent(
    useSerif: Boolean,
    fontSizeSp: Int,
    lineSpacing: ReaderLineSpacing,
    readerTheme: ReaderThemeChoice = ReaderThemeChoice.System,
    onTypographyChange: (Boolean, Int, ReaderLineSpacing) -> Unit,
    onReaderThemeChange: (ReaderThemeChoice) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 8.dp, bottom = 28.dp)
            .testTag("reader-typography-sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tipografia da leitura",
                style = MaterialTheme.typography.titleLarge,
                color = FolioPalette.Ink,
            )
            FolioTextButton("Redefinir", {
                onTypographyChange(true, 17, ReaderLineSpacing.Comfortable)
                onReaderThemeChange(ReaderThemeChoice.System)
            }, accent = FolioPalette.Olive)
        }

        Text("Predefinições", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderTypographyPreset.entries.forEach { preset ->
                val selected = useSerif == preset.useSerif &&
                    fontSizeSp == preset.fontSizeSp && lineSpacing == preset.lineSpacing
                FolioChoice(
                    selected = selected,
                    onClick = { onTypographyChange(preset.useSerif, preset.fontSizeSp, preset.lineSpacing) },
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                        .semantics { this.selected = selected }
                        .testTag("reader-preset-" + preset.storedValue),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            preset.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) FolioPalette.Ink else FolioPalette.Secondary,
                            maxLines = 1,
                        )
                        Text(
                            preset.fontSizeSp.toString() + " sp · " + preset.lineSpacing.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioPalette.Tertiary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Text("Tema de leitura", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderThemeChoice.entries.forEach { option ->
                val selected = readerTheme == option
                FolioChoice(
                    selected = selected,
                    onClick = { onReaderThemeChange(option) },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                        .semantics { this.selected = selected }
                        .testTag("reader-theme-" + option.storedValue),
                ) {
                    Text(
                        option.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (selected) FolioPalette.Ink else FolioPalette.Secondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple("Editorial (Fraunces)", true, ReaderSerifFont),
                Triple("Moderna (ReaderSansFont)", false, ReaderSansFont),
            ).forEach { (label, serifOption, family) ->
                val selected = useSerif == serifOption
                FolioChoice(
                    selected = selected,
                    onClick = { onTypographyChange(serifOption, fontSizeSp, lineSpacing) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label,
                            fontFamily = family,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) FolioPalette.Ink else FolioPalette.Secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Tamanho do texto", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
            Text("$fontSizeSp sp", style = MaterialTheme.typography.labelLarge, color = FolioPalette.Olive)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FolioToolbarIconButton(
                onClick = { onTypographyChange(useSerif, (fontSizeSp - 1).coerceAtLeast(14), lineSpacing) },
                enabled = fontSizeSp > 14, label = "Diminuir tamanho do texto", size = 48.dp,
            ) { Text("A-", style = MaterialTheme.typography.labelLarge, color = FolioPalette.Ink) }
            FolioSlider(value = fontSizeSp.toFloat(),
                onChange = { onTypographyChange(useSerif, it.roundToInt().coerceIn(14, 22), lineSpacing) },
                range = 14f..22f, modifier = Modifier.weight(1f), accent = FolioPalette.Olive)
            FolioToolbarIconButton(
                onClick = { onTypographyChange(useSerif, (fontSizeSp + 1).coerceAtMost(22), lineSpacing) },
                enabled = fontSizeSp < 22, label = "Aumentar tamanho do texto", size = 48.dp,
            ) { Text("A+", style = MaterialTheme.typography.labelLarge, color = FolioPalette.Ink) }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderLineSpacing.entries.forEach { option ->
                val selected = lineSpacing == option
                FolioChoice(
                    selected = selected,
                    onClick = { onTypographyChange(useSerif, fontSizeSp, option) },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),

                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) FolioPalette.Ink else FolioPalette.Secondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(context: android.content.Context, rawUrl: String) {
    val uri = Uri.parse(rawUrl)
    if ((uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) && !uri.host.isNullOrBlank()) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            // Unavailable URL handler should not interrupt reading.
        }
    }
}

private fun shareArticleLink(context: android.content.Context, title: String, rawUrl: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$rawUrl")
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar link"))
    } catch (_: ActivityNotFoundException) {
        // Ignore if no share target exists.
    }
}

@Composable
private fun MenuSectionLabel(label: String) {
    Text(
        text = label,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
        color = FolioPalette.Tertiary,
    )
}

@Composable
private fun BrandHeader(modifier: Modifier = Modifier, onSearch: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Folio", fontFamily = ReaderHeadingFont, fontWeight = FontWeight.Medium, fontSize = 23.sp, lineHeight = 30.sp, color = FolioPalette.Ink, letterSpacing = (-0.5).sp)
        Spacer(Modifier.weight(1f))
        if (onSearch != null) IconAction("Buscar artigos", ReaderIcon.Search, onSearch)
    }
}

@Composable
private fun CompactGlassHeader(
    compact: Boolean,
    activeUnread: Int,
    syncing: Boolean = false,
    onSettings: () -> Unit,
    onAddLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (compact) 1f else 0f,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
        else spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "brand-header-morph",
    )
    val wordmarkAlpha = (1f - progress * 1.35f).coerceIn(0f, 1f)
    val showSyncAccent = syncing && wordmarkAlpha > 0f
    val syncPhase = if (showSyncAccent && !reduceMotion) {
        rememberInfiniteTransition(label = "drive-sync-wordmark").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
            label = "drive-sync-orbit",
        )
    } else null
    val syncColor = FolioPalette.Olive
    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.TopStart) {
        val compactWidth = (maxWidth - 40.dp).coerceAtLeast(0.dp)
        val pillWidth = 166.dp + (compactWidth - 166.dp) * progress
        val wordmarkSize = 27f + (20f - 27f) * progress
        val xOffset = 24.dp + (20.dp - 24.dp) * progress
        val contentInset = 10.dp * (1f - progress)
        val actionGroupWidth = 112.dp
        val actionGroupInset = (actionGroupWidth + 8.dp) * progress
        Box(Modifier.offset(x = xOffset, y = (-4f * progress).dp).width(pillWidth).height(48.dp)) {
            Row(Modifier.fillMaxSize().padding(start = contentInset, end = actionGroupInset), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    if (showSyncAccent) Canvas(Modifier.matchParentSize()) {
                        val horizontal = 6.dp.toPx()
                        val vertical = 2.dp.toPx()
                        val outlineSize = Size(size.width + horizontal * 2, size.height + vertical * 2)
                        val corner = 10.dp.toPx().coerceAtMost(outlineSize.height / 2)
                        val radius = CornerRadius(corner)
                        val outlineStart = Offset(-horizontal, -vertical)
                        drawRoundRect(
                            syncColor.copy(alpha = wordmarkAlpha * if (reduceMotion) .50f else .22f),
                            outlineStart, outlineSize, radius, style = Stroke(1.dp.toPx()),
                        )
                        if (syncPhase != null) {
                            val perimeter = 2 * (outlineSize.width + outlineSize.height) - (8f - 2f * Math.PI.toFloat()) * corner
                            val highlight = 18.dp.toPx().coerceAtMost(perimeter / 2)
                            drawRoundRect(
                                syncColor.copy(alpha = wordmarkAlpha), outlineStart, outlineSize, radius,
                                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(highlight, perimeter - highlight), -syncPhase.value * perimeter,
                                )),
                            )
                        }
                    }
                    Text(
                        "Folio",
                        modifier = if (showSyncAccent) Modifier.semantics { stateDescription = "Sincronizando com o Google Drive" } else Modifier,
                        fontFamily = ReaderHeadingFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = wordmarkSize.sp,
                        color = FolioPalette.Ink.copy(alpha = wordmarkAlpha),
                    )
                }
                Surface(modifier = Modifier.graphicsLayer { alpha = (1f - progress * 1.35f).coerceIn(0f, 1f) }, shape = RoundedCornerShape(999.dp), color = FolioPalette.OliveSoft, border = BorderStroke(1.dp, FolioPalette.Olive.copy(alpha = 0.25f))) {
                    Text(if (activeUnread > 0) "$activeUnread para ler" else "Em dia", style = MaterialTheme.typography.labelSmall, color = FolioPalette.Olive, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }
        ReaderToolbarActionGroup(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 20.dp)
                .size(width = actionGroupWidth, height = 48.dp)
                .offset(y = (-4f * progress).dp),
            actions = listOf(
                ReaderToolbarAction(
                    onClick = onAddLink,
                    contentDescription = "Adicionar artigo",
                    content = { modifier, _ ->
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            tint = FolioPalette.Olive,
                            modifier = modifier.size(24.dp),
                        )
                    },
                ),
                ReaderToolbarAction(
                    onClick = onSettings,
                    contentDescription = "Ajustes",
                    content = { modifier, _ ->
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = FolioPalette.Ink,
                            modifier = modifier.size(24.dp),
                        )
                    },
                ),
            ),
        )
    }
}

@Composable
private fun OfflineStatus(label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.clip(RoundedCornerShape(999.dp)).background(FolioPalette.OfflineSoft).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(FolioPalette.Offline))
        Text(label, style = MaterialTheme.typography.labelSmall, color = FolioPalette.Offline, letterSpacing = 0.25.sp, maxLines = 1)
    }
}

@Composable
private fun ReaderSearchField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    useHaze: Boolean = false,
    refractionPercent: Int = 25,
    readabilityPercent: Int = 80,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    if (onClick != null) {
        FolioFilledButton(onClick, modifier.fillMaxWidth(), height = 56.dp, surface = MaterialTheme.colorScheme.surfaceContainerHigh) {
            SearchGlyph(Modifier.size(20.dp), FolioPalette.Secondary)
            Text(placeholder, color = FolioPalette.Secondary)
        }
    } else {
        Row(modifier.fillMaxWidth().heightIn(min = 56.dp).materialBar(surface = MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            FolioTextField(value, onValueChange, placeholder, modifier = Modifier.weight(1f),
                focus = focusRequester, accent = FolioPalette.Olive, errorColor = FolioPalette.Clay,
                containerColor = Color.Transparent,
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(); keyboard?.hide(); focusManager.clearFocus() }))
            if (value.isNotEmpty()) FolioToolbarIconButton({ onValueChange("") }, "Limpar busca", size = 48.dp) {
                Icon(Icons.Outlined.Close, null, tint = FolioPalette.Ink)
            }
        }
    }
}

@Composable
private fun SearchFieldOverlay(bounds: Rect, query: String, onQueryChange: (String) -> Unit, useHaze: Boolean, refractionPercent: Int, readabilityPercent: Int, modifier: Modifier = Modifier) {
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { requester.requestFocus(); keyboard?.show() }
    val density = LocalDensity.current
    Box(modifier.fillMaxSize().clipToBounds()) {
        ReaderSearchField(
            value = query,
            placeholder = "Buscar artigos",
            onValueChange = onQueryChange,
            focusRequester = requester,
            useHaze = useHaze,
            refractionPercent = refractionPercent,
            readabilityPercent = readabilityPercent,
            modifier = Modifier.offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                .width(with(density) { bounds.width.toDp() }).height(with(density) { bounds.height.toDp() }),
        )
    }
}

@Composable
private fun FilterRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { index, label ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun ArticleRow(
    article: Article,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    repository: ArticleRepository? = null,
    onPreviewReady: () -> Unit = {},
    onArchive: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onManageLabels: (() -> Unit)? = null,
) {
    LaunchedEffect(article.id, article.thumbnailFile) {
        if (article.thumbnailFile == null && article.saved?.sourceKind == SourceKind.LINK) {
            repository?.ensurePreview(article.id)
            if (repository?.previewFile(article.id) != null) onPreviewReady()
        }
    }
    val activeStartAction = onArchive ?: onRestore
    val canSwipe = article.saved != null && (activeStartAction != null || onDelete != null)
    val accessibilityActions = buildList {
        onArchive?.let { action -> add(CustomAccessibilityAction("Arquivar artigo") { action(); true }) }
        onRestore?.let { action -> add(CustomAccessibilityAction("Restaurar artigo") { action(); true }) }
        onDelete?.let { action -> add(CustomAccessibilityAction("Excluir artigo") { action(); true }) }
        onManageLabels?.let { action ->
            add(CustomAccessibilityAction("Organizar coleções e tags") { action(); true })
        }
    }
    if (canSwipe) {
        val dismissState = rememberSwipeToDismissBoxState()
        val swipeScope = rememberCoroutineScope()
        SwipeToDismissBox(
            state = dismissState,
            modifier = modifier.semantics { customActions = accessibilityActions },
            enableDismissFromStartToEnd = activeStartAction != null,
            enableDismissFromEndToStart = onDelete != null,
            onDismiss = { value ->
                when (value) {
                    SwipeToDismissBoxValue.StartToEnd -> swipeScope.launch {
                        dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                        activeStartAction?.invoke()
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        onDelete?.invoke()
                        swipeScope.launch { dismissState.reset() }
                    }
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            },
            backgroundContent = {
                val direction = dismissState.dismissDirection
                val isDelete = direction == SwipeToDismissBoxValue.EndToStart
                val label = if (isDelete) "Excluir" else if (onRestore != null) "Restaurar" else "Arquivar"
                val icon = if (isDelete) Icons.Outlined.DeleteOutline else if (onRestore != null) Icons.Outlined.Restore else Icons.Outlined.Archive
                val contentColor = if (isDelete) FolioPalette.Clay else FolioPalette.Olive
                val revealAction = direction != SwipeToDismissBoxValue.Settled && dismissState.progress > .01f
                Box(
                    Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    if (revealAction) {
                        Surface(
                            modifier = Modifier.widthIn(min = 82.dp).height(72.dp),
                            color = if (isDelete) FolioPalette.Clay.copy(alpha = .16f) else FolioPalette.OliveSoft,
                            contentColor = contentColor,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, contentColor.copy(alpha = .24f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor, maxLines = 1)
                            }
                        }
                    }
                }
            },
            content = {
                ArticleRowContent(
                    article, onClick, Modifier.fillMaxWidth(),
                    onLongClick = onManageLabels, onManageLabels = onManageLabels,
                )
            },
        )
    } else {
        ArticleRowContent(
            article, onClick, modifier,
            onLongClick = onManageLabels, onManageLabels = onManageLabels,
        )
    }
}

@Composable
private fun ArticleRowContent(
    article: Article,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onManageLabels: (() -> Unit)? = null,
) {
    FolioCard(
        modifier = modifier.fillMaxWidth().padding(bottom = 12.dp)
            .semantics { contentDescription = "Abrir artigo ${article.title}" }
            .folioClick(onClick = onClick, onLongClick = onLongClick),
        shape = MaterialTheme.shapes.large,
        wash = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ReaderHeadingFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp,
                            lineHeight = 25.sp,
                        ),
                        color = FolioPalette.Ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = listOf(article.source, article.detail).filter(String::isNotBlank).distinct().joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioPalette.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (article.thumbnailFile != null) {
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(FolioPalette.Muted),
                    ) {
                        AsyncImage(
                            model = article.thumbnailFile,
                            contentDescription = "Imagem de ${article.title}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            if (article.saved != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (article.complete) {
                        Row(
                            modifier = Modifier.semantics { contentDescription = "Artigo lido" },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = FolioPalette.Olive,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Concluído",
                                style = MaterialTheme.typography.labelSmall,
                                color = FolioPalette.Secondary,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.semantics { contentDescription = "Artigo não lido" },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(FolioPalette.Olive),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Não lido",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = FolioPalette.Ink,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = FolioPalette.Tertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${article.minutes} min · ${article.savedDate().format(articleDayFormatter)}",
                        modifier = Modifier.padding(start = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioPalette.Tertiary,
                        maxLines = 1,
                    )
                    if (onManageLabels != null) {
                        IconButton(onClick = onManageLabels, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.MoreHoriz,
                                contentDescription = "Organizar coleções e tags",
                                tint = FolioPalette.Secondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun FloatingMaterialContainer(
    useHaze: Boolean,
    darkTheme: Boolean,
    refractionPercent: Int,
    readabilityPercent: Int,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    border: BorderStroke? = null,
    shadowElevation: Dp = 6.dp,
    veilAlphaOverride: Float? = null,
    denseTint: Boolean = false,
    frostOverride: Dp? = null,
    level: SurfaceLevel = SurfaceLevel.Real,
    content: @Composable () -> Unit,
) {
    FolioMaterialSurface(
        modifier = modifier,
        shape = shape as? RoundedCornerShape ?: RoundedCornerShape(50),
    ) {
        Box(Modifier.fillMaxSize().clip(shape).then(border?.let { Modifier.border(it, shape) } ?: Modifier),
            propagateMinConstraints = true) { content() }
    }
}

@Composable
internal fun ReadingProgressIndicator(
    progress: Float,
    articleMinutes: Int,
    bottomInset: Dp,
    useHaze: Boolean = true,
    darkTheme: Boolean = false,
    refractionPercent: Int = 35,
    readabilityPercent: Int = 72,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    onToggleExpanded: () -> Unit = {},
    speechPlaying: Boolean = false,
    onSpeech: () -> Unit = {},
    onPanel: (ReaderActionPanel) -> Unit = {},
    selectionActions: List<FolioMenuAction> = emptyList(),
    embedded: Boolean = false,
    collapsedHeight: Dp = 48.dp,
    contentAlpha: Float = 1f,
) {
    val animatedProgress = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 100f),
        animationSpec = if (LocalReduceMotion.current) androidx.compose.animation.core.snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "reading-progress",
    )
    Box(
        modifier = if (embedded) modifier else modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .padding(bottom = maxOf(bottomInset, 12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val contextual = selectionActions.isNotEmpty()
        val revealed = expanded || contextual
        val reveal by animateFloatAsState(if (revealed) 1f else 0f,
            if (LocalReduceMotion.current) androidx.compose.animation.core.snap() else if (revealed) androidx.compose.animation.core.spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy) else androidx.compose.animation.core.tween(180),
            label = "reader-actions-expand")

        FolioCard(
            modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp),
            shape = RoundedCornerShape((collapsedHeight.value / 2f - 4f * reveal.coerceIn(0f, 1f)).dp),
            wash = MaterialTheme.colorScheme.surfaceContainerHigh,
            solidSurface = FolioPalette.Surface,
        ) {
            val reduceSelectionMotion = LocalReduceMotion.current
            AnimatedContent(
                targetState = contextual,
                modifier = Modifier.graphicsLayer { alpha = contentAlpha },
                transitionSpec = {
                    if (reduceSelectionMotion) (EnterTransition.None togetherWith ExitTransition.None) using null
                    else fadeIn(androidx.compose.animation.core.tween(160)) togetherWith fadeOut(androidx.compose.animation.core.tween(160))
                },
                contentAlignment = Alignment.BottomCenter,
                label = "reader-selection-morph",
            ) { selecting ->
                if (selecting) {
                    // Retain the exiting state's measured content while fading out.
                    var lastActions by remember { mutableStateOf(selectionActions) }
                    androidx.compose.runtime.SideEffect {
                        if (selectionActions.isNotEmpty()) lastActions = selectionActions
                    }
                    FolioSelectionDockContent(selectionActions.ifEmpty { lastActions }, enabled = contextual)
                } else {
                    Column {
                        Row(Modifier.fillMaxWidth().height(collapsedHeight).folioClick(onToggleExpanded, role = androidx.compose.ui.semantics.Role.Button, enabled = !contextual)
                            .semantics { stateDescription = if (expanded) "Ações expandidas" else "Ações recolhidas"; contentDescription = "Ações de leitura" }
                            .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            ReaderProgressLabel(animatedProgress)
                            ProgressBar({ animatedProgress.value / 100f }, Modifier.weight(1f).padding(horizontal = 12.dp))
                            ReaderRemainingLabel(animatedProgress, articleMinutes)
                            Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.padding(start = 4.dp).size(18.dp).graphicsLayer { rotationZ = 180f * (1f - reveal.coerceIn(0f, 1f)) }, tint = FolioPalette.Olive)
                        }
                        AnimatedVisibility(visible = expanded,
                            enter = if (LocalReduceMotion.current) EnterTransition.None else expandVertically(expandFrom = Alignment.Top, animationSpec = androidx.compose.animation.core.spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy)) + fadeIn(androidx.compose.animation.core.tween(160)),
                            exit = if (LocalReduceMotion.current) ExitTransition.None else shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = androidx.compose.animation.core.tween(180)) + fadeOut(androidx.compose.animation.core.tween(160))) {
                            Column(Modifier.padding(horizontal = 8.dp).padding(bottom = 8.dp)) {
                                HorizontalDivider(color = FolioPalette.Border)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    ReaderQuickAction("Ouvir", Icons.Outlined.Headphones, onSpeech, Modifier.weight(1f))
                                    ReaderQuickAction("Índice", Icons.Outlined.FormatListBulleted, { onPanel(ReaderActionPanel.Index) }, Modifier.weight(1f))
                                    ReaderQuickAction("Notas", Icons.Outlined.EditNote, { onPanel(ReaderActionPanel.Notes) }, Modifier.weight(1f))
                                    ReaderQuickAction("Buscar", Icons.Outlined.Search, { onPanel(ReaderActionPanel.Search) }, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderQuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.heightIn(min = 56.dp).folioClick(onClick, role = androidx.compose.ui.semantics.Role.Button).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = FolioPalette.Ink, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = FolioPalette.Ink, maxLines = 1)
    }
}

@Composable
private fun ReaderProgressLabel(progress: androidx.compose.runtime.State<Float>) {
    val percent by remember(progress) { derivedStateOf { progress.value.roundToInt() } }
    Text("$percent% lido", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = FolioPalette.Ink, maxLines = 1)
}

@Composable
private fun ReaderRemainingLabel(progress: androidx.compose.runtime.State<Float>, articleMinutes: Int) {
    val label by remember(progress, articleMinutes) { derivedStateOf {
        val remaining = (articleMinutes * (100f - progress.value) / 100f).roundToInt().coerceAtLeast(0)
        when {
            progress.value >= 99.5f -> "Concluído"
            remaining == 0 -> "Menos de 1 min"
            else -> "$remaining min restantes"
        }
    } }
    Text(label, style = MaterialTheme.typography.labelSmall, color = FolioPalette.Secondary, maxLines = 1)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressBar(progress: () -> Float, modifier: Modifier = Modifier, trackColor: Color = FolioPalette.Border) {
    androidx.compose.material3.LinearWavyProgressIndicator(progress = { progress().coerceIn(0f, 1f) },
        modifier = modifier, color = MaterialTheme.colorScheme.primary, trackColor = trackColor)
}

internal val readerNavigationItems = listOf(
    ReaderNavigationItem(ReaderScreen.Library.name, "Biblioteca", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
    ReaderNavigationItem(ReaderScreen.Notes.name, "Notas", Icons.Outlined.EditNote, Icons.Outlined.EditNote),
    ReaderNavigationItem(ReaderScreen.Archive.name, "Arquivo", Icons.Outlined.Archive, Icons.Filled.Archive),
)

@Composable
internal fun ReaderFloatingToolbar(
    selected: ReaderScreen,
    bottomInset: Dp,
    onSelect: (ReaderScreen) -> Unit,
    compact: Boolean = false,
    query: String = "",
    searchExpanded: Boolean = false,
    onQueryChange: (String) -> Unit = {},
    onSearchOpen: () -> Unit = {},
    onSearchClose: () -> Unit = {},
    onSearchCollapseToTabs: () -> Unit = {},
    modifier: Modifier = Modifier,
    readerMode: Boolean = false,
    readingContent: (@Composable (Modifier, Dp, Float) -> Unit)? = null,
) {
    ReaderFloatingNavigationBar(
        items = readerNavigationItems,
        selectedId = when (selected) {
            ReaderScreen.Library, ReaderScreen.Notes, ReaderScreen.Archive -> selected.name
            else -> null
        },
        compact = compact,
        query = query,
        searchExpanded = searchExpanded,
        searchLabels = ReaderNavigationSearchLabels(
            search = "Buscar artigos",
            placeholder = "Título, autor ou site",
            close = "Fechar busca",
            clear = "Limpar busca",
            backToTabs = "Voltar para abas",
        ),
        onSelect = { onSelect(ReaderScreen.valueOf(it)) },
        onQueryChange = onQueryChange,
        onSearchOpen = onSearchOpen,
        onSearchClose = onSearchClose,
        onSearchCollapseToTabs = onSearchCollapseToTabs,
        bottomInset = bottomInset,
        modifier = modifier,
        readerMode = readerMode,
        readingContent = readingContent,
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 860, name = "Material Expressive — Biblioteca")
@Composable
private fun MainActivityPreview() {
    FolioTheme(darkTheme = true, dynamicColor = false, reduceMotion = true) {
        val sampleDate = java.time.LocalDate.of(2026, 12, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val novemberDate = java.time.LocalDate.of(2026, 11, 28).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val sampleArticles = listOf(
            Article(
                id = "preview-auto",
                title = "Retrospectiva do Spotify ganha cards físicos colecionáveis",
                source = "tecmundo.com.br",
                detail = "Bruno Andrade",
                minutes = 4,
                saved = SavedArticle(
                    "preview-auto", "https://tecmundo.com.br/a", "Retrospectiva do Spotify ganha cards físicos colecionáveis",
                    "Bruno Andrade", null, SourceKind.LINK, null, "", null, sampleDate, null,
                ),
                savedAt = sampleDate,
            ),
            Article(
                id = "preview-read",
                title = "Neuralink and the Brain's Magical Future",
                source = "waitbutwhy.com",
                detail = "Tim Urban",
                minutes = 189,
                complete = true,
                saved = SavedArticle(
                    "preview-read", "https://waitbutwhy.com/a", "Neuralink and the Brain's Magical Future",
                    "Tim Urban", null, SourceKind.LINK, null, "", null, novemberDate, null, isRead = true,
                ),
                savedAt = novemberDate,
            ),
        )
        Scaffold(
            topBar = {
                CompactGlassHeader(compact = false, activeUnread = sampleArticles.count { !it.complete }, onSettings = {}, onAddLink = {})
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                LibraryScreen(
                    listState = rememberLazyListState(),
                    articles = sampleArticles,
                    repository = null,
                    statusBarInset = 0.dp,
                    onPreviewReady = {},
                    query = "",
                    onQueryChange = {},
                    filter = ReadingFilter.All,
                    onFilterChange = {},
                    sort = ArticleSort.Newest,
                    onSort = {},
                    onOpenFilters = {},
                    onManageLabels = {},
                    onOpenArticle = {},
                    onArchiveArticle = {},
                    onDeleteArticle = {},
                )
                ReaderFloatingToolbar(ReaderScreen.Library, 0.dp, onSelect = {}, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 160, name = "Material Expressive — Navegação")
@Composable
private fun CompactNavigationPreview() {
    FolioTheme(darkTheme = true, dynamicColor = false, reduceMotion = true) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            ReaderFloatingToolbar(
                selected = ReaderScreen.Library,
                bottomInset = 0.dp,
                onSelect = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820, name = "Material Expressive — Busca")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SplitDockSearchExpandedPreview() {
    FolioTheme(darkTheme = false, dynamicColor = false, reduceMotion = true) {
        val state = rememberSearchBarState(initialValue = SearchBarValue.Expanded)
        val field = rememberTextFieldState(initialText = "arquitetura")
        ExpandedFullScreenSearchBar(
            state = state,
            inputField = {
                SearchBarDefaults.InputField(
                    textFieldState = field,
                    searchBarState = state,
                    onSearch = {},
                    placeholder = { Text("Título, autor ou site") },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
                    },
                )
            },
            content = {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilterRow(
                        labels = listOf("Tudo", "Títulos", "Sites"),
                        selectedIndex = 0,
                        onSelect = {},
                    )
                    Text("3 resultados", style = MaterialTheme.typography.titleSmall)
                }
            },
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820, name = "Leitura editorial (Escuro)")
@Composable
private fun ArticleReaderEditorialPreview() {
    val sampleDate = java.time.LocalDate.of(2026, 12, 2).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val rawMarkdown = """
        # Retrospectiva do Spotify ganha cards físicos colecionáveis

        Spotify Wrapped 2026 também estreia ferramenta que encontra ouvintes com gostos musicais semelhantes.

        Por [Bruno Andrade](https://tecnoblog.net)

        02/12/2026 às 10:00

        • Atualizado às 10:53

        A edição deste ano amplia a experiência para além das telas: assinantes recebem baralhos com seus cinco artistas mais ouvidos e podem comparar compatibilidade musical em tempo real.

        > Os cards físicos trazem códigos exclusivos para desbloquear listas colaborativas.
    """.trimIndent()
    val sample = Article(
        id = "preview-reader",
        title = "Retrospectiva do Spotify ganha cards físicos colecionáveis",
        source = "tecnoblog.net · Bruno Andrade",
        detail = "",
        minutes = 4,
        saved = SavedArticle(
            id = "preview-reader",
            url = "https://tecnoblog.net/retrospectiva-spotify",
            title = "Retrospectiva do Spotify ganha cards físicos colecionáveis",
            author = "Bruno Andrade",
            excerpt = null,
            sourceKind = SourceKind.LINK,
            snapshotFile = null,
            primaryMarkdown = rawMarkdown,
            primaryProcessor = ProcessorId.KLEAD.storedValue,
            createdAt = sampleDate,
            error = null,
        ),
        savedAt = sampleDate,
    )
    FolioTheme(darkTheme = true) {
        Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) {
            ArticleScreen(
                article = sample,
                articleDetails = null,
                statusBarInset = 12.dp,
                selectedProcessorId = ProcessorId.KLEAD.storedValue,
                selectedMarkdownRenderer = MarkdownRenderer.MATERIAL.storedValue,
                showArticleMenu = false,
                processingProcessor = null,
                processingError = null,
                favorite = false,
                isRead = false,
                progress = 24f,
                useSerif = true,
                fontSizeSp = 17,
                lineSpacing = ReaderLineSpacing.Comfortable,
                onTypographyChange = { _, _, _ -> },
                onBack = {},
                onFavorite = {},
                onToggleRead = {},
                onArchiveToggle = {},
                onMenu = {},
                onDismissMenu = {},
                onProgress = {},
                onReadToEnd = {},
                onSelectProcessor = {},
                onSelectMarkdownRenderer = {},
                onReprocess = {},
                onUseAsPrimary = {},
            )
            ReadingProgressIndicator(
                progress = 24f,
                articleMinutes = 4,
                bottomInset = 0.dp,
                useHaze = false,
                darkTheme = true,
                refractionPercent = 35,
                readabilityPercent = 72,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820, name = "Leitura editorial (Claro)")
@Composable
private fun ArticleReaderLightPreview() {
    val sampleDate = java.time.LocalDate.of(2026, 12, 2).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val rawMarkdown = """
        # Retrospectiva do Spotify ganha cards físicos colecionáveis

        Spotify Wrapped 2026 também estreia ferramenta que encontra ouvintes com gostos musicais semelhantes.

        Por Bruno Andrade

        A edição deste ano amplia a experiência para além das telas: assinantes recebem baralhos com seus cinco artistas mais ouvidos.
    """.trimIndent()
    val sample = Article(
        id = "preview-reader-light",
        title = "Retrospectiva do Spotify ganha cards físicos colecionáveis",
        source = "tecnoblog.net · Bruno Andrade",
        detail = "",
        minutes = 4,
        complete = true,
        saved = SavedArticle(
            id = "preview-reader-light",
            url = "https://tecnoblog.net/retrospectiva-spotify",
            title = "Retrospectiva do Spotify ganha cards físicos colecionáveis",
            author = "Bruno Andrade",
            excerpt = null,
            sourceKind = SourceKind.LINK,
            snapshotFile = null,
            primaryMarkdown = rawMarkdown,
            primaryProcessor = ProcessorId.KLEAD.storedValue,
            createdAt = sampleDate,
            error = null,
            isRead = true,
        ),
        savedAt = sampleDate,
    )
    FolioTheme(darkTheme = false) {
        Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) {
            ArticleScreen(
                article = sample,
                articleDetails = null,
                statusBarInset = 12.dp,
                selectedProcessorId = ProcessorId.KLEAD.storedValue,
                selectedMarkdownRenderer = MarkdownRenderer.MATERIAL.storedValue,
                showArticleMenu = false,
                processingProcessor = null,
                processingError = null,
                favorite = true,
                isRead = true,
                progress = 100f,
                useSerif = true,
                fontSizeSp = 17,
                lineSpacing = ReaderLineSpacing.Comfortable,
                onTypographyChange = { _, _, _ -> },
                onBack = {},
                onFavorite = {},
                onToggleRead = {},
                onArchiveToggle = {},
                onMenu = {},
                onDismissMenu = {},
                onProgress = {},
                onReadToEnd = {},
                onSelectProcessor = {},
                onSelectMarkdownRenderer = {},
                onReprocess = {},
                onUseAsPrimary = {},
            )
            ReadingProgressIndicator(
                progress = 100f,
                articleMinutes = 4,
                bottomInset = 0.dp,
                useHaze = false,
                darkTheme = false,
                refractionPercent = 35,
                readabilityPercent = 72,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Card de artigo editorial")
@Composable
private fun ArticleCardLayoutPreview() {
    val savedAt = Instant.parse("2026-12-01T12:00:00Z").toEpochMilli()
    FolioTheme(darkTheme = true) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(FolioPalette.Canvas)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            ArticleRowContent(
                article = Article(
                    id = "preview-card",
                    title = "Um título de artigo que ocupa duas linhas sem desaparecer",
                    source = "example.com · Autoria de exemplo",
                    detail = "",
                    minutes = 8,
                    saved = SavedArticle(
                        id = "preview-card",
                        url = "https://example.com/article",
                        title = "Um título de artigo que ocupa duas linhas sem desaparecer",
                        author = "Autoria de exemplo",
                        excerpt = null,
                        sourceKind = SourceKind.LINK,
                        snapshotFile = null,
                        primaryMarkdown = "Conteúdo de exemplo",
                        primaryProcessor = null,
                        createdAt = savedAt,
                        error = null,
                    ),
                    savedAt = savedAt,
                ),
                onClick = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Opções de tipografia do leitor")
@Composable
private fun ReaderTypographyOptionsPreview() {
    FolioTheme(darkTheme = false) {
        Surface(color = FolioPalette.Surface) {
            ReaderTypographySheetContent(
                useSerif = true,
                fontSizeSp = 17,
                lineSpacing = ReaderLineSpacing.Comfortable,
                onTypographyChange = { _, _, _ -> },
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Ajustes de aparência")
@Composable
private fun SettingsAppearancePreview() {
    FolioTheme(darkTheme = true) {
        SettingsScreen(
            themeChoice = AppThemeChoice.System,
            darkTheme = true,
            onThemeChoice = {},
            reduceTransparency = false,
            onReduceTransparencyChange = {},
            statusBarInset = 12.dp,
        )
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Ajustes - reduzir transparência (Claro)")
@Composable
private fun SettingsReduceTransparencyLightPreview() {
    FolioTheme(darkTheme = false) {
        SettingsScreen(
            themeChoice = AppThemeChoice.Light,
            darkTheme = false,
            onThemeChoice = {},
            reduceTransparency = true,
            onReduceTransparencyChange = {},
            statusBarInset = 12.dp,
        )
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Ajustes - reduzir transparência (Escuro)")
@Composable
private fun SettingsReduceTransparencyDarkPreview() {
    FolioTheme(darkTheme = true) {
        SettingsScreen(
            themeChoice = AppThemeChoice.Dark,
            darkTheme = true,
            onThemeChoice = {},
            reduceTransparency = true,
            onReduceTransparencyChange = {},
            statusBarInset = 12.dp,
        )
    }
}

@Composable
private fun UndoActionBar(
    message: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    useHaze: Boolean,
    darkTheme: Boolean,
    refractionPercent: Int,
    readabilityPercent: Int,
    modifier: Modifier = Modifier,
    level: SurfaceLevel = SurfaceLevel.Real,
) {
    FloatingMaterialContainer(
        useHaze = useHaze,
        darkTheme = darkTheme,
        refractionPercent = refractionPercent,
        readabilityPercent = readabilityPercent,
        level = level,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Ink, maxLines = 1, modifier = Modifier.weight(1f))
            FolioSnackbarAction(label = "Desfazer", onClick = onUndo, contentDescription = "Desfazer ação")
            FolioDismissAction(onDismiss = onDismiss)
        }
    }
}

/** 48dp dismiss button with the same 2dp Olive focus ring as [FolioSnackbarAction]. */
@Composable
private fun FolioDismissAction(onDismiss: () -> Unit) {
    FolioToolbarIconButton(onDismiss, "Dispensar aviso", size = 48.dp) {
        Text("×", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Secondary)
    }
}

/** Text action with a visible 2dp Olive focus ring, sized for touch (>= 48dp). */
@Composable
private fun FolioSnackbarAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    FolioTextButton(label, onClick,
        modifier = modifier.then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        accent = FolioPalette.Olive)
}

/**
 * Glass snackbar content. The host lives inside the Scaffold content (Haze's sampled layer),
 * so it uses the dense L2 tint instead of sampling its own backdrop.
 */
@Composable
internal fun FolioSnackbar(
    data: SnackbarData,
    useHaze: Boolean,
    darkTheme: Boolean,
    refractionPercent: Int,
    readabilityPercent: Int,
    modifier: Modifier = Modifier,
) {
    Snackbar(snackbarData = data, modifier = modifier)
}

/** Bottom fade behind the floating dock + navigation bar: transparent → Canvas 55%. */
@Composable
private fun DockScrim(navigationInset: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(navigationInset + 84.dp)
            .background(
                Brush.verticalGradient(
                    // ~46dp of fade inside the 84dp band, then a flat 55% wash at the bottom.
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        1f to FolioPalette.Canvas.copy(alpha = 0.55f),
                    ),
                ),
            ),
    )
}

/** Solid status bar backing with a short fade below it; drawn behind interactive overlays. */
@Composable
private fun TopFadeScrim(statusBarInset: Dp = 0.dp, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().height(statusBarInset + 8.dp)) {
        Box(Modifier.fillMaxWidth().height(statusBarInset).background(FolioPalette.Canvas))
        Box(
            Modifier.fillMaxWidth().height(8.dp).background(
                Brush.verticalGradient(
                    colors = listOf(FolioPalette.Canvas.copy(alpha = 0.55f), Color.Transparent),
                ),
            ),
        )
    }
}

private data class PreviewSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
) : SnackbarVisuals

private class PreviewSnackbarData(override val visuals: SnackbarVisuals) : SnackbarData {
    override fun performAction() {}
    override fun dismiss() {}
}

@Preview(showBackground = true, widthDp = 412, name = "Desfazer artigo (Claro)")
@Composable
private fun UndoActionBarLightPreview() = UndoActionBarSample(darkTheme = false)

@Preview(showBackground = true, widthDp = 412, name = "Desfazer artigo (Escuro)")
@Composable
private fun UndoActionBarDarkPreview() = UndoActionBarSample(darkTheme = true)

@Composable
private fun UndoActionBarSample(darkTheme: Boolean) {
    FolioTheme(darkTheme = darkTheme) {
        Box(Modifier.background(FolioPalette.Canvas).padding(20.dp)) {
            UndoActionBar(
                message = "Artigo excluído",
                onUndo = {},
                onDismiss = {},
                useHaze = false,
                darkTheme = darkTheme,
                refractionPercent = 35,
                readabilityPercent = 72,
                level = SurfaceLevel.Translucent,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Captura salva (Claro)")
@Composable
private fun CaptureStatusBarSavedLightPreview() = CaptureStatusBarSample(CapturePhase.Saved, darkTheme = false)

@Preview(showBackground = true, widthDp = 412, name = "Captura com erro (Escuro)")
@Composable
private fun CaptureStatusBarFailedDarkPreview() = CaptureStatusBarSample(CapturePhase.Failed, darkTheme = true)

@Composable
private fun CaptureStatusBarSample(phase: CapturePhase, darkTheme: Boolean) {
    FolioTheme(darkTheme = darkTheme) {
        Box(Modifier.background(FolioPalette.Canvas).padding(vertical = 12.dp)) {
            CaptureStatusBar(
                feedback = CaptureFeedback(
                    shareId = "preview",
                    phase = phase,
                    message = if (phase == CapturePhase.Failed) "Sem conexão com o servidor." else null,
                ),
                useHaze = false,
                darkTheme = darkTheme,
                refractionPercent = 35,
                readabilityPercent = 72,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Snackbar de vidro (Claro)")
@Composable
private fun GlassSnackbarLightPreview() = GlassSnackbarSample(darkTheme = false)

@Preview(showBackground = true, widthDp = 412, name = "Snackbar de vidro (Escuro)")
@Composable
private fun GlassSnackbarDarkPreview() = GlassSnackbarSample(darkTheme = true)

@Composable
private fun GlassSnackbarSample(darkTheme: Boolean) {
    FolioTheme(darkTheme = darkTheme) {
        Box(Modifier.background(FolioPalette.Canvas).padding(20.dp)) {
            FolioSnackbar(
                data = PreviewSnackbarData(PreviewSnackbarVisuals("Artigo arquivado", "Desfazer", withDismissAction = true)),
                useHaze = false,
                darkTheme = darkTheme,
                refractionPercent = 35,
                readabilityPercent = 72,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 180, name = "Scrims do dock e topo (Claro)")
@Composable
private fun ScrimsLightPreview() = ScrimsSample(darkTheme = false)

@Preview(showBackground = true, widthDp = 412, heightDp = 180, name = "Scrims do dock e topo (Escuro)")
@Composable
private fun ScrimsDarkPreview() = ScrimsSample(darkTheme = true)

@Composable
private fun ScrimsSample(darkTheme: Boolean) {
    FolioTheme(darkTheme = darkTheme) {
        Box(Modifier.fillMaxWidth().height(180.dp).background(FolioPalette.OliveSoft)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(6) {
                    Text("Conteúdo de amostra atrás dos scrims", style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Ink)
                }
            }
            TopFadeScrim(statusBarInset = 24.dp, modifier = Modifier.align(Alignment.TopCenter))
            DockScrim(navigationInset = 24.dp, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun RowScope.ToolbarDestination(label: String, icon: ReaderIcon, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.widthIn(min = 88.dp).heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected; contentDescription = "$label${if (selected) ", selecionado" else ""}" }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ReaderIconView(icon, Modifier.size(24.dp), if (selected) FolioPalette.Olive else FolioPalette.Secondary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) FolioPalette.Olive else FolioPalette.Secondary)
    }
}

@Composable
private fun IconAction(label: String, icon: ReaderIcon, onClick: () -> Unit) {
    val tint by animateColorAsState(
        targetValue = if (icon == ReaderIcon.FavoriteFilled) FolioPalette.Clay else FolioPalette.Ink,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "reader-action-tint",
    )
    Box(
        Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                fadeIn(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)) togetherWith
                    fadeOut(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy))
            },
            label = "reader-action-icon",
        ) { visibleIcon -> ReaderIconView(visibleIcon, Modifier.size(24.dp), tint) }
    }
}

@Composable
private fun SettingsScreen(
    themeChoice: AppThemeChoice,
    darkTheme: Boolean,
    onThemeChoice: (AppThemeChoice) -> Unit,
    reduceTransparency: Boolean,
    onReduceTransparencyChange: (Boolean) -> Unit,
    statusBarInset: Dp,
    syncRepository: ArticleRepository? = null,


    onBack: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    queueOpenRequest: Int = 0,
) {
    Column(
        modifier = Modifier.fillMaxSize().background(FolioPalette.Canvas)
            .padding(top = statusBarInset + 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FolioBackButton(onBack = onBack, label = "Voltar dos ajustes", immediate = true)
            Text("Ajustes", style = MaterialTheme.typography.headlineLarge, color = FolioPalette.Ink)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        if (syncRepository != null) {
            FolioCaptureQueueSettings(queueOpenRequest)
            com.felipeserver.nous_readitlater.sync.DriveSyncSettings(syncRepository)
        }
        FolioSettingsCard {
            Column {
                Text(
                    text = "Aparência",
                    style = MaterialTheme.typography.titleLarge,
                    color = FolioPalette.Ink,
                )
                Text(
                    text = "Escolha entre tema claro, escuro ou acompanhar o sistema.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioPalette.Secondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeChoice.entries.forEach { option ->
                        val selected = themeChoice == option
                        val optionIcon = when (option) {
                            AppThemeChoice.System -> Icons.Outlined.BrightnessAuto
                            AppThemeChoice.Light -> Icons.Outlined.LightMode
                            AppThemeChoice.Dark -> Icons.Outlined.DarkMode
                        }
                        FolioChoice(
                            selected = selected,
                            onClick = { onThemeChoice(option) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = optionIcon,
                                    contentDescription = null,
                                    tint = if (selected) FolioPalette.Olive else FolioPalette.Secondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) FolioPalette.Ink else FolioPalette.Secondary,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }

        FolioAboutCard()

        }
    }
}

@Composable
private fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 24.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.labelSmall, color = FolioPalette.Secondary, letterSpacing = 1.0.sp)
}

@Composable
private fun SearchGlyph(modifier: Modifier = Modifier, tint: Color, accessibilityLabel: String? = "Buscar") {
    val accessibleModifier = if (accessibilityLabel == null) {
        modifier.semantics { hideFromAccessibility() }
    } else {
        modifier.semantics { contentDescription = accessibilityLabel }
    }
    androidx.compose.foundation.Canvas(accessibleModifier) {
        val stroke = 1.7.dp.toPx()
        val radius = size.minDimension * .31f
        val centerX = size.width * .42f
        val centerY = size.height * .42f
        drawCircle(color = tint, radius = radius, center = androidx.compose.ui.geometry.Offset(centerX, centerY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
        drawLine(color = tint, start = androidx.compose.ui.geometry.Offset(size.width * .65f, size.height * .65f), end = androidx.compose.ui.geometry.Offset(size.width * .9f, size.height * .9f), strokeWidth = stroke)
    }
}

private enum class ReaderIcon { Back, Favorite, FavoriteFilled, MarkRead, MarkUnread, Close, More, Library, Search, Archive, Delete, Restore, Settings, Recent }

@Composable
private fun ReaderIconView(icon: ReaderIcon, modifier: Modifier = Modifier, tint: Color) {
    androidx.compose.foundation.Canvas(modifier) {
        val s = size.minDimension
        val stroke = s * .085f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, androidx.compose.ui.geometry.Offset(x1 * s, y1 * s), androidx.compose.ui.geometry.Offset(x2 * s, y2 * s), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        fun circle(x: Float, y: Float, radius: Float, filled: Boolean = false) = drawCircle(tint, radius * s, androidx.compose.ui.geometry.Offset(x * s, y * s), style = if (filled) androidx.compose.ui.graphics.drawscope.Fill else Stroke(stroke))
        when (icon) {
            ReaderIcon.Back -> { line(.72f,.18f,.38f,.5f); line(.38f,.5f,.72f,.82f); line(.4f,.5f,.88f,.5f) }
            ReaderIcon.Favorite, ReaderIcon.FavoriteFilled -> {
                val path = androidx.compose.ui.graphics.Path().apply { moveTo(.5f*s,.83f*s); cubicTo(.4f*s,.73f*s,.16f*s,.56f*s,.16f*s,.35f*s); cubicTo(.16f*s,.12f*s,.44f*s,.1f*s,.5f*s,.29f*s); cubicTo(.57f*s,.1f*s,.84f*s,.12f*s,.84f*s,.35f*s); cubicTo(.84f*s,.56f*s,.61f*s,.73f*s,.5f*s,.83f*s); close() }
                drawPath(path, tint, style = if (icon == ReaderIcon.FavoriteFilled) androidx.compose.ui.graphics.drawscope.Fill else Stroke(stroke))
            }
            ReaderIcon.MarkRead -> { circle(.5f,.5f,.36f); line(.29f,.5f,.44f,.65f); line(.44f,.65f,.73f,.34f) }
            ReaderIcon.MarkUnread -> { circle(.5f,.5f,.34f); circle(.5f,.5f,.07f,true) }
            ReaderIcon.Close -> { line(.28f,.28f,.72f,.72f); line(.72f,.28f,.28f,.72f) }
            ReaderIcon.More -> { circle(.2f,.5f,.065f,true); circle(.5f,.5f,.065f,true); circle(.8f,.5f,.065f,true) }
            ReaderIcon.Library -> { drawRoundRect(tint, androidx.compose.ui.geometry.Offset(.17f*s,.13f*s), androidx.compose.ui.geometry.Size(.66f*s,.74f*s), androidx.compose.ui.geometry.CornerRadius(.08f*s), style = Stroke(stroke)); line(.29f,.34f,.71f,.34f); line(.29f,.5f,.71f,.5f); line(.29f,.66f,.62f,.66f) }
            ReaderIcon.Search -> { circle(.43f,.43f,.27f); line(.62f,.62f,.84f,.84f) }
            ReaderIcon.Recent -> { circle(.5f,.5f,.36f); line(.5f,.27f,.5f,.5f); line(.5f,.5f,.68f,.59f) }
            ReaderIcon.Archive -> { drawRoundRect(tint, androidx.compose.ui.geometry.Offset(.16f*s,.27f*s), androidx.compose.ui.geometry.Size(.68f*s,.56f*s), androidx.compose.ui.geometry.CornerRadius(.08f*s), style = Stroke(stroke)); line(.12f,.2f,.88f,.2f); line(.36f,.47f,.64f,.47f); line(.36f,.47f,.5f,.61f); line(.64f,.47f,.5f,.61f) }
            ReaderIcon.Delete -> { line(.24f,.3f,.76f,.3f); line(.38f,.2f,.62f,.2f); line(.3f,.34f,.35f,.82f); line(.7f,.34f,.65f,.82f); line(.35f,.82f,.65f,.82f); line(.43f,.4f,.45f,.72f); line(.57f,.4f,.55f,.72f) }
            ReaderIcon.Restore -> { line(.78f,.38f,.7f,.22f); line(.7f,.22f,.53f,.16f); line(.53f,.16f,.34f,.2f); line(.34f,.2f,.2f,.33f); line(.2f,.33f,.17f,.52f); line(.17f,.52f,.24f,.7f); line(.24f,.7f,.4f,.81f); line(.4f,.81f,.6f,.82f); line(.5f,.4f,.5f,.68f); line(.5f,.68f,.37f,.56f); line(.5f,.68f,.63f,.56f) }
            ReaderIcon.Settings -> {
                drawCircle(tint,.31f*s, androidx.compose.ui.geometry.Offset(.5f*s,.5f*s), style = Stroke(stroke))
                circle(.5f,.5f,.09f)
                for (i in 0 until 8) { val a = (i * 45f) * Math.PI / 180.0; val cx=.5f+ kotlin.math.cos(a).toFloat()*.39f; val cy=.5f+ kotlin.math.sin(a).toFloat()*.39f; line(.5f+ kotlin.math.cos(a).toFloat()*.3f,.5f+kotlin.math.sin(a).toFloat()*.3f,cx,cy) }
            }
        }
    }
}
