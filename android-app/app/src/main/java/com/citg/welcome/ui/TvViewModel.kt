package com.citg.welcome.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.citg.welcome.data.DeviceStore
import com.citg.welcome.data.model.TvState
import com.citg.welcome.data.repo.RoomUi
import com.citg.welcome.data.repo.TvRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which screen the remote is on. Welcome vs Vacant is decided by the server. */
enum class Screen { Home, Info }

data class UiState(
    val screen: Screen = Screen.Home,
    val languageCode: String = "en",
)

class TvViewModel(
    private val repository: TvRepository,
    private val deviceStore: DeviceStore,
) : ViewModel() {

    val room: StateFlow<RoomUi> = repository.room

    // The app always opens on the home screen (Welcome or Vacant). There is no
    // setup screen: the box registers itself in the background (TvRepository).
    private val _ui = MutableStateFlow(UiState(languageCode = AppLanguages.find(deviceStore.languageCode).code))
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            var wasOccupied = repository.room.value.state.isOccupied
            repository.room.collect { room ->
                // The next guest starts in English, not in the last guest's
                // language. Only a real check-out counts: a server that has
                // gone quiet also shows Vacant, but the guest is still there.
                val checkedOut = wasOccupied && room.state.state == TvState.VACANT && room.state != TvState.Unknown
                if (checkedOut) selectLanguage(AppLanguages.DEFAULT)
                wasOccupied = room.state.isOccupied
            }
        }
    }

    // --- navigation -------------------------------------------------------

    fun openInfo() {
        _ui.update { it.copy(screen = Screen.Info) }
    }

    /** Back / Home. */
    fun goHome() {
        _ui.update { it.copy(screen = Screen.Home) }
    }

    // --- language ---------------------------------------------------------

    /** Switches the app's text at once and remembers it across restarts. */
    fun selectLanguage(code: String) {
        val language = AppLanguages.find(code).code
        deviceStore.languageCode = language
        _ui.update { it.copy(languageCode = language) }
    }

    companion object {
        fun factory(repository: TvRepository, deviceStore: DeviceStore) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvViewModel(repository, deviceStore) as T
            }
    }
}
