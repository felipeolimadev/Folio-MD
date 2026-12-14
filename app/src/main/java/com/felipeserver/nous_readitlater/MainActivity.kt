package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontFamily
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
import com.felipeserver.nous_readitlater.data.ArticleRepository
import com.felipeserver.nous_readitlater.data.ProcessorId
import com.felipeserver.nous_readitlater.data.SavedArticle
import com.felipeserver.nous_readitlater.data.SharedInputParser
import com.felipeserver.nous_readitlater.data.SourceKind
import com.felipeserver.nous_readitlater.data.selectContinueReadingArticle
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class ReaderScreen { Library, Archive, Settings, Search, Article }
private enum class AppThemeChoice(val label: String, val storedValue: String) {
    System("Sistema", "system"), Light("Claro", "light"), Dark("Escuro", "dark");
    companion object { fun from(value: String?) = entries.firstOrNull { it.storedValue == value } ?: System }
}
private enum class CapturePhase { Saving, Saved, Failed }
private data class CaptureFeedback(val shareId: String, val phase: CapturePhase, val message: String? = null)
private enum class UndoKind { Archive, Delete }
private data class PendingUndo(val article: Article, val kind: UndoKind)
private data class PendingDeleteConfirmation(val article: Article)
private enum class ReadingFilter(val label: String) { All("Todos"), Unread("Não lidos"), Completed("Lidos") }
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
internal enum class GlassLevel { Real, Translucent }

/** Mirrors the system animator duration scale (0 = animations off). */

