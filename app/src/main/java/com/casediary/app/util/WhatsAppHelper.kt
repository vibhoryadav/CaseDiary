package com.casediary.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.casediary.app.R
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.localization.LocaleContextHelper
import java.util.Locale

sealed interface WhatsAppLaunchResult {
    data object Launched : WhatsAppLaunchResult
    data class WhatsAppNotInstalled(val draftMessage: String) : WhatsAppLaunchResult
    data object InvalidPhoneNumber : WhatsAppLaunchResult
}

object WhatsAppHelper {

    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

    private const val DEFAULT_ACTIVE_TEMPLATE =
        "Hello %1\$s, reminder for your hearing in %2\$s (%3\$s) before %4\$s on %5\$s."
    private const val DEFAULT_CLOSED_TEMPLATE =
        "Hello %1\$s, update regarding your case %2\$s (%3\$s) before %4\$s."

    /**
     * Pure JVM draft formatter excluding advocate-only internal case notes.
     */
    fun formatHearingDraft(
        legalCase: LegalCase,
        locale: Locale = Locale.ENGLISH,
        activeTemplate: String = DEFAULT_ACTIVE_TEMPLATE,
        closedTemplate: String = DEFAULT_CLOSED_TEMPLATE,
    ): String {
        val dateText = DateFormatters.formatDisplayDate(legalCase.nextDate, locale)
        return if (legalCase.isClosed) {
            String.format(
                locale,
                closedTemplate,
                legalCase.clientName,
                legalCase.title,
                legalCase.caseNumber,
                legalCase.court,
            )
        } else {
            String.format(
                locale,
                activeTemplate,
                legalCase.clientName,
                legalCase.title,
                legalCase.caseNumber,
                legalCase.court,
                dateText,
            )
        }
    }

    /**
     * Builds a localized client message draft from Android string resources.
     */
    fun buildHearingDraft(context: Context, legalCase: LegalCase): String {
        val locale = LocaleContextHelper.resolveDisplayLocale(context.resources.configuration.locales)
        return formatHearingDraft(
            legalCase = legalCase,
            locale = locale,
            activeTemplate = context.getString(R.string.whatsapp_draft_active),
            closedTemplate = context.getString(R.string.whatsapp_draft_closed),
        )
    }

    /**
     * Extracts canonical E.164 digits (without leading '+') if [rawPhone] is valid.
     */
    fun extractDigitsForWhatsApp(rawPhone: String?): String? {
        return when (val result = PhoneFormatter.normalize(rawPhone)) {
            is PhoneParseResult.Valid -> {
                val digits = result.normalized.removePrefix("+")
                if (digits.isNotEmpty() && digits.all { it in '0'..'9' }) digits else null
            }
            PhoneParseResult.Empty, PhoneParseResult.Invalid -> null
        }
    }

    internal fun buildWhatsAppUri(digits: String, draft: String): Uri {
        return Uri.Builder()
            .scheme("whatsapp")
            .authority("send")
            .appendQueryParameter("phone", digits)
            .appendQueryParameter("text", draft)
            .build()
    }

    internal fun buildWhatsAppIntent(uri: Uri, targetPackage: String?): Intent {
        return Intent(Intent.ACTION_VIEW, uri).apply {
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openWhatsAppDraft(context: Context, legalCase: LegalCase): WhatsAppLaunchResult {
        val digits = extractDigitsForWhatsApp(legalCase.phone)
            ?: return WhatsAppLaunchResult.InvalidPhoneNumber
        val draft = buildHearingDraft(context, legalCase)
        val uri = buildWhatsAppUri(digits, draft)

        val packageManager = context.packageManager
        for (pkg in WHATSAPP_PACKAGES) {
            val targeted = buildWhatsAppIntent(uri = uri, targetPackage = pkg)
            if (targeted.resolveActivity(packageManager) != null && tryStartActivity(context, targeted)) {
                return WhatsAppLaunchResult.Launched
            }
        }

        return WhatsAppLaunchResult.WhatsAppNotInstalled(draftMessage = draft)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
