package com.liasse.mobile.session

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.liasse.mobile.MainActivity
import com.liasse.mobile.R
import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.model.repository.session.IReadingSessionRepository
import com.liasse.mobile.model.repository.session.ReadingSession
import com.liasse.mobile.model.repository.settings.AppLanguageStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReadingSessionNotificationController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val languageStore: AppLanguageStore,
    private val sessionRepository: IReadingSessionRepository,
    @ApplicationScope private val appScope: CoroutineScope,
) {
    private val manager = NotificationManagerCompat.from(context)
    private val started = AtomicBoolean(false)

    @Volatile
    private var latest: ReadingSession? = null

    fun start() {
        if (!started.compareAndSet(false, true)) return

        createChannel()

        appScope.launch {
            sessionRepository.activeSession
                .distinctUntilChanged()
                .onEach { session ->
                    latest = session
                    render(session)
                }
                .catch { Log.e(TAG, "Active session stream failed", it) }
                .collect()
        }
    }

    suspend fun refresh() {
        createChannel()
        val session = sessionRepository.activeSession.first()
        latest = session
        render(session)
    }

    private fun render(session: ReadingSession?) {
        runCatching {
            if (session == null) manager.cancel(NOTIFICATION_ID) else post(session)
        }.onFailure { Log.e(TAG, "Failed to render session notification", it) }
    }

    private fun createChannel() {
        val channel = NotificationChannelCompat.Builder(
            CHANNEL_ID,
            NotificationManagerCompat.IMPORTANCE_DEFAULT,
        )
            .setName(text(R.string.session_channel_name))
            .setDescription(text(R.string.session_channel_description))
            .setShowBadge(false)
            .build()
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    private fun post(session: ReadingSession) {
        if (!canPost()) return

        val book = session.book
        val current = book.currentPage ?: 0L
        val total = book.totalPages?.takeIf { it > 0 }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(book.title)
            .setSubText(text(R.string.session_notification_subtext))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(session.startedAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setContentIntent(openAppIntent())
            .setDeleteIntent(endActionIntent())
            .addAction(setPageAction())
            .addAction(0, text(com.liasse.mobile.home.R.string.end_session), endActionIntent())

        if (total != null) {
            builder.setProgress(
                total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                current.coerceIn(0L, total).toInt(),
                false,
            )
        }

        manager.notify(NOTIFICATION_ID, builder.build())
    }

    private fun text(
        @StringRes id: Int,
    ): String = languageStore.localizedContext.getString(id)

    private fun canPost(): Boolean {
        val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) ==
            PackageManager.PERMISSION_GRANTED
        return permissionOk && manager.areNotificationsEnabled()
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun endActionIntent(): PendingIntent {
        val intent = Intent(context, SessionActionReceiver::class.java).setAction(ACTION_END_SESSION)
        return PendingIntent.getBroadcast(
            context,
            1,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun setPageAction(): NotificationCompat.Action {
        val remoteInput = RemoteInput.Builder(KEY_PAGE_INPUT)
            .setLabel(text(R.string.session_input_hint))
            .setAllowFreeFormInput(true)
            .build()

        val intent = Intent(context, SessionActionReceiver::class.java).setAction(ACTION_SET_PAGE)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_SET_PAGE,
            intent,
            // RemoteInput REQUIRES a mutable PendingIntent: the system writes the typed text into it.
            // Safe here because the Intent is explicit (targets our non-exported receiver).
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Action.Builder(0, text(R.string.session_action_set_page), pendingIntent)
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false) // no AI smart-reply suggestions
            .setShowsUserInterface(false)
            .build()
    }

    companion object {
        private const val TAG = "SessionNotification"

        const val CHANNEL_ID = "reading_session"
        const val NOTIFICATION_ID = 1001
        private const val REQUEST_OPEN_APP = 100

        const val ACTION_SET_PAGE = "com.liasse.mobile.session.SET_PAGE"
        const val ACTION_END_SESSION = "com.liasse.mobile.session.END_SESSION"

        const val KEY_PAGE_INPUT = "key_page_input"

        private const val REQUEST_SET_PAGE = 2
    }
}
