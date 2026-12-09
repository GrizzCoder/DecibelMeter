package com.example.decibelmeter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.decibelmeter.audio.AudioDecibelMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DecibelUiState(
    val currentDb: Float = 0f,
    val minDb: Float? = null,
    val avgDb: Float? = null,
    val maxDb: Float? = null,
    val isMonitoring: Boolean = false,
    val errorMessage: String? = null
)

class DecibelViewModel(
    private val monitor: AudioDecibelMonitor = AudioDecibelMonitor()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DecibelUiState())
    val uiState: StateFlow<DecibelUiState> = _uiState.asStateFlow()

    private var monitorJob: Job? = null
    private var sampleSum: Double = 0.0
    private var sampleCount: Long = 0L

    fun startMonitoring() {
        if (monitorJob?.isActive == true) return

        _uiState.update { it.copy(isMonitoring = true, errorMessage = null) }
        monitorJob = viewModelScope.launch {
            monitor.observeDecibels()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isMonitoring = false,
                            errorMessage = throwable.message ?: "音频采集异常"
                        )
                    }
                }
                .collect { db ->
                    sampleSum += db
                    sampleCount += 1
                    val avg = (sampleSum / sampleCount).toFloat()

                    _uiState.update { state ->
                        val newMin = state.minDb?.let { minOf(it, db) } ?: db
                        val newMax = state.maxDb?.let { maxOf(it, db) } ?: db
                        state.copy(
                            currentDb = db,
                            minDb = newMin,
                            avgDb = avg,
                            maxDb = newMax
                        )
                    }
                }
        }
    }

    fun pauseMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
        _uiState.update { it.copy(isMonitoring = false) }
    }

    fun toggleMonitoring() {
        if (_uiState.value.isMonitoring) {
            pauseMonitoring()
        } else {
            startMonitoring()
        }
    }

    fun resetStats() {
        sampleSum = 0.0
        sampleCount = 0L
        _uiState.update { state ->
            state.copy(
                currentDb = if (state.isMonitoring) state.currentDb else 0f,
                minDb = null,
                avgDb = null,
                maxDb = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        monitorJob?.cancel()
    }
}
