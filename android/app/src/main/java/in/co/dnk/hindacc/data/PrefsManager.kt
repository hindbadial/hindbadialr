package `in`.co.dnk.hindacc.data

import android.content.Context
import `in`.co.dnk.hindacc.model.ApiMode
import `in`.co.dnk.hindacc.model.AppFontScale

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("hindacc_prefs", Context.MODE_PRIVATE)

    var isDarkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", false)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var fontScale: AppFontScale
        get() = AppFontScale.fromName(prefs.getString("font_scale", AppFontScale.M.name))
        set(value) = prefs.edit().putString("font_scale", value.name).apply()

    var apiMode: ApiMode
        get() = ApiMode.fromName(prefs.getString("api_mode", ApiMode.LIVE.name))
        set(value) = prefs.edit().putString("api_mode", value.name).apply()

    var apiUrl: String
        get() = prefs.getString("api_url", DEFAULT_API_URL) ?: DEFAULT_API_URL
        set(value) = prefs.edit().putString("api_url", value.trim()).apply()

    var runningBalance: Boolean
        get() = prefs.getBoolean("running_balance", true)
        set(value) = prefs.edit().putBoolean("running_balance", value).apply()

    companion object {
        const val DEFAULT_API_URL = "https://a.dnk.co.in/api.php"
    }
}
