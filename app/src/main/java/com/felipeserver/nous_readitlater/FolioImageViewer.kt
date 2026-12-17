package com.felipeserver.nous_readitlater

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nous.designsystem.ui.glass.GlassCircle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.min

internal const val FOLIO_IMAGE_VIEWER_MAX_ZOOM = 6f

internal fun fittedImageViewerSize(intrinsic: Size, viewport: Size): Size {
    if (!intrinsic.width.isFinite() || !intrinsic.height.isFinite() ||
        !viewport.width.isFinite() || !viewport.height.isFinite() ||
        intrinsic.width <= 0f || intrinsic.height <= 0f ||
        viewport.width <= 0f || viewport.height <= 0f
    ) return Size.Zero

    val fit = min(viewport.width / intrinsic.width, viewport.height / intrinsic.height)
    if (!fit.isFinite() || fit <= 0f) return Size.Zero
    return Size(intrinsic.width * fit, intrinsic.height * fit)
}

internal fun nextImageViewerScale(current: Float, change: Float): Float =
    (current * change).coerceIn(1f, FOLIO_IMAGE_VIEWER_MAX_ZOOM)

internal fun clampImageViewerPan(
    offset: Offset,
    scale: Float,
    fittedImage: Size,
    viewport: Size,
): Offset {
    val boundedScale = scale.coerceIn(1f, FOLIO_IMAGE_VIEWER_MAX_ZOOM)
    val maxX = ((fittedImage.width * boundedScale - viewport.width) / 2f).coerceAtLeast(0f)
    val maxY = ((fittedImage.height * boundedScale - viewport.height) / 2f).coerceAtLeast(0f)
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

internal fun imageViewerOffsetForGesture(
    offset: Offset,
    currentScale: Float,
    nextScale: Float,
    centroid: Offset,
    panChange: Offset,
    fittedImage: Size,
    viewport: Size,
): Offset {
    val viewportCenter = Offset(viewport.width / 2f, viewport.height / 2f)
    val focalPoint = centroid - viewportCenter
    val scaleRatio = nextScale / currentScale.coerceAtLeast(1f)
    val anchoredOffset = focalPoint + (offset - focalPoint) * scaleRatio
    return clampImageViewerPan(anchoredOffset + panChange, nextScale, fittedImage, viewport)
}

@Composable
internal fun FolioImageViewer(imageUri: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val exporter = remember(context) { FolioImageExport(context) }
    val scope = rememberCoroutineScope()
    var exporting by remember(imageUri) { mutableStateOf(false) }
    var statusMessage by remember(imageUri) { mutableStateOf<String?>(null) }
    val painter = rememberAsyncImagePainter(model = imageUri)
    val painterState by painter.state.collectAsState()

    val onShare = {
        if (!exporting) {
            exporting = true
            statusMessage = null
            scope.launch {
                val shared = try {
                    exporter.prepareShare(imageUri)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                if (shared != null) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = shared.mimeType
                        putExtra(Intent.EXTRA_STREAM, shared.uri)
                        clipData = ClipData.newUri(context.contentResolver, "Imagem do Folio", shared.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        val chooser = Intent.createChooser(send, "Compartilhar imagem")
                        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(chooser)
                        statusMessage = "Compartilhamento aberto"
                    } catch (_: Exception) {
                        statusMessage = "Não foi possível compartilhar a imagem"
                    }
                } else if (imageUri.startsWith("https://", ignoreCase = true) ||
                    imageUri.startsWith("http://", ignoreCase = true)
                ) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, imageUri)
                    }
                    try {
                        val chooser = Intent.createChooser(send, "Compartilhar link da imagem")
                        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(chooser)
                        statusMessage = "Link da imagem compartilhado"
                    } catch (_: Exception) {
                        statusMessage = "Não foi possível compartilhar o link"
                    }
                } else {
                    statusMessage = "Imagem indisponível para compartilhamento"
                }
                exporting = false
            }
        }
    }
    val onSave = {
        if (!exporting) {
            exporting = true
            statusMessage = null
            scope.launch {
                val saved = try {
                    exporter.saveToGallery(imageUri)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                statusMessage = if (saved != null) {
                    "Imagem salva em Fotos/Folio"
                } else {
                    "Imagem não disponível para salvar"
                }
                exporting = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        FolioImageViewerSurface(
            painter = painter,
            loading = painterState is AsyncImagePainter.State.Empty || painterState is AsyncImagePainter.State.Loading,
            failed = painterState is AsyncImagePainter.State.Error,
            onDismiss = onDismiss,
            onShare = onShare,
            onSave = onSave,
            exporting = exporting,
            statusMessage = statusMessage,
            showActions = painterState is AsyncImagePainter.State.Success,
        )
    }
}

@Composable
internal fun FolioImageViewerSurface(
    painter: Painter,
    loading: Boolean,
    failed: Boolean,
    onDismiss: () -> Unit,
    onShare: (() -> Unit)? = null,
    onSave: (() -> Unit)? = null,
    exporting: Boolean = false,
    statusMessage: String? = null,
    showActions: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var scale by remember(painter) { mutableFloatStateOf(1f) }
    var offset by remember(painter) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember(painter) { mutableStateOf(IntSize.Zero) }
    val fittedImage = remember(painter.intrinsicSize, viewportSize) {
        fittedImageViewerSize(
            painter.intrinsicSize,
            Size(viewportSize.width.toFloat(), viewportSize.height.toFloat()),
        )
    }
    val transformState = rememberTransformableState { centroid, zoomChange, panChange, _ ->
        val nextScale = nextImageViewerScale(scale, zoomChange)
        offset = imageViewerOffsetForGesture(
            offset = offset,
            currentScale = scale,
            nextScale = nextScale,
            centroid = centroid,
            panChange = panChange,
            fittedImage = fittedImage,
            viewport = Size(viewportSize.width.toFloat(), viewportSize.height.toFloat()),
        )
        scale = nextScale
    }
    LaunchedEffect(fittedImage, scale) {
        offset = clampImageViewerPan(
            offset,
            scale,
            fittedImage,
            Size(viewportSize.width.toFloat(), viewportSize.height.toFloat()),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewportSize = it }
            .testTag("folio-image-viewer"),
    ) {
        Image(
            painter = painter,
            contentDescription = "Imagem ampliada. Use pinça para ampliar e arraste para explorar.",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .transformable(state = transformState)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )

        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center).testTag("folio-image-viewer-loading"),
                color = Color.White,
            )
        }
        if (failed) {
            Text(
                text = "Não foi possível abrir esta imagem.",
                modifier = Modifier.align(Alignment.Center).padding(24.dp).testTag("folio-image-viewer-error"),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Row(
            modifier = Modifier.align(Alignment.TopStart).systemBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCircle(
                onClick = onDismiss,
                size = 48.dp,
                label = "Fechar imagem",
                surface = Color(0xB32B3832),
            ) {
                androidx.compose.material3.Icon(Icons.Outlined.Close, null, tint = Color.White)
            }
        }
        if (showActions || scale > 1.01f) {
            Row(
                modifier = Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (exporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                } else {
                    if (showActions) {
                        onShare?.let { share ->
                            GlassCircle(
                                onClick = share,
                                size = 48.dp,
                                label = "Compartilhar imagem",
                                surface = Color(0xB32B3832),
                            ) {
                                androidx.compose.material3.Icon(Icons.Outlined.Share, null, tint = Color.White)
                            }
                        }
                        onSave?.let { save ->
                            GlassCircle(
                                onClick = save,
                                size = 48.dp,
                                label = "Salvar imagem",
                                surface = Color(0xB32B3832),
                            ) {
                                androidx.compose.material3.Icon(Icons.Outlined.Save, null, tint = Color.White)
                            }
                        }
                    }
                    if (scale > 1.01f) {
                        GlassCircle(
                            onClick = { scale = 1f; offset = Offset.Zero },
                            size = 48.dp,
                            label = "Redefinir zoom",
                            surface = Color(0xB32B3832),
                        ) {
                            androidx.compose.material3.Icon(Icons.Outlined.ZoomOutMap, null, tint = Color.White)
                        }
                    }
                }
            }
        }
        Text(
            text = statusMessage ?: if (scale > 1.01f) "${(scale * 100).toInt()}% · Arraste para explorar" else "Pinça para ampliar · Arraste para explorar",
            modifier = Modifier.align(Alignment.BottomCenter).systemBarsPadding().padding(horizontal = 20.dp, vertical = 18.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}


@Preview(name = "Folio image viewer", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun FolioImageViewerPreview() {
    FolioTheme(darkTheme = true, reduceTransparency = true, reduceMotion = true) {
        FolioImageViewerSurface(
            painter = ColorPainter(Color(0xFF354A43)),
            loading = false,
            failed = false,
            onDismiss = {},
            onShare = {},
            onSave = {},
        )
    }
}
