package com.example.ui.i18n

import android.content.Context
import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    MY("my", "မြန်မာ"),
    EN("en", "English");

    val isEnglish: Boolean get() = this == EN

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code.equals("en", ignoreCase = true)) EN else MY
    }
}

object LanguagePrefs {
    private const val PREFS_NAME = "spandama_prefs"
    private const val KEY_LANG = "app_language"

    fun load(context: Context): AppLanguage {
        val code = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG, AppLanguage.MY.code)
        return AppLanguage.fromCode(code)
    }

    fun save(context: Context, lang: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, lang.code)
            .apply()
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.MY }
