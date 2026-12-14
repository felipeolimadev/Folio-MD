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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.felipeserver.nous_readitlater.BuildConfig
import com.felipeserver.nous_readitlater.data.ArticleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Identity from first-launch Google sign-in, kept separate from the optional Drive binding. */
data class GoogleIdentityProfile(val subject: String, val email: String)

object GoogleIdentitySession {
    private const val PREFS = "google_identity"
    private const val KEY_SUBJECT = "subject"
    private const val KEY_EMAIL = "email"

    fun read(context: Context): GoogleIdentityProfile? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val subject = prefs.getString(KEY_SUBJECT, null)?.takeIf(String::isNotBlank) ?: return null
        val email = prefs.getString(KEY_EMAIL, null)?.takeIf(String::isNotBlank) ?: return null
        return GoogleIdentityProfile(subject, email)
    }

    internal fun save(context: Context, signIn: GoogleSignIn) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SUBJECT, signIn.subject)
            .putString(KEY_EMAIL, signIn.email)
            .apply()
    }
}

private object GoogleFirstLaunchState {
    private const val PREFS = "first_launch_onboarding"
    private const val KEY_COMPLETE = "complete"

    fun isComplete(context: Context): Boolean = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_COMPLETE, false)

    fun complete(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_COMPLETE, true)
            .apply()
    }
}

/**
 * Wrap the app's normal content on first launch. A Drive binding always skips onboarding;
 * Google identity alone never enables sync or grants Drive access.
 */
@Composable
fun GoogleFirstLaunchOnboarding(
    repository: ArticleRepository,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext }
    var showOnboarding by remember {
        mutableStateOf(DriveSyncSession.read(app) == null && !GoogleFirstLaunchState.isComplete(app))
    }

    if (showOnboarding) {
        GoogleFirstLaunchScreen(
            onFinished = {
                GoogleFirstLaunchState.complete(app)
                showOnboarding = false
            },
            onSyncGranted = { account ->
                repository.beginSync(account.id)
                DriveSyncSession.activate(app, account)
            },
        )
    } else {
        content()
    }
}

