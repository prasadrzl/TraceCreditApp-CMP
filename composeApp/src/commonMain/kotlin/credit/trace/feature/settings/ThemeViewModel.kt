package credit.trace.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import credit.trace.domain.model.ThemeMode
import credit.trace.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The one preference the root composable needs before it can draw anything. */
class ThemeViewModel(private val settings: SettingsRepository) : ViewModel() {

    val mode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    fun setMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }
}
