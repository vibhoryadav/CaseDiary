package com.casediary.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.casediary.app.domain.model.LegalCase

sealed interface WhatsAppLaunchResult {
    data object Launched : WhatsAppLaunchResult
    data class WhatsAppNotInstalled(val draftMessage: String) : WhatsAppLaunchResult
    data object InvalidPhoneNumber : WhatsAppLaunchResult
}

object WhatsAppHelper {

    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

    /**
     * Builds a concise client message draft containing only scheduling fields,
     * intentionally excluding advocate-only internal case notes.
     */
    fun buildHearingDraft(legalCase: LegalCase): String {
        val dateText = DateFormatters.formatDisplayDate(legalCase.nextDate)
        return if (legalCase.isClosed) {
            "Hello ${legalCase.clientName}, update regarding your case ${legalCase.title} (${legalCase.caseNumber}) before ${legalCase.court}."
        } else {
            "Hello ${legalCase.clientName}, reminder for your hearing in ${legalCase.title} (${legalCase.caseNumber}) before ${legalCase.court} on $dateText."
        }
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
        val draft = buildHearingDraft(legalCase)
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
