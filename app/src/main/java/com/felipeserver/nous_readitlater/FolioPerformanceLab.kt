package com.felipeserver.nous_readitlater

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.GlassExperiments
import com.nous.designsystem.performance.PerformanceLab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val LocalPerformanceLab = staticCompositionLocalOf<PerformanceLab?> { null }

@Composable
internal fun FolioPerformanceLabCard(dark: Boolean, opaque: Boolean) {
    val lab = LocalPerformanceLab.current ?: return
    val context = LocalContext.current
    val profile = LocalFolioPerformance.current.name
    val scope = rememberCoroutineScope()
    var trace by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            exporting = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        checkNotNull(context.contentResolver.openOutputStream(uri)).use { lab.export(it) }
                    }
                    message = "Diagnóstico salvo. Envie o ZIP pelo chat."
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    message = "Não foi possível exportar o diagnóstico."
                } finally { exporting = false }
            }
        }
    }
    PerformanceLabControls(
        recording = lab.recording,
        ready = lab.ready,
        status = lab.traceStatus,
        experiments = lab.experiments,
        trace = trace,
        busy = exporting,
        message = message,
        onExperiments = lab::configure,
        onTrace = { trace = it },
        onStart = { message = null; lab.start(trace, profile, opaque, if (dark) "dark" else "light") },
        onStop = lab::stop,
        onExport = { export.launch("NOUS-performance-" + System.currentTimeMillis() + ".zip") },
    )
}

@Composable
internal fun PerformanceLabControls(
    recording: Boolean, ready: Boolean, status: String, experiments: GlassExperiments,
    trace: Boolean, busy: Boolean, message: String?,
    onExperiments: (GlassExperiments) -> Unit, onTrace: (Boolean) -> Unit,
    onStart: () -> Unit, onStop: () -> Unit, onExport: () -> Unit,
) {
    FolioSettingsCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Performance Lab", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
            Text("Diagnóstico local de até 60 segundos. Inicie, volte para a leitura, role o mesmo artigo e retorne aos ajustes para exportar.",
                style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
            Text(if (recording) "Gravando • 60 s no máximo" else if (ready) "Sessão concluída" else "Desativado",
                color = FolioPalette.Ink)
            Text("Experimentos A/B — desligados por padrão", style = MaterialTheme.typography.labelMedium)
            val enabled = !recording && !busy
            LabToggle("Reutilizar backdrop principal", experiments.recordedStage, enabled) { onExperiments(experiments.copy(recordedStage = it)) }
            LabToggle("Cache de RenderEffects", experiments.effectCache, enabled) { onExperiments(experiments.copy(effectCache = it)) }
            LabToggle("Invalidações seletivas", experiments.selectiveInvalidation, enabled) { onExperiments(experiments.copy(selectiveInvalidation = it)) }
            LabToggle("Incluir trace Perfetto (Android 15+)", trace, enabled, onTrace)
            Text("O trace do sistema pode conter metadados do dispositivo e do aplicativo. Os CSV e JSON não incluem textos de artigos nem contas.",
                style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
            Text(status, style = MaterialTheme.typography.labelMedium)
            if (recording) FolioPrimaryAction(onStop, Modifier.fillMaxWidth()) { Text("Encerrar gravação") }
            else FolioPrimaryAction(onStart, Modifier.fillMaxWidth(), enabled = !busy && status != "Processando trace") { Text("Iniciar gravação") }
            if (ready && !recording) FolioSecondaryAction(onExport, Modifier.fillMaxWidth(),
                enabled = !busy && status != "Processando trace") { Text(if (busy) "Exportando…" else "Exportar diagnóstico") }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun LabToggle(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Ink)
        Switch(checked, onChange, enabled = enabled)
    }
}

@Preview(showBackground = true, widthDp = 393)
@Composable
private fun PerformanceLabPreview() {
    FolioTheme(darkTheme = false, reduceTransparency = true) {
        PerformanceLabControls(false, true, "Trace disponível", GlassExperiments(), true, false, null,
            {}, {}, {}, {}, {})
    }
}
