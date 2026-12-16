package com.liasse.mobile.bookcritic.session

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.liasse.mobile.bookcritic.session.ReadingSessionNotificationController.Companion.ACTION_END_SESSION
import com.liasse.mobile.bookcritic.session.ReadingSessionNotificationController.Companion.ACTION_SET_PAGE
import com.liasse.mobile.bookcritic.session.ReadingSessionNotificationController.Companion.KEY_PAGE_INPUT
import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.model.repository.session.IReadingSessionRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class SessionActionReceiver : BroadcastReceiver() {
    @Inject lateinit var sessions: IReadingSessionRepository
    @Inject lateinit var notifications: ReadingSessionNotificationController
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        appScope.launch {
            try {
                when (intent.action) {
                    ACTION_SET_PAGE  -> handlePageInput(intent)
                    ACTION_END_SESSION -> sessions.finish()
                }
                delay(300.milliseconds)
                if (intent.action == ACTION_SET_PAGE) notifications.refresh()
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handlePageInput(intent: Intent) {
        val raw = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(KEY_PAGE_INPUT)
            ?.toString()
            ?.trim()
            .orEmpty()

        when (val input = PageInput.parse(raw)) {
            is PageInput.Absolute -> sessions.setPage(input.page)
            is PageInput.Relative -> sessions.changePage(input.delta)
            null -> Unit
        }
    }
}


sealed interface PageInput {
    data class Absolute(val page: Long) : PageInput
    data class Relative(val delta: Long) : PageInput

    companion object {
        fun parse(text: String): PageInput? {
            val s = text.replace(" ", "")
            return when {
                s.startsWith("+") -> s.drop(1).toLongOrNull()?.let(::Relative)
                s.startsWith("-") -> s.drop(1).toLongOrNull()?.let { Relative(-it) }
                else -> s.toLongOrNull()?.let(::Absolute)
            }
        }
    }
}