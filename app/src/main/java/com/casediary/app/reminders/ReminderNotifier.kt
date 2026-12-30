package com.casediary.app.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.casediary.app.MainActivity
import com.casediary.app.R
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.util.DateFormatters
import java.time.LocalDate

data class ReminderNotificationContent(
    val title: String,
    val contentText: String,
    val expandedLines: List<String>,
    val overflowCount: Int,
    val publicTitle: String,
    val publicText: String,
)

object ReminderSummaryFormatter {

    private const val MAX_INBOX_LINES = 5

    /**
     * Formats notification summary without sensitive client notes or phone numbers.
     * Returns null when there are no active cases on [tomorrowDate].
     */
    fun format(
        tomorrowCases: List<LegalCase>,
        tomorrowDate: LocalDate,
    ): ReminderNotificationContent? {
        if (tomorrowCases.isEmpty()) return null

        val dateText = DateFormatters.formatDisplayDate(tomorrowDate)
        val count = tomorrowCases.size
        val title = if (count == 1) {
            "1 hearing tomorrow ($dateText)"
        } else {
            "$count hearings tomorrow ($dateText)"
        }

        val first = tomorrowCases.first()
        val contentText = if (count == 1) {
            "${first.title} - ${first.court}"
        } else {
            "${first.title} and ${count - 1} more listed"
        }

        val expandedLines = tomorrowCases
            .take(MAX_INBOX_LINES)
            .map { "${it.title} - ${it.court}" }
        val overflowCount = maxOf(0, count - MAX_INBOX_LINES)

        return ReminderNotificationContent(
            title = title,
            contentText = contentText,
            expandedLines = expandedLines,
            overflowCount = overflowCount,
            publicTitle = "Tomorrow's hearing reminder",
            publicText = "$count ${if (count == 1) "hearing" else "hearings"} on $dateText. Open CaseDiary to review.",
        )
    }
}

object ReminderNotifier {

    const val CHANNEL_ID = "tomorrow_hearings"
    const val NOTIFICATION_ID = 1001

    fun hasRuntimeNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (!hasRuntimeNotificationPermission(context)) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false

        val channel = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(CHANNEL_ID)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Tomorrow's hearings",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Daily evening reminder for hearings scheduled tomorrow."
        }
        manager.createNotificationChannel(channel)
    }

    internal fun buildNotification(
        context: Context,
        content: ReminderNotificationContent,
    ): Notification {
        val appContext = context.applicationContext
        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val publicVersion = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_event)
            .setContentTitle(content.publicTitle)
            .setContentText(content.publicText)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(content.title)
        content.expandedLines.forEach { line -> inboxStyle.addLine(line) }
        if (content.overflowCount > 0) {
            inboxStyle.setSummaryText("+${content.overflowCount} more")
        }

        return NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_event)
            .setContentTitle(content.title)
            .setContentText(content.contentText)
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()
    }

    @SuppressLint("MissingPermission")
    fun showTomorrowHearingsNotification(
        context: Context,
        tomorrowCases: List<LegalCase>,
        tomorrowDate: LocalDate,
    ): Boolean {
        val appContext = context.applicationContext
        val content = ReminderSummaryFormatter.format(tomorrowCases, tomorrowDate)
        if (content == null) {
            cancelNotification(appContext)
            return false
        }
        if (!canPostNotifications(appContext)) return false

        ensureChannel(appContext)
        val notification = buildNotification(appContext, content)

        return try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelNotification(context: Context) {
        NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
    }
}
