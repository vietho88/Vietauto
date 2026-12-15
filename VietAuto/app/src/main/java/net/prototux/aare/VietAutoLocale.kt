package net.prototux.aare

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** Vietnamese is the product language; never changes the phone's system-wide language. */
object VietAutoLocale {
    private val vietnamese = Locale.forLanguageTag("vi-VN")

    fun context(base: Context): Context {
        Locale.setDefault(vietnamese)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(vietnamese)
        configuration.setLayoutDirection(vietnamese)
        return base.createConfigurationContext(configuration)
    }

    fun apply(context: Context) {
        Locale.setDefault(vietnamese)
        if (Build.VERSION.SDK_INT >= 33) {
            val manager = context.getSystemService(LocaleManager::class.java)
            if (manager.applicationLocales.toLanguageTags() != "vi-VN") manager.applicationLocales = LocaleList.forLanguageTags("vi-VN")
        }
    }
}
