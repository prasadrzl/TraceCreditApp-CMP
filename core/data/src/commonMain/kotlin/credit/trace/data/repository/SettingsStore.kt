package credit.trace.data.repository

import com.russhwolf.settings.Settings
import credit.trace.domain.model.ThemeMode
import credit.trace.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferences over multiplatform-settings: SharedPreferences on Android, NSUserDefaults on iOS. */
class SettingsStore(private val settings: Settings) : SettingsRepository {

    private val _themeMode = MutableStateFlow(
        settings.getStringOrNull(KEY_THEME)?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
            ?: ThemeMode.SYSTEM,
    )
    override val themeMode: Flow<ThemeMode> = _themeMode.asStateFlow()

    override suspend fun setThemeMode(mode: ThemeMode) {
        settings.putString(KEY_THEME, mode.name)
        _themeMode.value = mode
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
    }
}
