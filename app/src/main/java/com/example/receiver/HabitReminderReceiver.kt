package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitName = intent.getStringExtra(EXTRA_HABIT_NAME) ?: "Cozy Routine"
        val habitCategory = intent.getStringExtra(EXTRA_HABIT_CATEGORY) ?: "Mind"
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)

        val channelId = "habit_reminders_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create Channel for Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Habit Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily reminders to keep up with your productive offline goals"
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap Action opens MainActivity
        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val categoryEmoji = when (habitCategory) {
            "Health" -> "🤍"
            "Sleep" -> "🌙"
            "Mind" -> "🧘"
            "Brain" -> "🧠"
            "Fitness" -> "⚡"
            else -> "✨"
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // System standard icon for high compatibility
            .setContentTitle("Time for your habit! $categoryEmoji")
            .setContentText("Don't forget to: $habitName today and maintain your streak!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    companion object {
        const val EXTRA_HABIT_NAME = "extra_habit_name"
        const val EXTRA_HABIT_CATEGORY = "extra_habit_category"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
