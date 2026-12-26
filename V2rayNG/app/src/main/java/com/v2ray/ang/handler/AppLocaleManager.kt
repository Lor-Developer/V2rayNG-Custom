package com.v2ray.ang.handler

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.os.ConfigurationCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.Language

/**
 * Forces Persian as the active application locale until additional languages are enabled.
 */
object AppLocaleManager {

    private val defaultLanguage: Language = Language.PERSIAN

    fun initialize(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Api33.preparePersianLocale(context)
        } else {
            initializeCompat(context)
        }
    }

    fun onActivityCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Api33.ensurePersianLocale(context)
        } else {
            val current = Language.fromLanguageTag(
                AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag()
            )
            if (current != defaultLanguage) {
                AppCompatDelegate.setApplicationLocales(defaultLanguage.toLocaleList())
            }
            persistLegacyPreference(defaultLanguage)
        }
    }

    fun setApplicationLanguage(languageCode: String) {
        val requested = Language.fromCode(languageCode)
        val target = if (requested == Language.PERSIAN) requested else defaultLanguage
        persistLegacyPreference(target)
        AppCompatDelegate.setApplicationLocales(target.toLocaleList())
    }

    fun localizedContext(context: Context): Context {
        val localizedContext = ContextCompat.getContextForLanguage(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || localizedContext !== context) {
            val tag = localizedContext.resources.configuration.locales[0]?.toLanguageTag()
            if (Language.fromLanguageTag(tag) == defaultLanguage) {
                return localizedContext
            }
        }

        val language = storedLanguage()
        val configuration = Configuration(context.resources.configuration)
        ConfigurationCompat.setLocales(configuration, language.toLocaleList())
        return context.createConfigurationContext(configuration)
    }

    private fun initializeCompat(context: Context) {
        val storedLocales = LocaleManagerCompat.getApplicationLocales(context)
        val current = Language.fromLanguageTag(storedLocales.get(0)?.toLanguageTag())
        if (storedLocales.isEmpty || current != defaultLanguage) {
            AppCompatDelegate.setApplicationLocales(defaultLanguage.toLocaleList())
        }
        persistLegacyPreference(defaultLanguage)
    }

    private fun storedLanguage(): Language {
        val saved = MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE) ?: defaultLanguage.code
        val parsed = Language.fromCode(saved)
        return if (parsed == Language.PERSIAN) parsed else defaultLanguage
    }

    private fun persistLegacyPreference(language: Language) {
        val target = if (language == Language.PERSIAN) language else defaultLanguage
        val current = MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE)
        if (current != target.code) {
            MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE, target.code)
            SettingsChangeManager.notifySettingChanged(AppConfig.PREF_LANGUAGE)
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private object Api33 {
        fun preparePersianLocale(context: Context) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val current = Language.fromLanguageTag(
                localeManager.applicationLocales.get(0)?.toLanguageTag()
            )
            if (current != defaultLanguage) {
                localeManager.applicationLocales = android.os.LocaleList(
                    requireNotNull(defaultLanguage.locale)
                )
            }
            persistLegacyPreference(defaultLanguage)
        }

        fun ensurePersianLocale(context: Context) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val current = Language.fromLanguageTag(
                localeManager.applicationLocales.get(0)?.toLanguageTag()
            )
            if (current != defaultLanguage) {
                AppCompatDelegate.setApplicationLocales(defaultLanguage.toLocaleList())
            }
            persistLegacyPreference(defaultLanguage)
            if (!MmkvManager.decodeSettingsBool(AppConfig.PREF_APP_LOCALE_MIGRATED, false)) {
                MmkvManager.encodeSettings(AppConfig.PREF_APP_LOCALE_MIGRATED, true)
            }
        }
    }
}
