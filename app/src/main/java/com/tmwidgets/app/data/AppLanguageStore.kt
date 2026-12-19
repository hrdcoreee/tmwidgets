package com.tmwidgets.app.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

enum class AppLanguage(val id: String) {
    SYSTEM("system"),
    EN("en"),
    RU("ru");

    companion object {
        fun fromId(id: String?): AppLanguage =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

object AppLanguageStore {
    private const val PREFS_NAME = "tmwidgets_lang_prefs"
    private const val KEY_LANG = "app_language"

    fun getLanguage(context: Context): AppLanguage {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromId(prefs.getString(KEY_LANG, AppLanguage.SYSTEM.id))
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, language.id)
            .apply()
    }

    fun resolveLocale(context: Context): Locale = when (getLanguage(context)) {
        AppLanguage.EN -> Locale.ENGLISH
        AppLanguage.RU -> Locale.forLanguageTag("ru")
        AppLanguage.SYSTEM -> Locale.getDefault()
    }

    fun isRussian(context: Context): Boolean =
        resolveLocale(context).language.equals("ru", ignoreCase = true)

    fun wrapContext(base: Context): Context {
        val lang = getLanguage(base)
        if (lang == AppLanguage.SYSTEM) return base
        val locale = if (lang == AppLanguage.RU) Locale.forLanguageTag("ru") else Locale.ENGLISH
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
        }
        return base.createConfigurationContext(config)
    }
}
