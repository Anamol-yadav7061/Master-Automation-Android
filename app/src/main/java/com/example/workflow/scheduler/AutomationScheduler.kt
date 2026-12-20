package com.example.workflow.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.AnamolApp
import com.example.workflow.model.ScheduledTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Android-compliant AlarmManager scheduler using non-privileged inexact/allow-while-idle
 * alarms. Never promises uninterrupted execution if Android Doze or HyperOS kills the app.
 */
class AutomationScheduler(private val context: Context) {

    fun schedule(task: ScheduledTask): Boolean {
        if (!task.isEnabled) {
            cancel(task.id)
            return true
        }
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val pending = buildPendingIntent(task.id)
        val triggerMs = task.triggerEpochMs.coerceAtLeast(System.currentTimeMillis() + 10_000L)
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerMs, pending)
            }
            true
        }.getOrDefault(false)
    }

    fun cancel(taskId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { am.cancel(buildPendingIntent(taskId)) }
    }

    private fun buildPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, ScheduledAutomationReceiver::class.java).apply {
            action = ScheduledAutomationReceiver.ACTION_RUN_SCHEDULED
            putExtra(ScheduledAutomationReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            (taskId.toInt() and 0x7FFF) + 9000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ScheduledAutomationReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_RUN_SCHEDULED = "com.example.workflow.RUN_SCHEDULED"
        const val EXTRA_TASK_ID = "task_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_RUN_SCHEDULED) return
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val app = context.applicationContext as? AnamolApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = app.studioRepository.getScheduledTask(taskId) ?: return@launch
                if (!task.isEnabled) return@launch
                val perms = app.permissionMonitor.snapshot()
                val status = when {
                    task.requireAccessibility && !perms.isAccessibilityServiceConnected ->
                        "Skipped: Accessibility disconnected"
                    task.requireOverlay && !perms.isOverlayPermissionGranted ->
                        "Skipped: Overlay permission missing"
                    else -> "Triggered (ready for execution)"
                }
                app.studioRepository.recordScheduledRun(taskId, status)
                if (task.repeatIntervalMinutes > 0) {
                    val nextTrigger = System.currentTimeMillis() + task.repeatIntervalMinutes * 60_000L
                    val nextTask = task.copy(triggerEpochMs = nextTrigger)
                    app.studioRepository.saveScheduledTask(nextTask)
                    app.automationScheduler.schedule(nextTask)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
