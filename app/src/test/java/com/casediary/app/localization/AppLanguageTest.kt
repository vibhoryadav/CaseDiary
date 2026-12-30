package com.casediary.app.localization

import androidx.core.os.LocaleListCompat
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {

    @Test
    fun fromLanguageTagMapsHindiAndDefaultsOtherTagsToEnglish() {
        assertEquals(AppLanguage.HINDI, AppLanguage.fromLanguageTag("hi"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromLanguageTag("hi-IN"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromLanguageTag("HI_IN"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag("en-IN"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag("  "))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag("fr"))
    }

    @Test
    fun fromLocaleListSelectsFirstSupportedLanguageAcrossMixedLocaleLists() {
        assertEquals(
            AppLanguage.HINDI,
            AppLanguage.fromLocaleList(LocaleListCompat.forLanguageTags("mr-IN,hi-IN")),
        )
        assertEquals(
            AppLanguage.ENGLISH,
            AppLanguage.fromLocaleList(LocaleListCompat.forLanguageTags("fr-FR,en-IN,hi-IN")),
        )
        assertEquals(
            AppLanguage.ENGLISH,
            AppLanguage.fromLocaleList(LocaleListCompat.forLanguageTags("mr-IN,ta-IN")),
        )
        assertEquals(
            AppLanguage.ENGLISH,
            AppLanguage.fromLocaleList(LocaleListCompat.getEmptyLocaleList()),
        )
    }
}
