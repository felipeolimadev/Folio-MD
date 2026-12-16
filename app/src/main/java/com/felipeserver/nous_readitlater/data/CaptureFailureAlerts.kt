package com.felipeserver.nous_readitlater.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.felipeserver.nous_readitlater.MainActivity
import com.felipeserver.nous_readitlater.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Local, opt-in, aggregate alert. Never includes capture contents. */
internal object CaptureFailureAlerts {
    const val OPEN_QUEUE = "com.felipeserver.nous_readitlater.OPEN_CAPTURE_QUEUE"
    internal const val CHANNEL_ID = "folio_capture_failures"
    internal const val NOTIFICATION_ID = 4207
    private const val PREFS = "folio_capture_alerts"
    private const val ENABLED = "enabled"
    private const val LAST_COUNT = "last_count"
    private val mutex = Mutex()
    private val preferenceGate = Any()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun enabled(context: Context): Boolean = prefs(context).getBoolean(ENABLED, false)
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun setEnabled(context: Context, enabled: Boolean) {
        synchronized(preferenceGate) {
            prefs(context).edit().putBoolean(ENABLED, enabled).apply()
            if (!enabled) context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
    }

    internal enum class Action { Post, Cancel, Keep }

    internal fun decide(count: Int, enabled: Boolean, allowed: Boolean, previous: Int, visible: Boolean, force: Boolean = false): Action = when {
        !enabled || !allowed || count <= 0 -> Action.Cancel
        force || count > previous || (visible && count != previous) -> Action.Post
        else -> Action.Keep
    }

    internal fun message(count: Int): String =
        if (count == 1) "1 captura precisa de atenção. Toque para revisar."
        else "$count capturas precisam de atenção. Toque para revisar."

    suspend fun refresh(context: Context, force: Boolean = false) {
        val app = context.applicationContext
        try {
            withContext(Dispatchers.IO) {
                mutex.withLock {
                    val manager = app.getSystemService(NotificationManager::class.java) ?: return@withLock
                    val preferences = prefs(app)
                    val optedIn = enabled(app)
                    if (!optedIn || !hasPermission(app) || !manager.areNotificationsEnabled()) {
                        manager.cancel(NOTIFICATION_ID)
                        preferences.edit().putInt(LAST_COUNT, 0).apply()
                        return@withLock
                    }
                    manager.createNotificationChannel(NotificationChannel(
                        CHANNEL_ID, "Falhas de salvamento", NotificationManager.IMPORTANCE_LOW,
                    ).apply {
                        description = "Aviso discreto de capturas que precisam de atenção."
                        setShowBadge(false)
                    })
                    val allowed = manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
                    val count = ArticleDatabase.get(app).captureQueueDao().failedCount()
                    val previous = preferences.getInt(LAST_COUNT, 0)
                    val visible = manager.activeNotifications.any { it.id == NOTIFICATION_ID }
                    when (decide(count, optedIn, allowed, previous, visible, force)) {
                        Action.Post -> {
                            val open = PendingIntent.getActivity(app, NOTIFICATION_ID,
                                Intent(app, MainActivity::class.java).apply {
                                    action = OPEN_QUEUE
                                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                            // Recheck opt-in after the suspended DB read.
                            synchronized(preferenceGate) {
                                if (enabled(app) && hasPermission(app) && manager.areNotificationsEnabled()) {
                                    manager.notify(NOTIFICATION_ID, Notification.Builder(app, CHANNEL_ID)
                                    .setSmallIcon(R.drawable.nous_notification_icon)
                                    .setContentTitle("Salvamentos do Folio")
                                    .setContentText(message(count))
                                    .setContentIntent(open)
                                    .setAutoCancel(true)
                                    .setOnlyAlertOnce(true)
                                    .setVisibility(Notification.VISIBILITY_PRIVATE)
                                    .setShowWhen(false)
                                    .build())
                                }
                            }
                        }
                        Action.Cancel -> manager.cancel(NOTIFICATION_ID)
                        Action.Keep -> Unit
                    }
                    preferences.edit().putInt(LAST_COUNT, if (allowed && enabled(app)) count else 0).apply()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Notification failure must not change a committed article or retry outcome.
        }
    }
}
