package com.rupeeledger.app.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rupeeledger.app.di.IoDispatcher
import com.rupeeledger.app.kharcha.data.KharchaPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * AlarmManager alarms are cleared across a device reboot, so the daily reminder would silently stop.
 * This receiver fires on boot (and on app update / quickboot) and re-arms the alarm only if the user
 * still has the daily reminder enabled, honouring their configured reminder time.
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var preferences: KharchaPreferences

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            try {
                val settings = preferences.settings.first()
                if (settings.dailyReminder) {
                    val (hour, minute) = parseTime(settings.reminderTime)
                    ReminderScheduler.scheduleDaily(appContext, hour = hour, minute = minute)
                }
                if (settings.weeklySummary) WeeklySummaryScheduler.schedule(appContext)
                if (settings.monthlySummary) MonthlySummaryScheduler.schedule(appContext)
            } catch (_: Exception) {
                // Best-effort: if we can't read prefs on boot, skip silently rather than crash.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun parseTime(value: String): Pair<Int, Int> {
        val parts = value.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 21
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return hour to minute
    }

    private companion object {
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON"
        )
    }
}
