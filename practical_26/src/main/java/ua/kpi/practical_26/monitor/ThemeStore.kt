package ua.kpi.practical_26.monitor

import android.content.Context

/** Режим теми, який обирає користувач. */
enum class ThemeMode(val title: String) { SYSTEM("Як у системі"), LIGHT("Світла"), DARK("Темна") }

/** Збереження вибору теми між запусками (SharedPreferences). */
interface ThemeStore {
    fun load(): ThemeMode
    fun save(mode: ThemeMode)
}

class PrefsThemeStore(context: Context) : ThemeStore {
    private val prefs = context.getSharedPreferences("ui_settings", Context.MODE_PRIVATE)
    override fun load() = runCatching { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name)!!) }.getOrDefault(ThemeMode.SYSTEM)
    override fun save(mode: ThemeMode) = prefs.edit().putString("theme", mode.name).apply()
}

class MemoryThemeStore(private var mode: ThemeMode = ThemeMode.LIGHT) : ThemeStore {
    override fun load() = mode
    override fun save(mode: ThemeMode) { this.mode = mode }
}
