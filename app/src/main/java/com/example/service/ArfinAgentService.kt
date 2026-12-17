package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.R

class ArfinAgentService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "ARFIN Agent Background Tasks",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val title = intent?.getStringExtra(EXTRA_TASK_TITLE) ?: "Running autonomous workflow"
        val progress = intent?.getIntExtra(EXTRA_PROGRESS, 0) ?: 0
        startForeground(NOTIFICATION_ID, buildNotification(title, progress))
        return START_NOT_STICKY
    }

    private fun buildNotification(title: String, progress: Int): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ARFIN Agent Mode")
            .setContentText("$title ($progress%)")
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .build()

    companion object {
        private const val CHANNEL_ID = "arfin_agent_channel"
        private const val NOTIFICATION_ID = 4102
        const val ACTION_STOP = "com.example.action.STOP_AGENT_SERVICE"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_PROGRESS = "extra_progress"

        fun updateProgress(context: Context, title: String, progress: Int) {
            val intent = Intent(context, ArfinAgentService::class.java)
                .putExtra(EXTRA_TASK_TITLE, title)
                .putExtra(EXTRA_PROGRESS, progress)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, ArfinAgentService::class.java).setAction(ACTION_STOP))
        }
    }
}
