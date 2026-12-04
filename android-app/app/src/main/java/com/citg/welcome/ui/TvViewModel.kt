package com.citg.welcome.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.citg.welcome.data.DeviceStore
import com.citg.welcome.data.model.Folio
import com.citg.welcome.data.model.TvState
import com.citg.welcome.data.repo.FolioResult
import com.citg.welcome.data.repo.RoomUi
import com.citg.welcome.data.repo.TvRepository
import com.citg.welcome.ui.screens.pin.PIN_LENGTH
import com.citg.welcome.ui.screens.pin.PinError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which screen the remote is on. Welcome vs Vacant is decided by the server. */
enum class Screen { Home, Pin, Bill, Info }

data class UiState(
    val screen: Screen = Screen.Home,
    val pin: String = "",
    val pinError: PinError = PinError.None,
    val folio: Folio? = null,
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

    /** Counts down 3 minutes of no key presses on the PIN and Bill screens. */
    private var idleJob: Job? = null

    init {
        viewModelScope.launch {
            var wasOccupied = repository.room.value.state.isOccupied
            repository.room.collect { room ->
                // A guest who checks out while the bill is open must not keep seeing it.
                val onGuestScreen = _ui.value.screen == Screen.Pin || _ui.value.screen == Screen.Bill
                if (onGuestScreen && !room.state.isOccupied) goHome()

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

    fun openBill() {
        _ui.update { it.copy(screen = Screen.Pin, pin = "", pinError = PinError.None, folio = null) }
        restartIdleTimer()
    }

    fun openInfo() {
        _ui.update { it.copy(screen = Screen.Info) }
    }

    /** Back / Home. Clears anything the previous guest might have left on screen. */
    fun goHome() {
        idleJob?.cancel()
        idleJob = null
        _ui.update {
            it.copy(screen = Screen.Home, pin = "", pinError = PinError.None, folio = null)
        }
    }

    // --- PIN --------------------------------------------------------------

    fun onPinDigit(digit: Char) {
        val current = _ui.value
        if (current.pinError == PinError.Locked) return
        if (current.pin.length >= PIN_LENGTH) return

        val next = current.pin + digit
        _ui.update { it.copy(pin = next, pinError = PinError.None) }
        restartIdleTimer()

        if (next.length == PIN_LENGTH) submitPin(next)
    }

    fun onPinDelete() {
        _ui.update { it.copy(pin = it.pin.dropLast(1), pinError = PinError.None) }
        restartIdleTimer()
    }

    private fun submitPin(pin: String) {
        viewModelScope.launch {
            when (val result = repository.folio(pin)) {
                is FolioResult.Ok -> _ui.update {
                    it.copy(screen = Screen.Bill, folio = result.folio, pin = "", pinError = PinError.None)
                }
                FolioResult.WrongPin -> _ui.update {
                    it.copy(pin = "", pinError = PinError.Wrong)
                }
                FolioResult.Locked -> _ui.update {
                    it.copy(pin = "", pinError = PinError.Locked)
                }
                FolioResult.Offline -> _ui.update {
                    it.copy(pin = "", pinError = PinError.Offline)
                }
            }
            restartIdleTimer()
        }
    }

    // --- language ---------------------------------------------------------

    /** Switches the app's text at once and remembers it across restarts. */
    fun selectLanguage(code: String) {
        val language = AppLanguages.find(code).code
        deviceStore.languageCode = language
        _ui.update { it.copy(languageCode = language) }
    }

    // --- idle timeout -----------------------------------------------------

    /**
     * Plan section 4: the PIN and Bill screens return to Welcome after three
     * minutes with no key press, so a bill is never left on a TV.
     */
    private fun restartIdleTimer() {
        idleJob?.cancel()
        idleJob = viewModelScope.launch {
            delay(IDLE_TIMEOUT_MS)
            goHome()
        }
    }

    companion object {
        const val IDLE_TIMEOUT_MS = 3 * 60 * 1000L

        fun factory(repository: TvRepository, deviceStore: DeviceStore) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvViewModel(repository, deviceStore) as T
            }
    }
}