@Composable
private fun GoogleFirstLaunchScreen(
    onFinished: () -> Unit,
    onSyncGranted: suspend (DriveAccount) -> Unit,
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()
    val configured = BuildConfig.NOUS_GOOGLE_WEB_CLIENT_ID.isNotBlank()
    var profile by remember { mutableStateOf(GoogleIdentitySession.read(app)) }
    var busy by remember { mutableStateOf(false) }
    var pendingConsent by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }

    fun continueOffline() {
        if (busy || pendingConsent) return
        onFinished()
    }

    fun launchAction(stage: String = "drive", action: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            message = null
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: GetCredentialCancellationException) {
                message = "Entrada cancelada. Você pode tentar novamente ou continuar offline."
            } catch (error: Exception) {
                message = GoogleAuthDiagnostics.describe(stage, error)
            } finally {
                busy = false
            }
        }
    }

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        pendingConsent = false
        val account = profile?.let { DriveAccount(it.subject, it.email) }
        if (result.resultCode != Activity.RESULT_OK || result.data == null || account == null) {
            message = "Acesso ao Drive não concedido. Sua biblioteca continua somente neste aparelho."
        } else {
            val data = requireNotNull(result.data)
            launchAction {
                check(DriveAuthorization.authorizationResultFromIntent(context, data) is DriveAuthorizationResult.Granted)
                onSyncGranted(account)
                onFinished()
            }
        }
    }

    fun signIn() = launchAction("login") {
        val activity = checkNotNull(context.findActivity()) { "Activity is unavailable" }
        val result = DriveAuthorization.signIn(activity, BuildConfig.NOUS_GOOGLE_WEB_CLIENT_ID)
        GoogleIdentitySession.save(app, result)
        profile = GoogleIdentityProfile(result.subject, result.email)
    }

    fun enableDriveSync() = launchAction {
        val identity = checkNotNull(profile)
        when (val result = DriveAuthorization.authorize(context, DriveAccount(identity.subject, identity.email))) {
            is DriveAuthorizationResult.Granted -> {
                val account = DriveAccount(identity.subject, identity.email)
                onSyncGranted(account)
                onFinished()
            }
            is DriveAuthorizationResult.RequiresUserConsent -> {
                pendingConsent = true
                consentLauncher.launch(IntentSenderRequest.Builder(result.pendingIntent).build())
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(FolioPalette.Canvas).safeDrawingPadding()) {
        Column(
            modifier = Modifier.align(Alignment.Center).widthIn(max = 480.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(horizontal = 26.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Folio", fontFamily = FontFamily.Serif, fontSize = 54.sp, lineHeight = 58.sp, letterSpacing = (-2).sp, fontWeight = FontWeight.Medium, color = FolioPalette.Ink)
            Text("by NOUS · Salve agora. Leia depois.", style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif, color = FolioPalette.Ink)
            Spacer(Modifier.height(20.dp))
            ReadingStillLife()
            Spacer(Modifier.height(21.dp))
            Text(
                text = if (profile == null) "Entrar no Folio" else "Sincronizar com o Google Drive",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = FolioPalette.Ink,
            )
            if (profile == null) {
                Text(
                    "Leia os artigos salvos offline. Entre com o Google para sincronizar sua biblioteca entre aparelhos.",
                    color = FolioPalette.Secondary,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(8.dp))
                FolioPrimaryAction(
                    onClick = { signIn() },
                    enabled = configured && !busy && !pendingConsent,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Continuar com Google") }
                FolioSecondaryAction(onClick = ::continueOffline, enabled = !busy && !pendingConsent, modifier = Modifier.fillMaxWidth()) {
                    Text("Começar sem conta")
                }
                if (!configured) {
                    Text(
                        "O login Google não está configurado nesta versão. Você pode continuar offline e conectar depois nas configurações.",
                        color = FolioPalette.Secondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else {
                Text("Conta Google: ${profile?.email}", color = FolioPalette.Secondary)
                Text(
                    "Para sincronizar, o Folio precisa de acesso à pasta privada do app no Google Drive. Ao confirmar, a biblioteca deste aparelho será enviada para essa conta e novas alterações serão sincronizadas em segundo plano.",
                    color = FolioPalette.Secondary,
                )
                FolioPrimaryAction(
                    onClick = { enableDriveSync() },
                    enabled = configured && !busy && !pendingConsent,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Ativar sincronização") }
                FolioSecondaryAction(onClick = ::continueOffline, enabled = !busy && !pendingConsent, modifier = Modifier.fillMaxWidth()) {
                    Text("Continuar offline")
                }
                if (!configured) {
                    Text("A sincronização Google não está configurada nesta versão.", color = FolioPalette.Secondary)
                }
            }

            message?.let { Text(it, color = FolioPalette.Secondary, style = MaterialTheme.typography.bodySmall) }
            if (busy || pendingConsent) {
                GlassLoader(modifier = Modifier.align(Alignment.CenterHorizontally), color = FolioPalette.Olive, label = "Aguarde")
            }
        }
    }
}

@Composable
private fun ReadingStillLife() {
    Box(Modifier.fillMaxWidth().height(112.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxWidth(.78f).height(94.dp).padding(start = 18.dp, top = 11.dp),
            shape = RoundedCornerShape(5.dp),
            color = FolioPalette.OliveSoft,
        ) {}
        Surface(
            modifier = Modifier.fillMaxWidth(.82f).height(94.dp).padding(end = 12.dp, bottom = 5.dp),
            shape = RoundedCornerShape(5.dp),
            color = FolioPalette.Muted,
        ) {}
        Surface(
            modifier = Modifier.fillMaxWidth(.84f).height(94.dp),
            shape = RoundedCornerShape(5.dp),
            color = FolioPalette.Surface,
            shadowElevation = 5.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, FolioPalette.Border),
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(.52f).height(5.dp).background(FolioPalette.Clay, CircleShape))
                    Box(Modifier.fillMaxWidth(.84f).height(4.dp).background(FolioPalette.Border, CircleShape))
                    Box(Modifier.fillMaxWidth(.72f).height(4.dp).background(FolioPalette.Border, CircleShape))
                }
                Box(Modifier.size(46.dp).background(FolioPalette.OliveSoft, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = FolioPalette.Olive)
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