private data class Article(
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        acceptShareIntent(intent)
        enableEdgeToEdge()
        setContent {
            var themeChoice by rememberSaveable {
                mutableStateOf(AppThemeChoice.from(getSharedPreferences("nous_preferences", MODE_PRIVATE).getString("theme", "system")))
            }
            var glassRefractionPercent by rememberSaveable {
                mutableStateOf(
                    getSharedPreferences("nous_preferences", MODE_PRIVATE)
                        .getInt("glasmio_refraction_percent", 35)
                        .coerceIn(0, 100),
                )
            }
            var glassReadabilityPercent by rememberSaveable {
                mutableStateOf(
                    getSharedPreferences("nous_preferences", MODE_PRIVATE)
                        .getInt("glasmio_readability_percent", 72)
                        .coerceIn(0, 100),
                )
            }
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
                    glass = GlassStyle(
                        blur = 0.3f + 2.1f * glassReadabilityPercent / 100f,
                        refractionAmount = 1.6f * glassRefractionPercent / 100f,
                        refractionHeight = if (glassRefractionPercent == 0) 0f else 1.5f,
                        depthEffect = true,
                        chromaticAberration = true,
                    ),
                ) {
                    val repository = (application as ReaderApplication).articleRepository
                    com.felipeserver.nous_readitlater.sync.GoogleFirstLaunchOnboarding(repository) {
                        ReaderApp(
                            repository = repository,
                            pendingShare = pendingShare,
                            themeChoice = themeChoice,
                            darkTheme = useDarkTheme,
                            glassRefractionPercent = glassRefractionPercent,
                            glassReadabilityPercent = glassReadabilityPercent,
                            readerUseSerif = readerUseSerif,
                            readerFontSizeSp = readerFontSizeSp,
                            readerLineSpacing = ReaderLineSpacing.fromStoredValue(readerLineSpacingValue),
                            reduceTransparency = reduceTransparency,
                            onThemeChoice = { choice ->
                                themeChoice = choice
                                getSharedPreferences("nous_preferences", MODE_PRIVATE).edit().putString("theme", choice.storedValue).apply()
                            },
                            onReduceTransparencyChange = { enabled ->
                                reduceTransparency = enabled
                                getSharedPreferences("nous_preferences", MODE_PRIVATE).edit().putBoolean("glass_reduce_transparency", enabled).apply()
                            },
                            onHazeSettingsChange = { refraction, readability ->
                                val clampedRefraction = refraction.coerceIn(0, 100)
                                val clampedReadability = readability.coerceIn(0, 100)
                                glassRefractionPercent = clampedRefraction
                                glassReadabilityPercent = clampedReadability
                                getSharedPreferences("nous_preferences", MODE_PRIVATE)
                                    .edit()
                                    .putInt("glasmio_refraction_percent", clampedRefraction)
                                    .putInt("glasmio_readability_percent", clampedReadability)
                                    .apply()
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
    reduceTransparency: Boolean,
    onThemeChoice: (AppThemeChoice) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit,
    onHazeSettingsChange: (Int, Int) -> Unit,
    onReaderTypographyChange: (Boolean, Int, ReaderLineSpacing) -> Unit,
    onShareConsumed: (String) -> Unit,
) {
    var screen by rememberSaveable { mutableStateOf(ReaderScreen.Library) }
    var previousScreen by rememberSaveable { mutableStateOf(ReaderScreen.Library) }
    var settingsReturnScreen by rememberSaveable { mutableStateOf(ReaderScreen.Library) }
    var query by rememberSaveable { mutableStateOf("") }
    var librarySearchExpanded by rememberSaveable { mutableStateOf(false) }
    var showManualLinkSheet by rememberSaveable { mutableStateOf(false) }
    var selectedFilter by rememberSaveable { mutableStateOf(ReadingFilter.All) }
    var articleSort by rememberSaveable { mutableStateOf(ArticleSort.Newest) }
    var searchFilter by rememberSaveable { mutableStateOf(SearchFilter.All) }
    var selectedArticleId by rememberSaveable { mutableStateOf<String?>(null) }
    var previewRefresh by remember { mutableStateOf(0) }
    var selectedProcessorId by rememberSaveable { mutableStateOf(ProcessorId.KLEAD.storedValue) }
    var selectedMarkdownRenderer by rememberSaveable(selectedArticleId) { mutableStateOf(MarkdownRenderer.ENRICHED.storedValue) }
    var favorite by rememberSaveable { mutableStateOf(false) }
    var readerProgress by rememberSaveable { mutableStateOf(0f) }
    var readerOpeningFraction by rememberSaveable { mutableStateOf(0f) }
    var readerControlsVisible by remember(screen, selectedArticleId) { mutableStateOf(true) }
    var lastReadingArticleId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastReadingFraction by rememberSaveable { mutableStateOf(0f) }
    var showArticleMenu by remember { mutableStateOf(false) }
    var showReaderTypography by rememberSaveable(selectedArticleId) { mutableStateOf(false) }
    var showMessage by remember { mutableStateOf<String?>(null) }
    var pendingDeleteIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingUndo by remember { mutableStateOf<PendingUndo?>(null) }
    var pendingDeleteConfirmation by remember { mutableStateOf<PendingDeleteConfirmation?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    var continueCardBounds by remember { mutableStateOf<Pair<String, Rect>?>(null) }
    var searchFieldBounds by remember { mutableStateOf<Rect?>(null) }
    var processingProcessor by remember { mutableStateOf<String?>(null) }
    var processingError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val application = LocalContext.current.applicationContext as? ReaderApplication
    val syncStatus by remember(application) {
        application?.let { com.felipeserver.nous_readitlater.sync.DriveSyncSession.observeSyncStatus(it) }
            ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsState(initial = null)
    val driveSyncing = syncStatus == "syncing"

    val setArticleRead: (Article, Boolean) -> Unit = { target, isRead ->
        if (isRead && lastReadingArticleId == target.id) {
            lastReadingArticleId = null
            lastReadingFraction = 0f
        }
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

    LaunchedEffect(repository) {
        if (BuildConfig.NOUS_GOOGLE_WEB_CLIENT_ID.isNotBlank()) return@LaunchedEffect
        try {
            repository.seedArticles(starterArticleUrls)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            showMessage = "Não foi possível baixar os artigos iniciais. Confira sua conexão."
        }
    }

    val savedArticles by repository.observeArticles().collectAsState(initial = emptyList())
    LaunchedEffect(screen, savedArticles, pendingDeleteIds) {
        if (screen != ReaderScreen.Article) {
            val recent = selectContinueReadingArticle(savedArticles.filterNot { it.id in pendingDeleteIds })
            lastReadingArticleId = recent?.id
            lastReadingFraction = recent?.readProgress ?: 0f
        }
    }
    val articles = remember(savedArticles, previewRefresh) {
        savedArticles.map { saved ->
            val host = if (saved.sourceKind == SourceKind.LINK) {
                saved.url?.let { runCatching { java.net.URI(it).host?.removePrefix("www.") }.getOrNull() }
            } else null
            val formattedSource = listOfNotNull(
                host?.takeIf(String::isNotBlank),
                saved.author?.takeIf(String::isNotBlank),
            ).distinct().joinToString(" · ").ifBlank {
                if (saved.sourceKind == SourceKind.LINK) "Link salvo" else "Nota de texto"
            }
            Article(
                id = saved.id,
                title = saved.title,
                source = formattedSource,
                detail = "",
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
        if (lastReadingArticleId == target.id) { lastReadingArticleId = null; lastReadingFraction = 0f }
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
            if (lastReadingArticleId == target.id) { lastReadingArticleId = null; lastReadingFraction = 0f }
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

    val article = articles.firstOrNull { it.id == selectedArticleId } ?: articles.firstOrNull()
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

    LaunchedEffect(articleKey, articleDetails) {
        val details = currentArticleDetails ?: return@LaunchedEffect
        if (details.article.id != articleKey) return@LaunchedEffect
        val selectedHasResult = details.results.any { it.processorId == selectedProcessorId && !it.markdown.isNullOrBlank() }
        if (!selectedHasResult) {
            selectedProcessorId = details.article.primaryProcessor ?: ProcessorId.KLEAD.storedValue
        }
    }


    LaunchedEffect(pendingShare?.id) {
        val share = pendingShare ?: return@LaunchedEffect
        captureFeedback = CaptureFeedback(share.id, CapturePhase.Saving)
        try {
            val id = repository.captureSharedContent(share.text)
            selectedArticleId = id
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
            try { articleKey?.let { repository.reprocess(it, processor) } }
            catch (exception: Exception) { processingError = exception.message ?: "Falha ao reprocessar este artigo." }
            finally { processingProcessor = null }
        }
    }
    val onProcessorSelected: (String) -> Unit = { processorId ->
        selectedProcessorId = processorId
    }
    val onOpenArticle: (Article) -> Unit = { selected ->
        selectedArticleId = selected.id
        readerOpeningFraction = selected.saved?.readProgress?.takeUnless { selected.complete } ?: 0f
        readerProgress = readerOpeningFraction * 100f
        if (!selected.complete && selected.archivedAt == null) {
            lastReadingArticleId = selected.id
            lastReadingFraction = readerOpeningFraction
        }
        application?.backgroundScope?.launch {
            repository.setReadingProgress(selected.id, selected.saved?.readProgress ?: 0f, System.currentTimeMillis())
        }
        previousScreen = screen
        screen = ReaderScreen.Article
    }
    BackHandler(enabled = screen == ReaderScreen.Settings) { screen = settingsReturnScreen }
    BackHandler(enabled = screen == ReaderScreen.Article || screen == ReaderScreen.Search || screen == ReaderScreen.Archive) {
        screen = when (screen) {
            ReaderScreen.Article -> previousScreen
            ReaderScreen.Search, ReaderScreen.Archive -> ReaderScreen.Library
            else -> screen
        }
    }
    BackHandler(enabled = librarySearchExpanded && screen == ReaderScreen.Library) {
        librarySearchExpanded = false
    }

    val isReader = screen == ReaderScreen.Article && article != null
    val readingId = if (isReader) article?.id else null
    val latestReaderProgress by rememberUpdatedState(readerProgress)
    val persistedReadingProgress by rememberUpdatedState((article?.saved?.readProgress ?: 0f) * 100f)
    LaunchedEffect(readingId, readerProgress) {
        if (readingId != null && kotlin.math.abs(readerProgress - persistedReadingProgress) >= 1f) {
            delay(2_000)
            repository.setReadingProgress(readingId, readerProgress / 100f)
        }
    }
    val lifecycle = (LocalContext.current as? androidx.lifecycle.LifecycleOwner)?.lifecycle
    DisposableEffect(readingId, lifecycle) {
        fun flushProgress() {
            val progress = latestReaderProgress
            if (readingId != null && kotlin.math.abs(progress - persistedReadingProgress) >= 0.05f) {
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
    val libraryListState = rememberLazyListState()
    val archiveListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val compactThresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val compactNavigation = when (screen) {
        ReaderScreen.Library -> libraryListState.firstVisibleItemIndex > 0 || libraryListState.firstVisibleItemScrollOffset > compactThresholdPx
        ReaderScreen.Archive -> archiveListState.firstVisibleItemIndex > 0 || archiveListState.firstVisibleItemScrollOffset > compactThresholdPx
        ReaderScreen.Search -> searchListState.firstVisibleItemIndex > 0 || searchListState.firstVisibleItemScrollOffset > compactThresholdPx
        else -> false
    }
    val continueArticle = activeArticles.firstOrNull { it.id == lastReadingArticleId && !it.complete && it.archivedAt == null }
        ?.takeIf { screen == ReaderScreen.Library && selectedFilter != ReadingFilter.Completed && it.matchesQuery(query) }
    val continueOverlayBounds = continueCardBounds
        ?.takeIf { it.first == continueArticle?.id && it.second.bottom > it.second.top && it.second.right > it.second.left }
        ?.second

    val screenScaffold: @Composable () -> Unit = {
      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (isReader) navigation.calculateBottomPadding() + 72.dp else navigation.calculateBottomPadding() + 88.dp),
            ) { data ->
                GlassSnackbar(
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
        val topInset = bars.calculateTopPadding()
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = scaffoldPadding.calculateBottomPadding())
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
                ReaderScreen.Library -> if (activeArticles.isEmpty()) {
                    continueCardBounds = null
                    EmptyState(
                        "Nenhum artigo disponível",
                        "Adicione ou compartilhe um link para salvar seu primeiro artigo.",
                        Modifier.padding(start = 20.dp, top = topInset + 76.dp, end = 20.dp),
                    )
                } else LibraryScreen(
                    listState = libraryListState,
                    articles = activeArticles,
                    lastReadingArticleId = lastReadingArticleId,
                    lastReadingFraction = lastReadingFraction,
                    onContinueCardBounds = { articleId, bounds ->
                        if (bounds == null) {
                            if (continueCardBounds?.first == articleId) continueCardBounds = null
                        } else continueCardBounds = articleId to bounds
                    },
                    repository = repository,
                    statusBarInset = topInset,
                    onPreviewReady = { previewRefresh++ },
                    filter = selectedFilter,
                    sort = articleSort,
                    onFilter = { selectedFilter = it },
                    onSort = { articleSort = it },
                    query = query,
                    onQueryChange = { query = it },
                    onOpenArticle = onOpenArticle,
                    onArchiveArticle = archiveArticle,
                    onDeleteArticle = deleteArticle,
                )
                ReaderScreen.Search -> SearchScreen(
                    listState = searchListState,
                    onSearchFieldBounds = { searchFieldBounds = it },
                    query = query,
                    filter = searchFilter,
                    compact = compactNavigation,
                    articles = activeArticles,
                    repository = repository,
                    statusBarInset = topInset,
                    onPreviewReady = { previewRefresh++ },
                    onQueryChange = { query = it },
                    onFilter = { searchFilter = it },
                    onOpenArticle = onOpenArticle,
                    onArchiveArticle = archiveArticle,
                    onDeleteArticle = deleteArticle,
                )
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
                    statusBarInset = topInset,
                    selectedProcessorId = selectedProcessorId,
                    selectedMarkdownRenderer = selectedMarkdownRenderer,
                    showArticleMenu = showArticleMenu && captureFeedback == null,
                    showTypographySheet = showReaderTypography && captureFeedback == null,
                    processingProcessor = processingProcessor,
                    processingError = processingError,
                    favorite = favorite,
                    isRead = currentArticle.complete,
                    progress = readerOpeningFraction * 100f,
                    onReaderControlsVisibilityChange = { readerControlsVisible = it },
                    useSerif = readerUseSerif,
                    fontSizeSp = readerFontSizeSp,
                    lineSpacing = readerLineSpacing,
                    onTypographyChange = onReaderTypographyChange,
                    onTypographySheetChange = { showReaderTypography = it },
                    onFavorite = { favorite = !favorite },
                    onBack = { screen = previousScreen },
                    onToggleRead = { setArticleRead(currentArticle, !currentArticle.complete) },
                    onMenu = { showArticleMenu = true },
                    onDismissMenu = { showArticleMenu = false },
                    onArchiveToggle = {
                        if (currentArticle.archivedAt == null) archiveArticle(currentArticle) else restoreArticle(currentArticle)
                        screen = previousScreen
                    },
                    onProgress = { value ->
                        readerProgress = value
                        if (!currentArticle.complete && currentArticle.archivedAt == null && value > 0f && value < 100f) {
                            lastReadingArticleId = currentArticle.id
                            lastReadingFraction = value / 100f
                        } else if (value >= 100f && lastReadingArticleId == currentArticle.id) {
                            lastReadingArticleId = null
                            lastReadingFraction = 0f
                        }
                    },
                    onReadToEnd = { setArticleRead(currentArticle, true) },
                    onSelectProcessor = onProcessorSelected,
                    onSelectMarkdownRenderer = { selectedMarkdownRenderer = it.storedValue },
                    onReprocess = { reprocess(selectedProcessorId) },
                    onUseAsPrimary = {
                        scope.launch {
                        try { repository.selectPrimary(currentArticle.id, selectedProcessorId); showMessage = "Resultado definido como conteúdo principal." }
                        catch (exception: Exception) { showMessage = exception.message ?: "Não foi possível selecionar este resultado." }
                        }
                    },
                ) }
                ReaderScreen.Settings -> SettingsScreen(
                    themeChoice = themeChoice,
                    darkTheme = darkTheme,
                    onThemeChoice = onThemeChoice,
                    reduceTransparency = reduceTransparency,
                    onReduceTransparencyChange = onReduceTransparencyChange,
                    refractionPercent = glassRefractionPercent,
                    readabilityPercent = glassReadabilityPercent,
                    onHazeSettingsChange = onHazeSettingsChange,
                    statusBarInset = topInset,
                    syncRepository = repository,
                )
                    }
                    }
                }
            }
            DockScrim(
                navigationInset = navigation.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            if (!useHaze && continueArticle != null && continueOverlayBounds != null) {
                ContinueReadingOverlay(
                    article = continueArticle,
                    progressFraction = lastReadingFraction,
                    bounds = continueOverlayBounds,
                    onClick = { onOpenArticle(continueArticle) },
                )
            }
            TopFadeScrim(
                statusBarInset = topInset,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            if (!useHaze && screen in setOf(ReaderScreen.Library, ReaderScreen.Archive, ReaderScreen.Search)) {
                CompactGlassHeader(
                    compact = compactNavigation,
                    syncing = driveSyncing && screen == ReaderScreen.Library,
                    activeUnread = activeArticles.count { !it.complete },
                    onSettings = { settingsReturnScreen = screen; screen = ReaderScreen.Settings },
                    onAddLink = { showManualLinkSheet = true },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = bars.calculateTopPadding() + 12.dp),
                )
            }
            if (!useHaze && screen == ReaderScreen.Search && searchFieldBounds != null) {
                SearchFieldOverlay(bounds = searchFieldBounds!!, query = query, onQueryChange = { query = it }, useHaze = false, refractionPercent = glassRefractionPercent, readabilityPercent = glassReadabilityPercent)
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
                                favorite = favorite,
                                isLinkArticle = article.saved?.sourceKind == SourceKind.LINK,
                                savedUrl = article.saved?.url,
                                onFavorite = { favorite = !favorite },
                                onSelectProcessor = onProcessorSelected,
                                onSelectMarkdownRenderer = { selectedMarkdownRenderer = it.storedValue },
                                onReprocess = { reprocess(selectedProcessorId) },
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
                    AnimatedVisibility(
                        visible = showReaderControls,
                        enter = if (reduceReaderMotion) EnterTransition.None else fadeIn(),
                        exit = if (reduceReaderMotion) ExitTransition.None else fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        ReadingProgressIndicator(
                            progress = readerProgress,
                            articleMinutes = article.minutes,
                            bottomInset = navigation.calculateBottomPadding(),
                            useHaze = false,
                            darkTheme = darkTheme,
                            refractionPercent = glassRefractionPercent,
                            readabilityPercent = glassReadabilityPercent,
                            modifier = Modifier,
                        )
                    }
                } else {
                    ReaderFloatingToolbar(
                        selected = when (screen) {
                            ReaderScreen.Search -> ReaderScreen.Search
                            else -> screen
                        },
                        bottomInset = dockBottomInset,
                        compact = compactNavigation,
                        query = query,
                        searchExpanded = librarySearchExpanded && screen == ReaderScreen.Library,
                        onQueryChange = { query = it },
                        onSearchOpen = {
                            if (screen != ReaderScreen.Library) screen = ReaderScreen.Library
                            librarySearchExpanded = true
                        },
                        onSearchClose = {
                            librarySearchExpanded = false
                            query = ""
                        },
                        onSearchCollapseToTabs = { librarySearchExpanded = false },
                        onSelect = { destination ->
                            librarySearchExpanded = false
                            screen = destination
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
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
                    level = GlassLevel.Translucent,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp)
                        .padding(bottom = navigation.calculateBottomPadding() + 88.dp),
                )
            }
        }
      }
    }

    if (useHaze) {
        FolioScene(
            modifier = Modifier.fillMaxSize(),
            background = { screenScaffold() },
            content = {
                Box(Modifier.fillMaxSize()) {
                    if (screen == ReaderScreen.Search && searchFieldBounds != null) {
                        SearchFieldOverlay(bounds = searchFieldBounds!!, query = query, onQueryChange = { query = it }, useHaze = true, refractionPercent = glassRefractionPercent, readabilityPercent = glassReadabilityPercent)
                    }
                    if (continueArticle != null && continueOverlayBounds != null) {
                        ContinueReadingOverlay(
                            article = continueArticle,
                            progressFraction = lastReadingFraction,
                            bounds = continueOverlayBounds,
                            onClick = { onOpenArticle(continueArticle) },
                        )
                    }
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
                                favorite = favorite,
                                isLinkArticle = article.saved?.sourceKind == SourceKind.LINK,
                                savedUrl = article.saved?.url,
                                onFavorite = { favorite = !favorite },
                                onSelectProcessor = onProcessorSelected,
                                onSelectMarkdownRenderer = { selectedMarkdownRenderer = it.storedValue },
                                onReprocess = { reprocess(selectedProcessorId) },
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
                        AnimatedVisibility(
                            visible = showReaderControls,
                            enter = if (reduceReaderMotion) EnterTransition.None else fadeIn(),
                            exit = if (reduceReaderMotion) ExitTransition.None else fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) {
                            ReadingProgressIndicator(
                                progress = readerProgress,
                                articleMinutes = article.minutes,
                                bottomInset = navigation.calculateBottomPadding(),
                                useHaze = true,
                                darkTheme = darkTheme,
                                refractionPercent = glassRefractionPercent,
                                readabilityPercent = glassReadabilityPercent,
                                modifier = Modifier,
                            )
                        }
                    } else {
                        if (screen == ReaderScreen.Library || screen == ReaderScreen.Archive || screen == ReaderScreen.Search) {
                            CompactGlassHeader(
                                compact = compactNavigation,
                                syncing = driveSyncing && screen == ReaderScreen.Library,
                                activeUnread = activeArticles.count { !it.complete },
                                onSettings = { settingsReturnScreen = screen; screen = ReaderScreen.Settings },
                                onAddLink = { showManualLinkSheet = true },
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = bars.calculateTopPadding() + 12.dp),
                            )
                        }
                        ReaderFloatingToolbar(
                            selected = if (screen == ReaderScreen.Search) ReaderScreen.Search else screen,
                            bottomInset = dockBottomInset,
                            compact = compactNavigation,
                            query = query,
                            searchExpanded = librarySearchExpanded && screen == ReaderScreen.Library,
                            onQueryChange = { query = it },
                            onSearchOpen = {
                                if (screen != ReaderScreen.Library) screen = ReaderScreen.Library
                                librarySearchExpanded = true
                            },
                            onSearchClose = {
                                librarySearchExpanded = false
                                query = ""
                            },
                            onSearchCollapseToTabs = { librarySearchExpanded = false },
                            onSelect = { destination ->
                                librarySearchExpanded = false
                                screen = destination
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                    pendingUndo?.takeIf { it.kind == UndoKind.Delete }?.let { action ->
                        UndoActionBar(
                            message = if (action.kind == UndoKind.Delete) "Artigo removido" else "Artigo arquivado",
                            onUndo = undoPendingAction,
                            onDismiss = dismissPendingAction,
                            useHaze = screen == ReaderScreen.Settings,
                            darkTheme = darkTheme,
                            refractionPercent = glassRefractionPercent,
                            readabilityPercent = glassReadabilityPercent,
                            level = if (screen == ReaderScreen.Settings) GlassLevel.Real else GlassLevel.Translucent,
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
                }
            },
        )
    } else {
        Box(Modifier.fillMaxSize()) {
            screenScaffold()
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
        }
    }

    if (showManualLinkSheet && captureFeedback == null) {
        ManualLinkSheet(
            repository = repository,
            onDismiss = { showManualLinkSheet = false },
            onSaved = {
                showManualLinkSheet = false
                scope.launch { snackbarHostState.showSnackbar("Link salvo na biblioteca") }
            },
        )
    }
    showMessage?.takeIf { captureFeedback == null }?.let { message ->
        Dialog(onDismissRequest = { showMessage = null }) {
            FloatingGlassContainer(
                useHaze = false,
                darkTheme = darkTheme,
                refractionPercent = glassRefractionPercent,
                readabilityPercent = glassReadabilityPercent,
                level = GlassLevel.Translucent,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = FolioPalette.Ink,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showMessage = null }) {
                            Text("Fechar", color = FolioPalette.Olive, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteConfirmation?.takeIf { captureFeedback == null }?.let { confirmation ->
        AlertDialog(
            onDismissRequest = { pendingDeleteConfirmation = null },
            containerColor = FolioPalette.Surface,
            titleContentColor = FolioPalette.Ink,
            textContentColor = FolioPalette.Secondary,
            title = { Text("Excluir artigo?") },
            text = { Text("\"${confirmation.article.title}\" será removido definitivamente após o período de desfazer.") },
            dismissButton = {
                TextButton(onClick = { pendingDeleteConfirmation = null }) {
                    Text("Cancelar", color = FolioPalette.Secondary)
                }
            },
            confirmButton = {
                TextButton(onClick = confirmDeleteArticle) {
                    Text("Excluir", color = FolioPalette.Clay, fontWeight = FontWeight.SemiBold)
                }
            },
        )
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
        FloatingGlassContainer(
            useHaze = useHaze,
            darkTheme = darkTheme,
            refractionPercent = refractionPercent,
            readabilityPercent = readabilityPercent,
            level = GlassLevel.Real,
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
                            CapturePhase.Saving -> CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = FolioPalette.Olive,
                                strokeWidth = 2.5.dp,
                            )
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
    lastReadingArticleId: String? = null,
    lastReadingFraction: Float = 0f,
    onContinueCardBounds: (String, Rect?) -> Unit = { _, _ -> },
    repository: ArticleRepository?,
    statusBarInset: Dp,
    onPreviewReady: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    filter: ReadingFilter,
    sort: ArticleSort,
    onFilter: (ReadingFilter) -> Unit,
    onSort: (ArticleSort) -> Unit,
    onOpenArticle: (Article) -> Unit,
    onArchiveArticle: (Article) -> Unit,
    onDeleteArticle: (Article) -> Unit,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val inProgress = remember(articles, lastReadingArticleId, filter, query) {
        val candidate = articles.firstOrNull { it.id == lastReadingArticleId && !it.complete && it.archivedAt == null }
        candidate?.takeIf { filter != ReadingFilter.Completed && it.matchesQuery(query) }
    }
    val filtered = remember(articles, filter, sort, query) {
        val matching = when (filter) {
            ReadingFilter.All -> articles
            ReadingFilter.Unread -> articles.filterNot { it.complete }
            ReadingFilter.Completed -> articles.filter { it.complete }
        }
        val terms = query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        val searched = matching.filter { item ->
            val fields = "${item.title} ${item.source} ${item.detail}"
            terms.all { fields.contains(it, ignoreCase = true) }
        }
        when (sort) {
            ArticleSort.Newest -> searched.sortedByDescending { it.saved?.createdAt ?: 0L }
            ArticleSort.Oldest -> searched.sortedBy { it.saved?.createdAt ?: 0L }
            ArticleSort.Title -> searched.sortedBy { it.title.lowercase() }
        }
    }
    val visibleArticles = remember(filtered, filter, inProgress) {
        if (inProgress != null) filtered.filterNot { it.id == inProgress.id } else filtered
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(Color.Transparent),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = statusBarInset + 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item(key = "brand") { Spacer(Modifier.height(if (inProgress != null) 62.dp else 50.dp)) }
        if (inProgress != null) {
            item(key = "continue_panel") {
                var hasReportedBounds by remember(inProgress.id) { mutableStateOf(false) }
                DisposableEffect(inProgress.id) { onDispose { onContinueCardBounds(inProgress.id, null) } }
                Box(Modifier.fillMaxWidth().onGloballyPositioned {
                    val p = it.positionInRoot()
                    onContinueCardBounds(inProgress.id, Rect(p.x, p.y, p.x + it.size.width, p.y + it.size.height)); hasReportedBounds = true
                }) {
                    ContinueReadingPanel(inProgress, lastReadingFraction, onClick = { onOpenArticle(inProgress) }, modifier = Modifier.alpha(0f).clearAndSetSemantics { })
                }
            }
        }
        item(key = "filters_and_sort") {
            val totalCount = articles.size
            val unreadCount = articles.count { !it.complete }
            val readCount = articles.count { it.complete }
            val chipCounts = listOf(totalCount, unreadCount, readCount)
            var filterMenuExpanded by remember { mutableStateOf(false) }
            var filterAnchor by remember { mutableStateOf(Rect.Zero) }
            var sortAnchor by remember { mutableStateOf(Rect.Zero) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f).onGloballyPositioned { filterAnchor = it.boundsInWindow() }) {
                    val selectedIndex = ReadingFilter.entries.indexOf(filter).coerceAtLeast(0)
                    Surface(
                        onClick = { filterMenuExpanded = true },
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .semantics { contentDescription = "Filtrar artigos. Filtro atual: ${filter.label}, ${chipCounts[selectedIndex]} artigos" },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, FolioPalette.Border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${filter.label} · ${chipCounts[selectedIndex]}",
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
                    if (filterMenuExpanded && filterAnchor != Rect.Zero) GlassMenu(filterAnchor, { filterMenuExpanded = false },
                        ReadingFilter.entries.mapIndexed { index, option ->
                            GlassMenuItem("${option.label} · ${chipCounts[index]}", if (filter == option) Icons.Outlined.Check else null) { onFilter(option); filterMenuExpanded = false }
                        })
                }
                Box(Modifier.onGloballyPositioned { sortAnchor = it.boundsInWindow() }) {
                    Surface(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .semantics { contentDescription = "Ordenar artigos. Ordem atual: ${sort.label}" },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, FolioPalette.Border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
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
                    if (sortMenuExpanded && sortAnchor != Rect.Zero) GlassMenu(sortAnchor, { sortMenuExpanded = false },
                        ArticleSort.entries.map { option ->
                            GlassMenuItem(option.label, if (sort == option) Icons.Outlined.Check else null) { onSort(option); sortMenuExpanded = false }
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
                    TextButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.heightIn(min = 36.dp),
                    ) {
                        Text("Limpar", style = MaterialTheme.typography.labelMedium, color = FolioPalette.Olive)
                    }
                }
            }
        }
        if (visibleArticles.isEmpty()) {
            item(key = "empty") { EmptyState("Nenhum artigo neste filtro", "Experimente outra seleção para continuar explorando.") }
        } else if (sort == ArticleSort.Title) {
            item(key = "title_spacer") { Spacer(Modifier.height(14.dp)) }
            items(visibleArticles, key = { it.id }) { item ->
                ArticleRow(item, onClick = { onOpenArticle(item) }, modifier = Modifier.animateItem(), repository = repository, onPreviewReady = onPreviewReady, onArchive = { onArchiveArticle(item) }, onDelete = { onDeleteArticle(item) })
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
                    ArticleRow(item, onClick = { onOpenArticle(item) }, modifier = Modifier.animateItem(), repository = repository, onPreviewReady = onPreviewReady, onArchive = { onArchiveArticle(item) }, onDelete = { onDeleteArticle(item) })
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = statusBarInset + 16.dp, bottom = 128.dp),
    ) {
        item(key = "brand") { Spacer(Modifier.height(50.dp)) }
        item(key = "title") {
            Text("Arquivo", style = MaterialTheme.typography.headlineLarge, color = FolioPalette.Ink, modifier = Modifier.padding(top = 28.dp, bottom = 8.dp))
            Text("Deslize para restaurar ou excluir um artigo.", style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary, modifier = Modifier.padding(bottom = 20.dp))
        }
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
    onSearchFieldBounds: (Rect?) -> Unit,
    query: String,
    filter: SearchFilter,
    compact: Boolean = false,
    articles: List<Article>,
    repository: ArticleRepository,
    statusBarInset: Dp,
    onPreviewReady: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilter: (SearchFilter) -> Unit,
    onOpenArticle: (Article) -> Unit,
    onArchiveArticle: (Article) -> Unit,
    onDeleteArticle: (Article) -> Unit,
) {
    DisposableEffect(Unit) { onDispose { onSearchFieldBounds(null) } }
    val results by remember(query, filter, articles) {
        derivedStateOf {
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
    }
    Column(
        Modifier.fillMaxSize().imePadding().padding(top = statusBarInset).padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(48.dp))
        Column(Modifier.padding(top = 28.dp, bottom = 20.dp)) {
            Text("Buscar", style = MaterialTheme.typography.headlineLarge, color = FolioPalette.Ink)
            Text("Encontre algo que vale reler", style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.fillMaxWidth().height(56.dp).onGloballyPositioned { onSearchFieldBounds(it.boundsInRoot()) })
        FilterRow(
            labels = SearchFilter.entries.map { it.label },
            selectedIndex = SearchFilter.entries.indexOf(filter),
            onSelect = { onFilter(SearchFilter.entries[it]) },
            compact = compact,
            modifier = Modifier.padding(top = 20.dp, bottom = 22.dp),
        )
        Text(
            if (query.isBlank()) "Artigos disponíveis" else "${results.size} ${if (results.size == 1) "resultado" else "resultados"}",
            style = MaterialTheme.typography.labelMedium,
            color = FolioPalette.Secondary,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        AnimatedContent(
            targetState = results,
            transitionSpec = {
                fadeIn(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)) togetherWith
                    fadeOut(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy))
            },
            label = "search-results-transition",
        ) { visibleResults ->
            if (visibleResults.isEmpty()) {
                EmptyState("Nada encontrado", "Tente outro título, site ou assunto.", Modifier.padding(top = 28.dp))
            } else {
                LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 120.dp), modifier = Modifier.fillMaxWidth()) {
                    items(visibleResults, key = { it.id }) { item ->
                        ArticleRow(item, onClick = { onOpenArticle(item) }, modifier = Modifier.animateItem(), repository = repository, onPreviewReady = onPreviewReady, onArchive = { onArchiveArticle(item) }, onDelete = { onDeleteArticle(item) })
                    }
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
    onTypographyChange: (Boolean, Int, ReaderLineSpacing) -> Unit,
    onTypographySheetChange: (Boolean) -> Unit = {},
    onBack: () -> Unit = {},
    onToggleRead: () -> Unit = {},
    onMenu: () -> Unit = {},
    onDismissMenu: () -> Unit = {},
    onFavorite: () -> Unit,
    onArchiveToggle: () -> Unit,
    onProgress: (Float) -> Unit,
    onReaderControlsVisibilityChange: (Boolean) -> Unit = {},
    onReadToEnd: () -> Unit,
    onSelectProcessor: (String) -> Unit,
    onSelectMarkdownRenderer: (MarkdownRenderer) -> Unit,
    onReprocess: () -> Unit,
    onUseAsPrimary: () -> Unit,
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val scrollState = rememberScrollState()
    val initialResumePercent = remember(article.id) { progress.coerceIn(0f, 100f) }
    var restoredArticleId by rememberSaveable { mutableStateOf<String?>(null) }
    val contentMarkdown = articleDetails?.results?.firstOrNull { it.processorId == selectedProcessorId }?.markdown
        ?.takeIf(String::isNotBlank)
        ?: article.saved?.primaryMarkdown.orEmpty()
    val cleanedMarkdown = remember(contentMarkdown, article.title, article.saved?.author) {
        stripRedundantArticleLead(
            markdown = contentMarkdown,
            articleTitle = article.title,
            articleAuthor = article.saved?.author,
        )
    }
    val readerReservePx = with(LocalDensity.current) { 56.dp.roundToPx() }
    val controlsDirectionThresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val readProgress by remember(article.id, cleanedMarkdown, readerReservePx) {
        derivedStateOf {
            val articleScrollRange = (scrollState.maxValue - readerReservePx).coerceAtLeast(0)
            if (articleScrollRange == 0) progress.coerceIn(0f, 100f)
            else ((scrollState.value - readerReservePx).coerceAtLeast(0).toFloat() / articleScrollRange * 100f)
                .coerceIn(0f, 100f)
        }
    }
    LaunchedEffect(article.id, cleanedMarkdown) {
        if (restoredArticleId == article.id || initialResumePercent <= 0f || initialResumePercent >= 100f || cleanedMarkdown.isBlank()) return@LaunchedEffect
        snapshotFlow { scrollState.maxValue to cleanedMarkdown.isNotBlank() }
            .first { (maxValue, validContent) -> maxValue != Int.MAX_VALUE && validContent }
        val maxValue = scrollState.maxValue
        val articleScrollRange = (maxValue - readerReservePx).coerceAtLeast(0)
        val target = readerReservePx + (initialResumePercent / 100f * articleScrollRange).roundToInt()
        scrollState.scrollTo(target.coerceIn(0, maxValue))
        restoredArticleId = article.id
    }
    val onControlsVisibilityChange by rememberUpdatedState(onReaderControlsVisibilityChange)
    val readerControlsScroll = remember(article.id, scrollState, readerReservePx, controlsDirectionThresholdPx) {
        object : NestedScrollConnection {
            private var direction = 0
            private var distance = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || consumed.y == 0f) return Offset.Zero
                if (scrollState.value == 0 || scrollState.maxValue <= readerReservePx) {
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
    LaunchedEffect(readProgress, restoredArticleId, scrollState.maxValue) {
        if (scrollState.maxValue != Int.MAX_VALUE && (initialResumePercent <= 0f || initialResumePercent >= 100f || restoredArticleId == article.id)) {
            onProgress(readProgress)
        }
    }
    LaunchedEffect(article.id, cleanedMarkdown) {
        if (isInspection || article.saved == null || cleanedMarkdown.isBlank()) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        androidx.compose.runtime.snapshotFlow { readProgress }.first { it >= 100f }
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

    Column(Modifier.fillMaxSize().background(FolioPalette.Canvas).padding(top = statusBarInset)) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).nestedScroll(readerControlsScroll).verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(56.dp))
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 8.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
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
                            fontFamily = FontFamily.Serif,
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

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(36.dp).height(2.dp).background(FolioPalette.Olive))
                        HorizontalDivider(Modifier.weight(1f), color = FolioPalette.Border)
                    }
                }
                MarkdownArticle(
                    markdown = cleanedMarkdown,
                    articleId = article.saved?.id,
                    renderer = MarkdownRenderer.fromStoredValue(selectedMarkdownRenderer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 8.dp, bottom = 108.dp),
                    useSerif = useSerif,
                    fontSizeSp = fontSizeSp,
                    lineSpacing = lineSpacing,
                )
            }
        }
    }

    if (showTypographySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onTypographySheetChange(false) },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            scrimColor = Color.Black.copy(alpha = 0.32f),
            containerColor = FolioPalette.Surface.copy(alpha = if (LocalReduceTransparency.current) 1f else 0.94f),
            contentColor = FolioPalette.Ink,
            dragHandle = {
                Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent))))
                    Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(FolioPalette.Border))
                }
            },
        ) {
            ReaderTypographySheetContent(
                useSerif = useSerif,
                fontSizeSp = fontSizeSp,
                lineSpacing = lineSpacing,
                onTypographyChange = onTypographyChange,
            )
        }
    }
}

@Composable
private fun ReaderTopActions(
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
        ReaderGlassAction(label = "Voltar", useRealGlass = useRealGlass, refractionPercent = refractionPercent, readabilityPercent = readabilityPercent, onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = FolioPalette.Ink)
        }
        Spacer(Modifier.weight(1f))
        ReaderGlassAction("Tipografia da leitura", showTypographySheet, useRealGlass, refractionPercent, readabilityPercent, onTypography) {
            Text("Aa", color = FolioPalette.Ink)
        }
        ReaderGlassAction(if (isRead) "Marcar como n\u00e3o lido" else "Marcar como lido", isRead, useRealGlass, refractionPercent, readabilityPercent, onToggleRead) {
            Icon(Icons.Outlined.CheckCircle, null, tint = FolioPalette.Ink)
        }
        var articleMenuAnchor by remember { mutableStateOf(Rect.Zero) }
        Box(Modifier.onGloballyPositioned { articleMenuAnchor = it.boundsInWindow() }) {
            ReaderGlassAction("Mais op\u00e7\u00f5es", showArticleMenu, useRealGlass, refractionPercent, readabilityPercent, onMenu) {
                Icon(Icons.Outlined.MoreHoriz, null, tint = FolioPalette.Ink)
            }
            if (showArticleMenu && articleMenuAnchor != Rect.Zero) {
                val menuItems = buildList<GlassMenuItem> {
                    if (isLinkArticle && savedUrl != null) {
                        add(GlassMenuItem("Abrir no navegador", Icons.AutoMirrored.Outlined.OpenInNew) { onDismissMenu(); openExternalUrl(context, savedUrl) })
                        add(GlassMenuItem("Compartilhar link", Icons.Outlined.Share) { onDismissMenu(); shareArticleLink(context, article.title, savedUrl) })
                    }
                    if (article.saved != null) add(GlassMenuItem(if (article.archivedAt != null) "Restaurar artigo" else "Arquivar artigo",
                        if (article.archivedAt != null) Icons.Outlined.Restore else Icons.Outlined.Archive) { onDismissMenu(); onArchiveToggle() })
                    if (isLinkArticle) {
                        ProcessorId.entries.forEach { processor ->
                            val result = articleDetails?.results?.firstOrNull { it.processorId == processor.storedValue }
                            val status = when {
                                processingProcessor == processor.storedValue -> "Processando…"
                                !result?.lastError.isNullOrBlank() -> "Erro"
                                articleDetails?.article?.primaryProcessor == processor.storedValue -> "Principal"
                                else -> result?.processorVersion.orEmpty()
                            }
                            if (processingProcessor == null) add(GlassMenuItem(processor.displayName + if (status.isNotBlank()) " · $status" else "",
                                if (processor.storedValue == selectedProcessorId) Icons.Outlined.Check else null, section = "EXTRAÇÃO AVANÇADA") {
                                onSelectProcessor(processor.storedValue); onDismissMenu()
                            })
                        }
                        val selectedResult = articleDetails?.results?.firstOrNull { it.processorId == selectedProcessorId }
                        if (processingProcessor == null) add(GlassMenuItem("Reprocessar conteúdo", Icons.Outlined.Refresh, section = "EXTRAÇÃO AVANÇADA") { onReprocess(); onDismissMenu() })
                        if (!selectedResult?.markdown.isNullOrBlank() && articleDetails?.article?.primaryProcessor != selectedProcessorId) {
                            add(GlassMenuItem("Usar resultado como principal", Icons.Outlined.CheckCircle, section = "EXTRAÇÃO AVANÇADA") { onUseAsPrimary(); onDismissMenu() })
                        }
                        (processingError ?: selectedResult?.lastError)?.let { message ->
                            add(GlassMenuItem(message, section = "ERRO") { onDismissMenu() })
                        }
                    }
                    MarkdownRenderer.entries.forEach { renderer ->
                        add(GlassMenuItem(renderer.label, if (renderer.storedValue == selectedMarkdownRenderer) Icons.Outlined.Check else null, section = "RENDERIZAÇÃO") {
                            onSelectMarkdownRenderer(renderer); onDismissMenu()
                        })
                    }
                    add(GlassMenuItem(if (favorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder) { onFavorite(); onDismissMenu() })
                }
                GlassMenu(articleMenuAnchor, onDismissMenu, menuItems)
            }

        }
    }
}

@Composable
private fun ReaderTypographySheetContent(
    useSerif: Boolean,
    fontSizeSp: Int,
    lineSpacing: ReaderLineSpacing,
    onTypographyChange: (Boolean, Int, ReaderLineSpacing) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tipografia da leitura",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                color = FolioPalette.Ink,
            )
            TextButton(
                onClick = { onTypographyChange(true, 17, ReaderLineSpacing.Comfortable) },
                modifier = Modifier.heightIn(min = 36.dp),
            ) {
                Text("Redefinir", style = MaterialTheme.typography.labelMedium, color = FolioPalette.Olive)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple("Editorial (Serifa)", true, FontFamily.Serif),
                Triple("Moderna (Sem serifa)", false, FontFamily.SansSerif),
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
            Surface(
                onClick = { onTypographyChange(useSerif, (fontSizeSp - 1).coerceAtLeast(14), lineSpacing) },
                enabled = fontSizeSp > 14,
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = "Diminuir tamanho do texto" },
                shape = CircleShape,
                color = FolioPalette.Canvas,
                border = BorderStroke(1.dp, FolioPalette.Border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("A-", style = MaterialTheme.typography.labelLarge, color = FolioPalette.Ink)
                }
            }
            Slider(
                value = fontSizeSp.toFloat(),
                onValueChange = { onTypographyChange(useSerif, it.roundToInt().coerceIn(14, 22), lineSpacing) },
                valueRange = 14f..22f,
                steps = 7,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = FolioPalette.Olive,
                    activeTrackColor = FolioPalette.Olive,
                    inactiveTrackColor = FolioPalette.OliveSoft,
                ),
            )
            Surface(
                onClick = { onTypographyChange(useSerif, (fontSizeSp + 1).coerceAtMost(22), lineSpacing) },
                enabled = fontSizeSp < 22,
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = "Aumentar tamanho do texto" },
                shape = CircleShape,
                color = FolioPalette.Canvas,
                border = BorderStroke(1.dp, FolioPalette.Border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("A+", style = MaterialTheme.typography.labelLarge, color = FolioPalette.Ink)
                }
            }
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
        Text("Folio", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, fontSize = 23.sp, lineHeight = 30.sp, color = FolioPalette.Ink, letterSpacing = (-0.5).sp)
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
                        fontFamily = FontFamily.Serif,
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
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        border = null,
    ) {
        FloatingGlassContainer(useHaze = useHaze && refractionPercent > 0, darkTheme = isSystemInDarkTheme(), refractionPercent = refractionPercent, readabilityPercent = readabilityPercent, shape = RoundedCornerShape(14.dp), veilAlphaOverride = 0.92f) {
        Row(Modifier.fillMaxSize().background(FolioPalette.GlassVeilDense.copy(alpha = 0.92f), RoundedCornerShape(14.dp)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchGlyph(Modifier.size(20.dp), FolioPalette.Secondary)
            if (onClick != null) {
                Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Tertiary, modifier = Modifier.padding(start = 12.dp))
            } else {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f).padding(start = 12.dp).then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = FolioPalette.Ink),
                    singleLine = true,
                    cursorBrush = SolidColor(FolioPalette.Olive),
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(); keyboard?.hide(); focusManager.clearFocus() }),
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Tertiary)
                            inner()
                        }
                    },
                )
                if (value.isNotEmpty()) {
            TextButton(onClick = { onValueChange("") }, modifier = Modifier.heightIn(min = 44.dp).semantics { contentDescription = "Limpar busca" }) { Text("Limpar") }
                }
            }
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
@Suppress("UNUSED_PARAMETER")
private fun FilterRow(labels: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            FolioChoice(selected = selected, onClick = { onSelect(index) }, modifier = Modifier.height(48.dp)) {
                Box(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                    Text(label, style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                        color = if (selected) FolioPalette.Ink else FolioPalette.Secondary, maxLines = 1)
                }
            }
        }
    }
}
@Composable
private fun ContinueReadingPanel(article: Article, progressFraction: Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = "Continuar lendo ${article.title}" },
        color = Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.5.dp, FolioPalette.Border),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(FolioPalette.Clay))
                Text("Continuar leitura", style = MaterialTheme.typography.labelMedium, color = FolioPalette.Secondary, modifier = Modifier.padding(start = 7.dp))
            }
            Text(article.title, style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = FolioPalette.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp))
            Text("${article.source}  ·  ${article.minutes} min de leitura", style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary, modifier = Modifier.padding(top = 7.dp, bottom = 16.dp))
            ProgressBar(progressFraction, trackColor = FolioPalette.Border.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun ContinueReadingOverlay(
    article: Article,
    progressFraction: Float,
    bounds: Rect,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().clipToBounds()) {
        FolioGlassSurface(
            modifier = Modifier
                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                .width(with(density) { bounds.width.toDp() })
                .height(with(density) { bounds.height.toDp() }),
            shape = RoundedCornerShape(18.dp),
        ) {
            ContinueReadingPanel(article, progressFraction, onClick, Modifier.fillMaxSize())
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
                ArticleRowContent(article, onClick, Modifier.fillMaxWidth().background(FolioPalette.Canvas))
            },
        )
    } else {
        ArticleRowContent(article, onClick, modifier)
    }
}

