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
import com.casediary.app.localization.LocaleContextHelper
import com.casediary.app.util.DateFormatters
import java.time.LocalDate
import java.util.Locale

data class ReminderNotificationContent(
    val title: String,
    val contentText: String,
    val expandedLines: List<String>,
    val overflowCount: Int,
    val publicTitle: String,
    val publicText: String,
)

data class ReminderFormatStrings(
    val titleOne: String,
    val titleMany: String,
    val singleLineTemplate: String,
    val multiSummaryTemplate: String,
    val overflowTemplate: String,
    val publicTitle: String,
    val publicBodyOne: String,
    val publicBodyMany: String,
) {
    companion object {
        fun englishDefaults(): ReminderFormatStrings = ReminderFormatStrings(
            titleOne = "%1\$d hearing tomorrow (%2\$s)",
            titleMany = "%1\$d hearings tomorrow (%2\$s)",
            singleLineTemplate = "%1\$s - %2\$s",
            multiSummaryTemplate = "%1\$s and %2\$d more listed",
            overflowTemplate = "+%1\$d more",
            publicTitle = "Tomorrow's hearing reminder",
            publicBodyOne = "%1\$d hearing on %2\$s. Open CaseDiary to review.",
            publicBodyMany = "%1\$d hearings on %2\$s. Open CaseDiary to review.",
        )
    }
}

object ReminderSummaryFormatter {

    private const val MAX_INBOX_LINES = 5

    /**
     * Pure JVM formatter used in unit tests and reused by context formatting.
     */
    fun format(
        tomorrowCases: List<LegalCase>,
        tomorrowDate: LocalDate,
        strings: ReminderFormatStrings = ReminderFormatStrings.englishDefaults(),
        locale: Locale = Locale.ENGLISH,
    ): ReminderNotificationContent? {
        if (tomorrowCases.isEmpty()) return null

        val dateText = DateFormatters.formatDisplayDate(tomorrowDate, locale)
        val count = tomorrowCases.size
        val title = String.format(
            locale,
            if (count == 1) strings.titleOne else strings.titleMany,
            count,
            dateText,
        )
        val first = tomorrowCases.first()
        val contentText = if (count == 1) {
            String.format(locale, strings.singleLineTemplate, first.title, first.court)
        } else {
            String.format(locale, strings.multiSummaryTemplate, first.title, count - 1)
        }
        val expandedLines = tomorrowCases
            .take(MAX_INBOX_LINES)
            .map { String.format(locale, strings.singleLineTemplate, it.title, it.court) }
        val overflowCount = maxOf(0, count - MAX_INBOX_LINES)
        val publicText = String.format(
            locale,
            if (count == 1) strings.publicBodyOne else strings.publicBodyMany,
            count,
            dateText,
        )

        return ReminderNotificationContent(
            title = title,
            contentText = contentText,
            expandedLines = expandedLines,
            overflowCount = overflowCount,
            publicTitle = strings.publicTitle,
            publicText = publicText,
        )
    }

    /**
     * Formats notification summary using Android [context] locale and plural resources,
     * excluding sensitive client notes and phone numbers.
     */
    fun format(
        context: Context,
        tomorrowCases: List<LegalCase>,
        tomorrowDate: LocalDate,
    ): ReminderNotificationContent? {
        if (tomorrowCases.isEmpty()) return null

        val res = context.resources
        val locale = LocaleContextHelper.resolveDisplayLocale(res.configuration.locales)
        val dateText = DateFormatters.formatDisplayDate(tomorrowDate, locale)
        val count = tomorrowCases.size

        val title = res.getQuantityString(
            R.plurals.notification_hearings_title,
            count,
            count,
            dateText,
        )
        val first = tomorrowCases.first()
        val contentText = if (count == 1) {
            context.getString(R.string.notification_hearing_line, first.title, first.court)
        } else {
            val moreCount = count - 1
            res.getQuantityString(
                R.plurals.notification_hearings_summary_multi,
                moreCount,
                first.title,
                moreCount,
            )
        }
        val expandedLines = tomorrowCases
            .take(MAX_INBOX_LINES)
            .map { context.getString(R.string.notification_hearing_line, it.title, it.court) }
        val overflowCount = maxOf(0, count - MAX_INBOX_LINES)
        val publicTitle = context.getString(R.string.notification_public_title)
        val publicText = res.getQuantityString(
            R.plurals.notification_public_body,
            count,
            count,
            dateText,
        )

        return ReminderNotificationContent(
            title = title,
            contentText = contentText,
            expandedLines = expandedLines,
            overflowCount = overflowCount,
            publicTitle = publicTitle,
            publicText = publicText,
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
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    fun updateChannelLocaleIfExists(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) {
            ensureChannel(context)
        }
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
            inboxStyle.setSummaryText(
                context.resources.getQuantityString(
                    R.plurals.notification_overflow_summary,
                    content.overflowCount,
                    content.overflowCount,
                ),
            )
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
        val content = ReminderSummaryFormatter.format(context, tomorrowCases, tomorrowDate)
        if (content == null) {
            cancelNotification(context)
            return false
        }
        if (!canPostNotifications(context)) return false

        ensureChannel(context)
        val notification = buildNotification(context, content)

        return try {
            NotificationManagerCompat.from(context.applicationContext).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelNotification(context: Context) {
        NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
    }
}
