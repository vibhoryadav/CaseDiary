package com.casediary.app.localization

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.casediary.app.reminders.ReminderNotifier
import com.casediary.app.reminders.ReminderPreferences
import java.util.Locale

enum class AppLanguage(val languageTag: String) {
    ENGLISH("en"),
    HINDI("hi");

    companion object {
        fun fromLanguageTag(tag: String?): AppLanguage {
            val normalized = tag?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return if (normalized == "hi" || normalized.startsWith("hi-") || normalized.startsWith("hi_")) {
                HINDI
            } else {
                ENGLISH
            }
        }

        fun fromLocaleList(locales: LocaleListCompat): AppLanguage {
            for (i in 0 until locales.size()) {
                val language = locales[i]?.language?.lowercase(Locale.ROOT) ?: continue
                when (language) {
                    "hi" -> return HINDI
                    "en" -> return ENGLISH
                }
            }
            return ENGLISH
        }

        fun fromPlatformLocaleList(locales: LocaleList): AppLanguage {
            for (i in 0 until locales.size()) {
                val language = locales[i]?.language?.lowercase(Locale.ROOT) ?: continue
                when (language) {
                    "hi" -> return HINDI
                    "en" -> return ENGLISH
                }
            }
            return ENGLISH
        }
    }
}

interface AppLanguageController {
    fun currentLanguage(): AppLanguage
    fun setLanguage(language: AppLanguage)
}

class AppCompatLanguageController(
    context: Context,
    private val reminderPreferences: ReminderPreferences,
) : AppLanguageController {

    private val appContext = context.applicationContext

    override fun currentLanguage(): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = appContext.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                val systemAppLocales = localeManager.applicationLocales
                if (!systemAppLocales.isEmpty) {
                    return AppLanguage.fromPlatformLocaleList(systemAppLocales)
                }
                return AppLanguage.fromPlatformLocaleList(localeManager.systemLocales)
            }
        }
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            return AppLanguage.fromLocaleList(appLocales)
        }
        val storedTag = reminderPreferences.getLanguageTag()
        if (!storedTag.isNullOrBlank()) {
            return AppLanguage.fromLanguageTag(storedTag)
        }
        return AppLanguage.fromPlatformLocaleList(appContext.resources.configuration.locales)
    }

    override fun setLanguage(language: AppLanguage) {
        reminderPreferences.setLanguageTag(language.languageTag)
        val localizedContext = LocaleContextHelper.createLocalizedContext(appContext, language.languageTag)
        ReminderNotifier.updateChannelLocaleIfExists(localizedContext)
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(language.languageTag),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = appContext.getSystemService(LocaleManager::class.java)
            val targetLocales = LocaleList.forLanguageTags(language.languageTag)
            if (localeManager != null && localeManager.applicationLocales.toLanguageTags() != targetLocales.toLanguageTags()) {
                localeManager.applicationLocales = targetLocales
            }
        }
    }
}

object LocaleContextHelper {
    fun applySavedLocaleIfUnset(reminderPreferences: ReminderPreferences) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ persists per-app locales in LocaleManager and reflects System Settings directly.
            return
        }
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.isEmpty) {
            val savedTag = reminderPreferences.getLanguageTag()
            if (!savedTag.isNullOrBlank()) {
                AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(savedTag),
                )
            }
        }
    }

    fun localizedContext(
        context: Context,
        reminderPreferences: ReminderPreferences,
    ): Context {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                val appLocales = localeManager.applicationLocales
                if (appLocales.isEmpty) {
                    // Empty LocaleManager list on Android 13+ explicitly means OS System default.
                    return createLocalizedContextFromList(context, localeManager.systemLocales)
                }
                return createLocalizedContextFromList(context, appLocales)
            } else {
                reminderPreferences.getLanguageTag()
            }
        } else {
            val appLocales = AppCompatDelegate.getApplicationLocales()
            if (!appLocales.isEmpty) {
                appLocales[0]?.toLanguageTag()
            } else {
                reminderPreferences.getLanguageTag()
            }
        }
        if (tag.isNullOrBlank()) return context
        return createLocalizedContext(context, tag)
    }

    fun createLocalizedContext(context: Context, languageTag: String): Context {
        val locale = Locale.forLanguageTag(languageTag)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        return context.createConfigurationContext(config)
    }

    private fun createLocalizedContextFromList(context: Context, locales: LocaleList): Context {
        val primaryLocale = resolveDisplayLocale(locales)
        val config = Configuration(context.resources.configuration).apply {
            setLocales(locales)
            setLocale(primaryLocale)
        }
        return context.createConfigurationContext(config)
    }

    fun resolveDisplayLocale(locales: LocaleList): Locale {
        for (i in 0 until locales.size()) {
            val locale = locales[i] ?: continue
            when (locale.language.lowercase(Locale.ROOT)) {
                "hi" -> return Locale.forLanguageTag("hi-IN")
                "en" -> return Locale.ENGLISH
            }
        }
        return Locale.ENGLISH
    }
}