@Composable
private fun ArticleRowContent(article: Article, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(bottom = 12.dp)
            .semantics { contentDescription = "Abrir artigo ${article.title}" },
        onClick = onClick,
        color = FolioPalette.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, FolioPalette.Border),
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
                            fontFamily = FontFamily.Serif,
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(FolioPalette.Muted)
                            .border(1.dp, FolioPalette.Border, RoundedCornerShape(12.dp)),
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
                }
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun FloatingGlassContainer(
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
    level: GlassLevel = GlassLevel.Real,
    content: @Composable () -> Unit,
) {
    val optical = useHaze && !LocalReduceTransparency.current && !LocalInspectionMode.current && level == GlassLevel.Real
    FolioGlassSurface(
        modifier = modifier,
        optical = optical,
        style = GlassStyle.Crystal.copy(blur = 0.3f + 2.1f * readabilityPercent / 100f, refractionAmount = 1.6f * refractionPercent / 100f, refractionHeight = if (refractionPercent == 0) 0f else 1.5f),
        shape = shape as? RoundedCornerShape ?: RoundedCornerShape(50),
    ) {
        Box(Modifier.fillMaxSize().clip(shape).then(border?.let { Modifier.border(it, shape) } ?: Modifier),
            propagateMinConstraints = true) { content() }
    }
}

