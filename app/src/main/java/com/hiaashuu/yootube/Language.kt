package com.hiaashuu.yootube

import android.app.Activity
import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

object AppLanguage {

    class Choice(val tag: String, val name: String)

    val choices = listOf(
        Choice("en", "English"),
        Choice("es", "Español"),
        Choice("pt", "Português"),
        Choice("fr", "Français"),
        Choice("de", "Deutsch"),
        Choice("it", "Italiano"),
        Choice("pl", "Polski"),
        Choice("id", "Bahasa Indonesia"),
        Choice("tr", "Türkçe"),
        Choice("vi", "Tiếng Việt"),
        Choice("ru", "Русский"),
        Choice("ar", "العربية"),
        Choice("hi", "हिन्दी"),
        Choice("ja", "日本語"),
    )

    private const val PREFS = "language"
    private const val KEY_TAG = "tag"

    private lateinit var app: Application

    var picked by mutableStateOf("")
        private set

    private var pickedResources: Resources? = null

    fun init(application: Application) {
        app = application
        refresh()
    }

    fun refresh() {
        picked = if (Build.VERSION.SDK_INT >= 33) {
            app.getSystemService(LocaleManager::class.java)?.applicationLocales?.get(0)?.toLanguageTag().orEmpty()
        } else {
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TAG, "").orEmpty()
        }
        applyBelow33()
    }

    fun pick(activity: Activity, tag: String) {
        if (tag == picked) return
        picked = tag
        if (Build.VERSION.SDK_INT >= 33) {

            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_TAG, tag).apply()
            applyBelow33()
            activity.recreate()
        }
    }

    val pickedChoice: String
        get() = choices.firstOrNull { Locale.forLanguageTag(it.tag).language == Locale.forLanguageTag(picked).language }?.tag.orEmpty()

    val locale: Locale
        get() = resources.configuration.locales[0] ?: Locale.getDefault()

    val phoneLocale: Locale get() = Resources.getSystem().configuration.locales[0] ?: Locale.US

    val webTag: String get() = locale.toLanguageTag()

    val resources: Resources get() = pickedResources ?: app.resources

    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TAG, "").orEmpty()
        if (tag.isEmpty()) return base
        return base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocales(LocaleList.forLanguageTags(tag)) })
    }

    private fun applyBelow33() {
        if (Build.VERSION.SDK_INT >= 33) return
        val tag = picked
        if (tag.isEmpty()) {
            pickedResources = null
            Locale.setDefault(phoneLocale)
        } else {
            val locales = LocaleList.forLanguageTags(tag)
            pickedResources = app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocales(locales) }).resources
            Locale.setDefault(locales[0])
        }
    }
}

fun str(@StringRes id: Int, vararg args: Any): String = AppLanguage.resources.getString(id, *args)

fun plural(@PluralsRes id: Int, count: Long, vararg args: Any): String =
    AppLanguage.resources.getQuantityString(id, pluralQuantity(count), *args)

fun pluralQuantity(count: Long): Int = when {
    count < 0 -> 0
    count <= Int.MAX_VALUE -> count.toInt()
    else -> (count % 1_000_000_000).toInt() + 1_000_000_000
}
