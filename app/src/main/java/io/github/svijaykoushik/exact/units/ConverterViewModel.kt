package io.github.svijaykoushik.exact.units

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.localization.AndroidLocaleProvider
import io.github.svijaykoushik.exact.calcunits.ConverterKey
import io.github.svijaykoushik.exact.calcunits.ConverterState
import io.github.svijaykoushik.exact.calcunits.ConverterUnit
import io.github.svijaykoushik.exact.calcunits.UnitCategory
import io.github.svijaykoushik.exact.calcunits.UnitConverter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Holds the unit converter across configuration changes. All logic is in [UnitConverter]; this turns its state into a
 * flow. Calls are made on the main thread. The converter is not remembered across process death.
 */
internal class ConverterViewModel(private val converter: UnitConverter, initialSettings: LocalizationSettings) : ViewModel() {
    private val _state = MutableStateFlow(converter.state)
    val state: StateFlow<ConverterState> = _state.asStateFlow()
    private val _settings = MutableStateFlow(initialSettings)
    val settings: StateFlow<LocalizationSettings> = _settings.asStateFlow()
    private val _decimalSeparator = MutableStateFlow(initialSettings.getDecimalSeparator())
    val decimalSeparator: StateFlow<Char> = _decimalSeparator.asStateFlow()
    private var lastLocaleData: LocaleData? = null
    val categories: List<UnitCategory> get() = converter.categories

    fun press(key: ConverterKey) { converter.press(key); publish() }
    fun swap() { converter.swap(); publish() }
    fun selectCategory(category: UnitCategory) { converter.selectCategory(category); publish() }
    fun selectFromUnit(unit: ConverterUnit) { converter.selectFromUnit(unit); publish() }
    fun selectToUnit(unit: ConverterUnit) { converter.selectToUnit(unit); publish() }

    private fun publish() { _state.value = converter.state }

    /** Refreshes [LocalizationSettings] when the device's formatting locale changes, preserving converter state. */
    fun refreshLocale(
        locale: Locale = Locale.getDefault(Locale.Category.FORMAT),
        localeDataOf: (Locale) -> LocaleData = AndroidLocaleProvider::localeData,
    ) {
        val newData = localeDataOf(locale)
        if (newData == lastLocaleData) return
        lastLocaleData = newData
        val newSettings = LocalizationSettings(newData)
        _settings.value = newSettings
        _decimalSeparator.value = newSettings.getDecimalSeparator()
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val locale = Locale.getDefault(Locale.Category.FORMAT)
            val data = AndroidLocaleProvider.localeData(locale)
            val settings = LocalizationSettings(data)
            return ConverterViewModel(UnitConverter(regionOf(locale)), settings)
                .apply { lastLocaleData = data } as T
        }
    }
}

/** The two-letter region that decides the default units; `US` when the locale names none, as upstream's default. */
internal fun regionOf(locale: Locale): String = locale.country.uppercase(Locale.ROOT).ifEmpty { "US" }