@Composable
private fun ReadingProgressIndicator(
    progress: Float,
    articleMinutes: Int,
    bottomInset: Dp,
    useHaze: Boolean = true,
    darkTheme: Boolean = false,
    refractionPercent: Int = 35,
    readabilityPercent: Int = 72,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 100f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "reading-progress",
    )
    val remainingMinutes = (articleMinutes * (100f - animatedProgress) / 100f).roundToInt().coerceAtLeast(0)
    val remainingLabel = when {
        animatedProgress >= 99.5f -> "Concluído"
        remainingMinutes == 0 -> "Menos de 1 min"
        else -> "$remainingMinutes min restantes"
    }
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .padding(bottom = maxOf(bottomInset, 12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        FloatingGlassContainer(
            useHaze = useHaze,
            darkTheme = darkTheme,
            refractionPercent = refractionPercent,
            readabilityPercent = readabilityPercent,
            modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp).height(48.dp),
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${animatedProgress.roundToInt()}% lido",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = FolioPalette.Ink,
                    maxLines = 1,
                )
                ProgressBar(
                    progress = animatedProgress / 100f,
                    modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                )
                Text(
                    text = remainingLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioPalette.Secondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ProgressBar(progress: Float, modifier: Modifier = Modifier, trackColor: Color = FolioPalette.Border) {
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(trackColor)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(4.dp).clip(CircleShape).background(FolioPalette.Olive))
    }
}

