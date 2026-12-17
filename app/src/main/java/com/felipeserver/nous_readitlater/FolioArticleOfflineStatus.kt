package com.felipeserver.nous_readitlater

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.felipeserver.nous_readitlater.data.ArticleDatabase
import com.felipeserver.nous_readitlater.sync.OfflineImageAvailability
import com.felipeserver.nous_readitlater.sync.SyncMediaStore
import com.felipeserver.nous_readitlater.sync.inspectOfflineImages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest

/** Only the open reader observes media. No per-library-row parsing or disk scans. */
@Composable
internal fun FolioArticleOfflineStatus(articleId: String, markdown: String) {
    val context = LocalContext.current
    val app = context.applicationContext
    val owner = context as? LifecycleOwner
    key(articleId, markdown) {
        val availability by produceState<OfflineImageAvailability?>(null, app, owner) {
            suspend fun observe() {
                val database = ArticleDatabase.get(app)
                val articleUrl = database.articleDao().getArticle(articleId)?.url
                val dao = database.offlineMediaDao()
                val store = SyncMediaStore(app)
                dao.observeJob(articleId).collectLatest { job ->
                    value = try {
                        inspectOfflineImages(
                            store, articleId, markdown, job?.status == "pending", baseUrl = articleUrl,
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null // A failed inspection is not a verified count.
                    }
                }
            }
            if (owner == null) observe()
            else owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { observe() }
        }
        availability?.let { FolioOfflineImageLabel(it) }
    }
}

@Composable
internal fun FolioOfflineImageLabel(availability: OfflineImageAvailability) {
    if (availability.eligible <= 0) return
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            "${availability.present} de ${availability.eligible} imagens elegíveis offline",
            style = MaterialTheme.typography.labelSmall,
            color = if (availability.present == availability.eligible) FolioPalette.Olive else FolioPalette.Secondary,
        )
        if (availability.pending && availability.present < availability.eligible) {
            Text("Recuperação de imagens na fila", style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
        }
    }
}

@Preview(name = "Imagens no leitor", widthDp = 393, heightDp = 150)
@Composable
private fun FolioOfflineImageLabelPreview() {
    FolioTheme(darkTheme = false, reduceMotion = true, reduceTransparency = true) {
        Column(Modifier.fillMaxSize().background(FolioPalette.Canvas).padding(24.dp)) {
            FolioOfflineImageLabel(OfflineImageAvailability(6, 3, true))
            FolioOfflineImageLabel(OfflineImageAvailability(6, 6, false))
        }
    }
}
