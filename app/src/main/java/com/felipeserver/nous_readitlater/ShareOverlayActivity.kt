package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.felipeserver.nous_readitlater.data.SharedInputParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val MAX_SHARED_TEXT_CHARS = 1_000_000

private sealed interface ShareCaptureState {
    data object Saving : ShareCaptureState
    data object Saved : ShareCaptureState
    data class Failed(val message: String, val canRetry: Boolean = true) : ShareCaptureState
}

private class ShareCaptureViewModel(
    private val repository: com.felipeserver.nous_readitlater.data.ArticleRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<ShareCaptureState>(ShareCaptureState.Saving)
    val state = _state.asStateFlow()
    private var sharedText: String? = null
    private var started = false

    fun start(raw: String?) {
        val text = raw?.takeIf { it.length <= MAX_SHARED_TEXT_CHARS && SharedInputParser.parse(it) != null }
        if (text == null) {
            _state.value = ShareCaptureState.Failed("Não foi possível ler o link compartilhado.", canRetry = false)
            return
        }
        if (started && sharedText == text) return
        sharedText = text
        started = true
        save(text)
    }

    fun retry() {
        sharedText?.let(::save)
    }

    private fun save(text: String) {
        _state.value = ShareCaptureState.Saving
        viewModelScope.launch {
            try {
                repository.captureSharedContent(text)
                _state.value = ShareCaptureState.Saved
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = ShareCaptureState.Failed(
                    exception.message?.takeIf(String::isNotBlank) ?: "Confira sua conexão e tente novamente.",
                )
            }
        }
    }
}

class ShareOverlayActivity : ComponentActivity() {
    private lateinit var captureModel: ShareCaptureViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ShareCaptureViewModel((application as ReaderApplication).articleRepository) as T
        })[ShareCaptureViewModel::class.java]
        captureModel.start(readSharedText(intent))
        setContent {
            val dark = when (getSharedPreferences("nous_preferences", MODE_PRIVATE).getString("theme", "system")) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            FolioTheme(darkTheme = dark, glass = FolioGlassStyle.copy(contour = readFolioContour(this@ShareOverlayActivity)),
                performance = readFolioPerformance(this@ShareOverlayActivity), performanceWindow = window) {
                val reduceTransparency = getSharedPreferences("nous_preferences", MODE_PRIVATE)
                    .getBoolean("glass_reduce_transparency", false)
                val state by captureModel.state.collectAsState()
                CompositionLocalProvider(LocalReduceTransparency provides reduceTransparency) {
                    ShareOverlayContent(state, dark, captureModel::retry, ::finish)
                }
                LaunchedEffect(state) {
                    if (state == ShareCaptureState.Saved) {
                        kotlinx.coroutines.delay(1_200)
                        finish()
                    }
                }
            }
        }
    }

    private fun readSharedText(source: Intent): String? =
        source.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            ?: source.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
}

@Composable
private fun ShareOverlayContent(
    state: ShareCaptureState,
    darkTheme: Boolean,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        FloatingGlassContainer(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            shape = RoundedCornerShape(20.dp),
            level = GlassLevel.Translucent,
            useHaze = false,
            darkTheme = darkTheme,
            refractionPercent = 0,
            readabilityPercent = 100,
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                ) {
                    when (state) {
                        ShareCaptureState.Saving -> GlassLoader(size = 32.dp, color = FolioPalette.Olive, label = "Salvando artigo")
                        ShareCaptureState.Saved -> Text("✓", color = FolioPalette.Olive, style = MaterialTheme.typography.headlineSmall)
                        is ShareCaptureState.Failed -> Text("!", color = FolioPalette.Clay, style = MaterialTheme.typography.headlineSmall)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            text = when (state) {
                                ShareCaptureState.Saving -> "Salvando artigo"
                                ShareCaptureState.Saved -> "Artigo salvo"
                                is ShareCaptureState.Failed -> "Não foi possível salvar"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (state) {
                                ShareCaptureState.Saving -> "Capturando e preparando para leitura offline"
                                ShareCaptureState.Saved -> "Disponível no Folio para ler mais tarde."
                                is ShareCaptureState.Failed -> state.message
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                if (state is ShareCaptureState.Failed) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        GlassTextAction("Fechar", onClose, accent = FolioPalette.Olive)
                        if (state.canRetry) {
                            FolioPrimaryAction(onClick = onRetry) { Text("Tentar novamente") }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Captura compartilhada — tentar novamente",
    widthDp = 360,
    heightDp = 480,
)
@Composable
private fun ShareOverlayRetryPreview() {
    FolioTheme(darkTheme = false) {
        ShareOverlayContent(
            state = ShareCaptureState.Failed("Confira a conexão e tente novamente."),
            darkTheme = false,
            onRetry = {},
            onClose = {},
        )
    }
}
