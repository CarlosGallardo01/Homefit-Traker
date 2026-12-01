package com.carlos.homefittraker.utils

import com.carlos.homefittraker.data.AppSettingsStore
import java.util.Locale

object UiTranslator {
    fun isEnglish(): Boolean {
        val lang = AppSettingsStore.appLanguage
        return lang == "en" || (lang == "default" && Locale.getDefault().language.lowercase().startsWith("en"))
    }

    fun tr(es: String, en: String): String {
        return if (isEnglish()) en else es
    }
}

fun String.tr(en: String): String = UiTranslator.tr(this, en)
