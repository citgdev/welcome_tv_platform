package com.citg.welcome.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.InfoTile
import java.util.Locale

/** One language the app has its own text for (res/values-xx/strings.xml). */
data class AppLanguage(
    /** BCP 47 code, as the server sends it: "en", "zh", "ja"… */
    val code: String,
    /** The language's own name, so a guest can find it without reading English. */
    val nativeName: String,
) {
    val locale: Locale get() = Locale.forLanguageTag(code)

    /** The language's name in [inLanguage], e.g. "Japanese", "日语", "जापानी". */
    fun displayName(inLanguage: Locale): String =
        locale.getDisplayLanguage(inLanguage).replaceFirstChar { it.titlecase(inLanguage) }
}

object AppLanguages {

    const val DEFAULT = "en"

    /**
     * Every language with translated text in the app, in the order the picker
     * shows them. Adding one means adding a values-xx/strings.xml as well.
     * Right-to-left languages (Arabic, Hebrew) are left out: the screens are
     * laid out left to right.
     */
    val all: List<AppLanguage> = listOf(
        AppLanguage("en", "English"),
        AppLanguage("fil", "Filipino"),
        AppLanguage("zh", "中文"),
        AppLanguage("ja", "日本語"),
        AppLanguage("ko", "한국어"),
        AppLanguage("hi", "हिन्दी"),
        AppLanguage("es", "Español"),
        AppLanguage("fr", "Français"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("ru", "Русский"),
    )

    fun find(code: String): AppLanguage = all.firstOrNull { it.code == code } ?: all.first()

    /**
     * The languages this hotel offers (content.languages, in the hotel's
     * order) that the app has text for. A hotel that lists none gets them all.
     */
    fun offered(content: Content): List<AppLanguage> {
        val listed = content.languages.mapNotNull { wanted -> all.firstOrNull { it.code == wanted.code } }
        return listed.ifEmpty { all }
    }
}

/**
 * Shows everything inside it in [code]'s language: stringResource, dates and
 * the clock all follow it straight away, without restarting the activity.
 *
 * Only the resources change. The context is still the activity, so opening
 * YouTube or Netflix and loading images work as before.
 */
@Composable
fun ProvideAppLanguage(code: String, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val locale = remember(code) { AppLanguages.find(code).locale }

    val configuration = remember(baseConfiguration, locale) {
        Configuration(baseConfiguration).apply { setLocale(locale) }
    }
    val context = remember(base, configuration) { LocalizedContext(base, configuration) }

    // Text shaping picks fonts by the default locale: with it set, Japanese
    // and Chinese characters each get their own font forms.
    remember(locale) { Locale.setDefault(locale) }

    CompositionLocalProvider(
        LocalContext provides context,
        LocalConfiguration provides configuration,
    ) { content() }
}

private class LocalizedContext(base: Context, configuration: Configuration) : ContextWrapper(base) {
    private val localized: Resources = base.createConfigurationContext(configuration).resources
    override fun getResources(): Resources = localized
}

/**
 * The app's text in [code]'s language, whatever language the app is showing
 * now. The Language screen uses it to show its heading in the language under
 * the remote's focus, before the guest picks it.
 */
@Composable
fun rememberResourcesFor(code: String): Resources {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, code) {
        val locale = AppLanguages.find(code).locale
        context.createConfigurationContext(Configuration(configuration).apply { setLocale(locale) }).resources
    }
}

/** The tile in [code]'s language, where the hotel has entered one. */
fun InfoTile.inLanguage(code: String): InfoTile {
    val text = translations[code] ?: return this
    return copy(
        key = text.key ?: key,
        value = text.value ?: value,
        detail = text.detail ?: detail,
    )
}

/** The hotel's welcome line in [code], or null to use the app's own. */
fun Content.welcomeMessageIn(code: String): String? =
    welcomeMessages[code]?.takeIf { it.isNotBlank() }
        ?: welcomeMessage.takeIf { code == AppLanguages.DEFAULT && it.isNotBlank() }
