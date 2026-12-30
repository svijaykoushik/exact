package io.github.svijaykoushik.exact.shell

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import io.github.svijaykoushik.exact.localization.AndroidLocaleProvider
import io.github.svijaykoushik.exact.sounds.KeySounds
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.session.CalculatorSession
import io.github.svijaykoushik.exact.calccore.session.CalculatorState
import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.calccore.session.Radix
import io.github.svijaykoushik.exact.calccore.session.WordSize
import io.github.svijaykoushik.exact.calccore.session.SessionMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Remembers the key sound choice and the mode last used: the session mode, and whether the converter was the one open (the converter is not a
 * session mode; the session mode then stays the last calculator mode).
 */
internal interface ModeStore {
    fun load(): SessionMode
    fun save(mode: SessionMode)
    fun loadConverter(): Boolean = false
    fun saveConverter(open: Boolean) {}
    fun loadKeySounds(): KeySounds = KeySounds.Off
    fun saveKeySounds(sounds: KeySounds) {}
}

internal class PreferencesModeStore(context: Context) : ModeStore {
    private val prefs = context.getSharedPreferences("calculator", Context.MODE_PRIVATE)
    override fun load(): SessionMode = prefs.getString("mode", null)?.let { name -> SessionMode.values().firstOrNull { it.name == name } } ?: SessionMode.Standard
    override fun save(mode: SessionMode) = prefs.edit().putString("mode", mode.name).apply()
    override fun loadConverter(): Boolean = prefs.getBoolean("converter", false)
    override fun saveConverter(open: Boolean) = prefs.edit().putBoolean("converter", open).apply()
    override fun loadKeySounds(): KeySounds = prefs.getString("keySounds", null)?.let { name -> KeySounds.entries.firstOrNull { it.name == name } } ?: KeySounds.Off
    override fun saveKeySounds(sounds: KeySounds) = prefs.edit().putString("keySounds", sounds.name).apply()
}

internal enum class UiMessage { PasteRejected }

/**
 * Holds the calculation across configuration changes. All logic is in [CalculatorSession]; this only turns its states
 * into a flow and tells the screen the one thing it must say (a rejected paste). Calls are made on the main thread.
 */
internal class CalculatorViewModel(
    private val session: CalculatorSession,
    private val store: ModeStore,
    initialDecimalSeparator: Char = '.',
) : ViewModel() {
    private val _state = MutableStateFlow(session.state)
    val state: StateFlow<CalculatorState> = _state.asStateFlow()
    private val _decimalSeparator = MutableStateFlow(initialDecimalSeparator)
    val decimalSeparator: StateFlow<Char> = _decimalSeparator.asStateFlow()
    private var lastLocaleData: LocaleData? = null
    private val _appMode = MutableStateFlow(if (store.loadConverter()) AppMode.Converter else AppMode.of(session.state.mode))
    /** The mode shown: a session mode, or the converter. */
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()
    private val _keySounds = MutableStateFlow(store.loadKeySounds())
    val keySounds: StateFlow<KeySounds> = _keySounds.asStateFlow()
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    fun press(key: Key) { _state.value = session.press(key) }
    fun setMode(mode: SessionMode) {
        store.save(mode)
        store.saveConverter(false)
        _state.value = session.setMode(mode)
        _appMode.value = AppMode.of(mode)
    }
    /** Shows the converter; the calculation, memory and history of the session are left as they are. */
    fun openConverter() {
        store.saveConverter(true)
        _appMode.value = AppMode.Converter
    }
    fun setAppMode(mode: AppMode) {
        val session = mode.session
        if (session == null) openConverter() else setMode(session)
    }
    fun setKeySounds(sounds: KeySounds) {
        store.saveKeySounds(sounds)
        _keySounds.value = sounds
    }
    fun copyValue(): String = session.copyValue()
    fun paste(text: String) {
        val result = session.paste(text)
        _state.value = result.state
        if (!result.accepted) _messages.tryEmit(UiMessage.PasteRejected)
    }
    fun setRadix(radix: Radix) { _state.value = session.setRadix(radix) }
    fun setWordSize(size: WordSize) { _state.value = session.setWordSize(size) }
    fun toggleBit(index: Int) { _state.value = session.toggleBit(index) }
    fun memorize() { _state.value = session.memorize() }
    fun memoryLoad(i: Int) { _state.value = session.memoryLoad(i) }
    fun memoryAdd(i: Int) { _state.value = session.memoryAdd(i) }
    fun memorySubtract(i: Int) { _state.value = session.memorySubtract(i) }
    fun memoryClear(i: Int) { _state.value = session.memoryClear(i) }
    fun memoryClearAll() { _state.value = session.memoryClearAll() }
    fun selectHistory(i: Int) { _state.value = session.selectHistory(i) }
    fun deleteHistory(i: Int) { _state.value = session.deleteHistory(i) }
    fun clearHistory() { _state.value = session.clearHistory() }

    /** Refreshes [LocalizationSettings] when the device's formatting locale changes, preserving session state. */
    fun refreshLocale(
        locale: Locale = Locale.getDefault(Locale.Category.FORMAT),
        localeDataOf: (Locale) -> LocaleData = AndroidLocaleProvider::localeData,
    ) {
        val newData = localeDataOf(locale)
        if (newData == lastLocaleData) return
        lastLocaleData = newData
        val newSettings = LocalizationSettings(newData)
        _state.value = session.updateSettings(newSettings)
        _decimalSeparator.value = newSettings.getDecimalSeparator()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val store = PreferencesModeStore(context.applicationContext)
            val data = AndroidLocaleProvider.localeData(Locale.getDefault(Locale.Category.FORMAT))
            val settings = LocalizationSettings(data)
            return CalculatorViewModel(CalculatorSession(settings, store.load()), store, settings.getDecimalSeparator())
                .apply { lastLocaleData = data } as T
        }
    }
}

/** The operator waiting in the expression, from its text (the engine writes `+`, `-`, `×`, `÷` between spaces). */
internal fun pendingOperator(expressionText: String): Key? = when {
    expressionText.endsWith(" + ") -> Key.Add
    expressionText.endsWith(" - ") -> Key.Subtract
    expressionText.endsWith(" \u00d7 ") -> Key.Multiply
    expressionText.endsWith(" \u00f7 ") -> Key.Divide
    else -> null
}
