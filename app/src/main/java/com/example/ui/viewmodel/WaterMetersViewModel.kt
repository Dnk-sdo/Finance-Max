package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MeterConfig
import com.example.data.UiState
import com.example.data.WaterMeterComputedRow
import com.example.data.WaterMetersRepository
import com.example.data.computeMeterHistory
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WaterMetersViewModel(
    private val repository: WaterMetersRepository
) : ViewModel() {

    val config: StateFlow<MeterConfig> = repository.config

    private val _selectedMonthId = MutableStateFlow<String?>(null)
    val selectedMonthId: StateFlow<String?> = _selectedMonthId.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val readingsState: StateFlow<UiState<List<WaterMeterComputedRow>>> = combine(
        repository.observeReadings(),
        repository.config
    ) { readings, cfg ->
        val computed = computeMeterHistory(readings, cfg)
        if (_selectedMonthId.value == null || computed.none { it.reading.id == _selectedMonthId.value }) {
            _selectedMonthId.value = computed.firstOrNull()?.reading?.id
        }
        UiState.Success(computed) as UiState<List<WaterMeterComputedRow>>
    }
        .catch { e ->
            emit(UiState.Error(e.message ?: "Не удалось загрузить показания"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val activeRow: StateFlow<WaterMeterComputedRow?> = combine(
        readingsState,
        _selectedMonthId
    ) { state, selectedId ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.reading.id == selectedId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialSeeded()
                .onSuccess { seededId ->
                    if (seededId != null && _selectedMonthId.value == null) {
                        _selectedMonthId.value = seededId
                    }
                }
                .onFailure {
                    _messages.tryEmit(it.message ?: "Ошибка инициализации счётчиков")
                }
        }
    }

    fun selectMonth(id: String) {
        _selectedMonthId.value = id
    }

    fun reloadConfigAndResetSelection() {
        _selectedMonthId.value = null
        viewModelScope.launch {
            repository.loadConfig()
        }
    }

    fun notifyCopied(label: String, valueText: String) {
        _messages.tryEmit("Скопировано $label: $valueText")
    }

    fun saveCurrentReading(
        year: Int,
        monthNumber: Int,
        coldReading: Double,
        hotReading: Double
    ) {
        viewModelScope.launch {
            repository.saveReading(year, monthNumber, coldReading, hotReading)
                .onSuccess { savedId ->
                    _selectedMonthId.value = savedId
                    _messages.tryEmit("Показания сохранены")
                }
                .onFailure {
                    _messages.tryEmit(it.message ?: "Не удалось сохранить показания")
                }
        }
    }

    fun addMonthReading(
        year: Int,
        monthNumber: Int,
        coldReading: Double,
        hotReading: Double
    ) {
        viewModelScope.launch {
            repository.saveReading(year, monthNumber, coldReading, hotReading)
                .onSuccess { savedId ->
                    _selectedMonthId.value = savedId
                    _messages.tryEmit("Месяц добавлен")
                }
                .onFailure {
                    _messages.tryEmit(it.message ?: "Не удалось добавить месяц")
                }
        }
    }

    fun deleteReading(id: String) {
        viewModelScope.launch {
            repository.deleteReading(id)
                .onSuccess {
                    if (_selectedMonthId.value == id) {
                        _selectedMonthId.value = null
                    }
                    _messages.tryEmit("Запись удалена")
                }
                .onFailure {
                    _messages.tryEmit(it.message ?: "Не удалось удалить запись")
                }
        }
    }

    fun updateConfig(newConfig: MeterConfig) {
        viewModelScope.launch {
            repository.saveConfig(newConfig)
                .onSuccess {
                    _messages.tryEmit("Настройки счётчиков обновлены")
                }
                .onFailure {
                    _messages.tryEmit(it.message ?: "Не удалось сохранить настройки")
                }
        }
    }
}
