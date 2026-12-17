package com.felipeserver.nous_readitlater.sync

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.felipeserver.nous_readitlater.BuildConfig
import com.felipeserver.nous_readitlater.data.ArticleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@Composable
internal fun DriveSyncSettings(repository: ArticleRepository) {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(DriveSyncSession.read(app)) }
    var candidateId by rememberSaveable { mutableStateOf<String?>(null) }
    var candidateEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingConsent by rememberSaveable { mutableStateOf(false) }
    var pendingAttemptId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAccountEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExpectedActiveId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExpectedGeneration by rememberSaveable { mutableStateOf(-1L) }
    var busy by remember { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    var lastSuccess by remember { mutableStateOf(0L) }
    var pendingCount by remember { mutableStateOf(0) }
    var syncState by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableStateOf<DriveDownloadProgress?>(null) }
    val reduceMotion = remember(context) {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val needsConsent = syncState == "needs_consent"
    val configured = BuildConfig.NOUS_GOOGLE_WEB_CLIENT_ID.isNotBlank()
    val candidate = candidateId?.let { id -> candidateEmail?.let { DriveAccount(id, it) } }

    fun launchAction(stage: String = "drive", action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            notice = null
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: GetCredentialCancellationException) {
                notice = "Conexão cancelada."
            } catch (error: Exception) {
                notice = GoogleAuthDiagnostics.describe(stage, error)
            } finally {
                busy = false
            }
        }
    }

    fun pendingAttempt(): DriveConsentAttempt? {
        val id = pendingAttemptId ?: return null
        val accountId = pendingAccountId ?: return null
        val email = pendingAccountEmail ?: return null
        if (pendingExpectedGeneration < 0L) return null
        return DriveConsentAttempt(
            id, DriveAccount(accountId, email), pendingExpectedActiveId, pendingExpectedGeneration,
        )
    }

    fun clearPendingAttempt() {
        pendingConsent = false
        pendingAttemptId = null
        pendingAccountId = null
        pendingAccountEmail = null
        pendingExpectedActiveId = null
        pendingExpectedGeneration = -1L
    }

    fun rememberPendingAttempt(attempt: DriveConsentAttempt) {
        pendingAttemptId = attempt.id
        pendingAccountId = attempt.account.id
        pendingAccountEmail = attempt.account.email
        pendingExpectedActiveId = attempt.expectedActiveAccountId
        pendingExpectedGeneration = attempt.expectedGeneration
        pendingConsent = true
    }

    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val attempt = pendingAttempt()
        if (result.resultCode != Activity.RESULT_OK || result.data == null || attempt == null) {
            clearPendingAttempt()
            active = DriveSyncSession.read(app)
            notice = if (attempt == null) "A autorização expirou. Inicie a conexão novamente."
                else "Acesso ao Google Drive não concedido."
        } else {
            val data = requireNotNull(result.data)
            launchAction {
                try {
                    check(DriveAuthorization.authorizationResultFromIntent(context, data) is DriveAuthorizationResult.Granted)
                    active = DriveBindingCoordinator.completeAuthorization(app, repository, attempt, attempt.id)
                    candidateId = null
                    candidateEmail = null
                    notice = "Sincronização agendada."
                } finally {
                    clearPendingAttempt()
                    active = DriveSyncSession.read(app)
                }
            }
        }
    }

    fun authorize(account: DriveAccount) = launchAction {
        val attempt = DriveBindingCoordinator.beginAuthorization(app, repository, account, UUID.randomUUID().toString())
        when (val authorization = DriveAuthorization.authorize(context, account)) {
            is DriveAuthorizationResult.Granted -> {
                active = DriveBindingCoordinator.completeAuthorization(app, repository, attempt, attempt.id)
                candidateId = null
                candidateEmail = null
                notice = "Sincronização agendada."
            }
            is DriveAuthorizationResult.RequiresUserConsent -> {
                rememberPendingAttempt(attempt)
                try {
                    consentLauncher.launch(IntentSenderRequest.Builder(authorization.pendingIntent).build())
                } catch (error: Exception) {
                    clearPendingAttempt()
                    throw error
                }
            }
        }
    }

    LaunchedEffect(pendingConsent, pendingAttemptId) {
        if (pendingConsent && pendingAttempt() == null) {
            clearPendingAttempt()
            active = DriveSyncSession.read(app)
            notice = "A autorização expirou. Inicie a conexão novamente."
        }
    }

    LaunchedEffect(repository) {
        try {
            active = DriveBindingCoordinator.reconcile(app, repository)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            active = null
            notice = GoogleAuthDiagnostics.describe("drive", error)
        }
    }
    LaunchedEffect(active?.id) {
        val account = active ?: return@LaunchedEffect
        repository.observePendingSyncCount(account.id).collect { pendingCount = it }
    }
    LaunchedEffect(active?.id) {
        val account = active ?: return@LaunchedEffect
        while (true) {
            val latestSuccess = DriveSyncEngine.lastSuccess(app, account.id, DriveSyncSession.generation(app))
            if (latestSuccess > lastSuccess && notice == "Sincronização agendada.") notice = null
            lastSuccess = latestSuccess
            syncState = DriveSyncSession.status(app, account.id).first
            downloadProgress = DriveSyncSession.downloadProgress(app, account.id)
            delay(2_000)
        }
    }

    if (candidate != null && !pendingConsent && !busy) {
        GlassDialog(onDismiss = { candidateId = null; candidateEmail = null },
            title = "Sincronizar biblioteca?", confirm = "Sincronizar",
            onConfirm = { authorize(candidate) }, dismiss = "Cancelar",
            accent = FolioPalette.Olive, confirmInk = MaterialTheme.colorScheme.onPrimary) {
            Text("O Folio vai combinar os artigos desta instalação com os de ${candidate.email}. O texto, o progresso e as imagens já salvas também serão enviados para essa conta.", color = FolioPalette.Secondary)
        }
    }

    FolioSettingsCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sincronização com Google Drive", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
            val account = active
            if (account == null) {
                Text("Use a mesma conta Google para recuperar sua biblioteca em outro aparelho.", color = FolioPalette.Secondary)
                if (!configured) Text("A conexão com o Google Drive ainda não está configurada nesta versão.", color = FolioPalette.Secondary)
                FolioPrimaryAction(enabled = configured && !busy && !pendingConsent, onClick = {
                    launchAction("login") {
                        val activity = checkNotNull(context.findActivity())
                        val result = DriveAuthorization.signIn(activity, BuildConfig.NOUS_GOOGLE_WEB_CLIENT_ID)
                        candidateId = result.subject
                        candidateEmail = result.email
                    }
                }) { Text("Conectar conta Google") }
            } else {
                Text(account.email, color = FolioPalette.Ink)
                val date = lastSuccess.takeIf { it > 0 }?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
                Text(date?.let { "Última sincronização em $it" } ?: "Aguardando a primeira sincronização", color = FolioPalette.Secondary)
                if (pendingCount > 0) Text("Alterações pendentes: $pendingCount", color = FolioPalette.Secondary)
                val status = when (syncState) {
                    "syncing" -> when {
                        downloadProgress == null || downloadProgress?.total == null -> "Preparando a lista de artigos para baixar…"
                        downloadProgress?.total == 0 -> "Nenhum artigo novo para baixar."
                        else -> "${downloadProgress?.completed ?: 0} de ${downloadProgress?.total} artigos baixados."
                    }
                    "scheduled" -> "Sincronização aguardando execução e conexão com a internet."
                    "retrying" -> "O Folio tentará sincronizar novamente."
                    "needs_consent" -> "Autorize o acesso ao Drive para retomar a sincronização."
                    "error" -> "A sincronização falhou. Use Sincronizar agora para tentar de novo."
                    else -> null
                }
                status?.let { Text(it, color = FolioPalette.Secondary) }
                if (syncState == "syncing") {
                    DriveSyncProgressIndicator(
                        total = downloadProgress?.total,
                        completed = downloadProgress?.completed ?: 0,
                        reduceMotion = reduceMotion,
                    )
                }
                FolioPrimaryAction(enabled = !busy && !pendingConsent, onClick = { authorize(account) }) {
                    Text(if (needsConsent) "Autorizar novamente" else "Sincronizar agora")
                }
                FolioSecondaryAction(enabled = !busy && !pendingConsent, onClick = {
                    launchAction {
                        DriveBindingCoordinator.disconnect(app, repository, account.id)
                        active = null
                        pendingCount = 0
                        lastSuccess = 0L
                        syncState = null
                    }
                }) { Text("Desconectar") }
            }
            notice?.let { Text(it, color = FolioPalette.Secondary) }
        }
    }
}

@Composable
private fun DriveSyncProgressIndicator(total: Int?, completed: Int, reduceMotion: Boolean) {
    val knownTotal = total?.takeIf { it > 0 }
    val indicatorModifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 2.dp)
        .clearAndSetSemantics { }
    when {
        knownTotal != null -> {
            val fraction = (completed.toFloat() / knownTotal).coerceIn(0f, 1f)
            if (reduceMotion) {
                LinearProgressIndicator(progress = { fraction }, modifier = indicatorModifier)
            } else {
                LinearWavyProgressIndicator(progress = { fraction }, modifier = indicatorModifier)
            }
        }
        !reduceMotion -> LinearWavyProgressIndicator(modifier = indicatorModifier)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
