package com.ferrea.core.locale

import android.content.Context
import android.provider.Settings
import android.text.format.DateFormat
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import com.ferrea.R
import com.ferrea.domain.text.Words
import java.util.Locale

/** The language choice in Settings. [tag] is empty for "follow the phone". */
enum class AppLanguage(val tag: String) { SYSTEM(""), ENGLISH("en"), ITALIAN("it") }

/**
 * Two locales, on purpose. The app language only picks the words, month and day names included.
 * Numbers, date order, the clock and the default weight unit follow the phone ([phone]), whatever
 * the language is.
 */
object AppLocale {
    @Volatile
    private var localized: Context? = null

    /** The phone's own locale, not affected by the app language. */
    @Volatile
    var phone: Locale = Locale.getDefault()
        private set

    /** The language actually on screen: English when the phone's language has no translation. */
    @Volatile
    var text: Locale = Locale.getDefault()
        private set

    /** A context whose resources are in the app language, for code outside the activity. */
    val context: Context
        get() = checkNotNull(localized) { "AppLocale.init has not run" }

    /**
     * Stored by AppCompat (by Android itself from 13 on, where it also shows in system settings),
     * so it is not part of AppSettings. Setting it recreates the activity.
     */
    var language: AppLanguage
        get() {
            val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            return AppLanguage.entries.firstOrNull { it.tag.isNotEmpty() && tags.startsWith(it.tag) }
                ?: AppLanguage.SYSTEM
        }
        set(value) = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(value.tag))

    fun init(app: Context) {
        update(app, ContextCompat.getContextForLanguage(app))
        Words.source = ResourcePhraseSource { context }
        Words.numberLocale = { phone }
    }

    /** The activity's configuration is the freshest one after a language change. */
    fun onActivityCreated(activity: Context) {
        update(activity, activity.applicationContext.createConfigurationContext(activity.resources.configuration))
    }

    /** The phone's 12/24-hour switch, or the habit of its region when the switch was never touched. */
    fun phoneUses24Hour(context: Context): Boolean {
        val chosen = Settings.System.getString(context.contentResolver, Settings.System.TIME_12_24)
        if (chosen != null) return chosen == "24"
        return DateFormat.getBestDateTimePattern(phone, "jm").contains('H')
    }

    private fun update(source: Context, strings: Context) {
        phone = LocaleManagerCompat.getSystemLocales(source)[0] ?: Locale.getDefault()
        localized = strings
        val language = strings.getString(R.string.language_tag)
        text = if (phone.language == language) phone else Locale.forLanguageTag(language)
    }
}

/** For code outside composables; composables use `stringResource`. */
fun appString(@StringRes id: Int, vararg args: Any): String =
    if (args.isEmpty()) AppLocale.context.getString(id) else AppLocale.context.getString(id, *args)

fun appPlural(@PluralsRes id: Int, quantity: Int, vararg args: Any): String =
    AppLocale.context.resources.getQuantityString(id, quantity, *args)