private val readerNavigationItems = listOf(
    ReaderNavigationItem(ReaderScreen.Library.name, "Biblioteca", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
    ReaderNavigationItem(ReaderScreen.Archive.name, "Arquivo", Icons.Outlined.Archive, Icons.Filled.Archive),
)

@Composable
private fun ReaderFloatingToolbar(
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
) {
    ReaderFloatingNavigationBar(
        items = readerNavigationItems,
        selectedId = when (selected) {
            ReaderScreen.Library, ReaderScreen.Archive -> selected.name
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
    )
}

@Preview(showBackground = true, widthDp = 412, name = "MainActivity - Biblioteca")
@Composable
private fun MainActivityPreview() {
    FolioTheme(darkTheme = true) {
        val sampleDate = java.time.LocalDate.of(2026, 12, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val novemberDate = java.time.LocalDate.of(2026, 11, 28).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val sampleArticles = listOf(
            Article(
                id = "preview-auto",
                title = "Retrospectiva do Spotify ganha cards físicos colecionáveis",
                source = "tecmundo.com.br · Bruno Andrade",
                detail = "",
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
                source = "waitbutwhy.com · Tim Urban",
                detail = "",
                minutes = 189,
                complete = true,
                saved = SavedArticle(
                    "preview-read", "https://waitbutwhy.com/a", "Neuralink and the Brain's Magical Future",
                    "Tim Urban", null, SourceKind.LINK, null, "", null, novemberDate, null, isRead = true,
                ),
                savedAt = novemberDate,
            ),
        )
        Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) {
            LibraryScreen(
                listState = rememberLazyListState(),
                articles = sampleArticles,
                repository = null,
                statusBarInset = 12.dp,
                onPreviewReady = {},
                query = "",
                onQueryChange = {},
                filter = ReadingFilter.All,
                sort = ArticleSort.Newest,
                onFilter = {},
                onSort = {},
                onOpenArticle = {},
                onArchiveArticle = {},
                onDeleteArticle = {},
            )
            CompactGlassHeader(
                compact = false,
                activeUnread = sampleArticles.count { !it.complete },
                onSettings = {},
                onAddLink = {},
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
            )
            ReaderFloatingToolbar(
                selected = ReaderScreen.Library,
                bottomInset = 0.dp,
                onSelect = {},
                compact = false,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 160, name = "Navegação dividida compacta")
@Composable
private fun CompactNavigationPreview() {
    FolioTheme(darkTheme = true) {
        Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) {
            ReaderFloatingToolbar(
                selected = ReaderScreen.Library,
                bottomInset = 0.dp,
                onSelect = {},

                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 160, name = "Dock com busca expandida")
@Composable
private fun SplitDockSearchExpandedPreview() {
    FolioTheme(darkTheme = true) {
        Box(Modifier.fillMaxSize().background(FolioPalette.Canvas)) {
            ReaderFloatingToolbar(
                selected = ReaderScreen.Library,
                bottomInset = 0.dp,
                onSelect = {},
                compact = false,
                query = "arquitetura",
                searchExpanded = true,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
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
                selectedMarkdownRenderer = MarkdownRenderer.ENRICHED.storedValue,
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
                selectedMarkdownRenderer = MarkdownRenderer.ENRICHED.storedValue,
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

@Preview(showBackground = true, widthDp = 412, name = "Ajustes com controle Haze")
@Composable
private fun SettingsHazePreview() {
    FolioTheme(darkTheme = true) {
        SettingsScreen(
            themeChoice = AppThemeChoice.System,
            darkTheme = true,
            onThemeChoice = {},
            reduceTransparency = false,
            onReduceTransparencyChange = {},
            refractionPercent = 35,
            readabilityPercent = 72,
            onHazeSettingsChange = { _, _ -> },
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
            refractionPercent = 35,
            readabilityPercent = 72,
            onHazeSettingsChange = { _, _ -> },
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
            refractionPercent = 35,
            readabilityPercent = 72,
            onHazeSettingsChange = { _, _ -> },
            statusBarInset = 12.dp,
        )
    }
}

@Composable
private fun GlassLevelsSample(darkTheme: Boolean) {
    FolioTheme(darkTheme = darkTheme) {
        Column(
            modifier = Modifier
                .background(FolioPalette.Canvas)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Níveis de vidro", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
            GlassLevelRow("L1 · Real (sem Haze / fallback)", GlassLevel.Real, darkTheme, reduceTransparency = false)
            GlassLevelRow("L2 · Translúcido (sem blur de backdrop)", GlassLevel.Translucent, darkTheme, reduceTransparency = false)
            GlassLevelRow("L1 · Reduzir transparência", GlassLevel.Real, darkTheme, reduceTransparency = true)
        }
    }
}

@Composable
private fun GlassLevelRow(label: String, level: GlassLevel, darkTheme: Boolean, reduceTransparency: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = FolioPalette.Secondary)
        CompositionLocalProvider(LocalReduceTransparency provides reduceTransparency) {
            FloatingGlassContainer(
                useHaze = false,
                darkTheme = darkTheme,
                refractionPercent = 35,
                readabilityPercent = 72,
                level = level,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(72.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Vidro líquido", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, name = "Níveis de vidro (Claro)")
@Composable
private fun GlassLevelsLightPreview() = GlassLevelsSample(darkTheme = false)

@Preview(showBackground = true, widthDp = 412, name = "Níveis de vidro (Escuro)")
@Composable
private fun GlassLevelsDarkPreview() = GlassLevelsSample(darkTheme = true)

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
    level: GlassLevel = GlassLevel.Real,
) {
    FloatingGlassContainer(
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
            GlassAction(label = "Desfazer", onClick = onUndo, contentDescription = "Desfazer ação")
            GlassDismissAction(onDismiss = onDismiss)
        }
    }
}

/** 48dp dismiss button with the same 2dp Olive focus ring as [GlassAction]. */
@Composable
private fun GlassDismissAction(onDismiss: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(role = Role.Button, onClick = onDismiss)
            .then(if (focused) Modifier.border(2.dp, FolioPalette.Olive, RoundedCornerShape(12.dp)) else Modifier)
            .semantics { contentDescription = "Dispensar aviso" },
        contentAlignment = Alignment.Center,
    ) {
        Text("×", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Secondary)
    }
}

/** Text action with a visible 2dp Olive focus ring, sized for touch (>= 48dp). */
@Composable
private fun GlassAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (focused) Modifier.border(2.dp, FolioPalette.Olive, RoundedCornerShape(12.dp)) else Modifier)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = FolioPalette.Olive, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Glass snackbar content. The host lives inside the Scaffold content (Haze's sampled layer),
 * so it uses the dense L2 tint instead of sampling its own backdrop.
 */
@Composable
private fun GlassSnackbar(
    data: SnackbarData,
    useHaze: Boolean,
    darkTheme: Boolean,
    refractionPercent: Int,
    readabilityPercent: Int,
    modifier: Modifier = Modifier,
) {
    FloatingGlassContainer(
        useHaze = useHaze,
        darkTheme = darkTheme,
        refractionPercent = refractionPercent,
        readabilityPercent = readabilityPercent,
        level = GlassLevel.Translucent,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                color = FolioPalette.Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            data.visuals.actionLabel?.let { label ->
                GlassAction(label = label, onClick = { data.performAction() })
            }
            if (data.visuals.withDismissAction) {
                GlassDismissAction(onDismiss = { data.dismiss() })
            }
        }
    }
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
                level = GlassLevel.Translucent,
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
            GlassSnackbar(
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
    refractionPercent: Int,
    readabilityPercent: Int,
    onHazeSettingsChange: (Int, Int) -> Unit,
    statusBarInset: Dp,
    syncRepository: ArticleRepository? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FolioPalette.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(top = statusBarInset + 16.dp, bottom = 132.dp)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Folio",
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Medium,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.6).sp,
            color = FolioPalette.Ink,
        )
        Text(
            text = "Ajustes",
            style = MaterialTheme.typography.headlineLarge,
            color = FolioPalette.Ink,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
        )

        if (syncRepository != null) com.felipeserver.nous_readitlater.sync.DriveSyncSettings(syncRepository)
        FolioSettingsCard {
            Column {
                Text(
                    text = "Aparência",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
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

        FolioSettingsCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Reduzir transparência", style = MaterialTheme.typography.titleMedium, color = FolioPalette.Ink)
                    Text("Deixa o vidro opaco, sem desfoque nem refração do fundo.", style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                }
                GlassToggle(reduceTransparency, onReduceTransparencyChange,
                    modifier = Modifier.semantics { contentDescription = "Reduzir transparência do vidro" },
                    accent = FolioPalette.Olive)
            }
        }

        FolioSettingsCard {
            Column {
                Text(
                    text = "Vidro da navegação",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                    color = FolioPalette.Ink,
                )
                Text(
                    text = "Ajuste a refração e a legibilidade do vidro sobre os cards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioPalette.Secondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                )

                val presets = listOf(
                    Triple("Sutil", 12, 90),
                    Triple("Equilibrado", 35, 72),
                    Triple("Intenso", 85, 20),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (presetLabel, presetRefraction, presetReadability) ->
                        val isPresetActive = kotlin.math.abs(refractionPercent - presetRefraction) <= 3 &&
                            kotlin.math.abs(readabilityPercent - presetReadability) <= 3
                        FolioChoice(
                            selected = isPresetActive,
                            onClick = { onHazeSettingsChange(presetRefraction, presetReadability) },
                            modifier = Modifier.weight(1f).heightIn(min = 40.dp),

                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = presetLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isPresetActive) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isPresetActive) FolioPalette.Ink else FolioPalette.Secondary,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Refração do vidro", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
                    Text("$refractionPercent%", style = MaterialTheme.typography.labelLarge, color = FolioPalette.Olive)
                }
                GlassSlider(
                    value = refractionPercent.toFloat(),
                    onChange = { onHazeSettingsChange(it.roundToInt(), readabilityPercent) },
                    range = 0f..100f,
                    accent = FolioPalette.Olive,
                )
                Text(
                    text = "Controla a curvatura óptica nas bordas (0% desativa a lente).",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioPalette.Tertiary,
                )

                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Legibilidade e fosqueamento", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
                    Text("$readabilityPercent%", style = MaterialTheme.typography.labelLarge, color = FolioPalette.Olive)
                }
                GlassSlider(
                    value = readabilityPercent.toFloat(),
                    onChange = { onHazeSettingsChange(refractionPercent, it.roundToInt()) },
                    range = 0f..100f,
                    accent = FolioPalette.Olive,
                )
                Text(
                    text = "Aumenta o desfoque (frost) e a opacidade para manter ícones e textos nítidos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioPalette.Tertiary,
                )

                Spacer(Modifier.height(16.dp))
                HazeLivePreviewCard(refractionPercent, readabilityPercent)
            }
        }
    }
}

@Composable
private fun HazeLivePreviewCard(
    refractionPercent: Int,
    readabilityPercent: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Pré-visualização ao vivo", style = MaterialTheme.typography.titleSmall, color = FolioPalette.Ink)
            Text("Refração $refractionPercent% · Legib. $readabilityPercent%", style = MaterialTheme.typography.labelSmall, color = FolioPalette.Secondary)
        }
        FolioScene(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(FolioPalette.Canvas)
                .border(1.dp, FolioPalette.Border, RoundedCornerShape(18.dp)),
            background = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 124.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Solar storms, ice cores and nuns' teeth",
                            fontFamily = FontFamily.Serif,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            color = FolioPalette.Ink,
                            maxLines = 2,
                        )
                        Text(
                            text = "theguardian.com · Jacob Mikanowski · 24 min",
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioPalette.Secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FolioPalette.Clay),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("2024", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            },
            content = {
                ReaderFloatingToolbar(
                    selected = ReaderScreen.Library,
                    bottomInset = 0.dp,
                    onSelect = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            },
        )
    }
}

@Composable
private fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 24.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = FolioPalette.Ink)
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
