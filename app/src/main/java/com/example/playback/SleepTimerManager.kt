package com.example.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val totalDurationMs: Long = 0L,
    val remainingMs: Long = 0L
)

class SleepTimerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    fun startTimer(minutes: Int, onExpired: () -> Unit) {
        val safeMinutes = minutes.coerceAtLeast(1)
        val totalMs = safeMinutes * 60_000L
        timerJob?.cancel()
        _state.value = SleepTimerState(
            isActive = true,
            totalDurationMs = totalMs,
            remainingMs = totalMs
        )
        timerJob = scope.launch {
            val endTime = System.currentTimeMillis() + totalMs
            while (true) {
                val remaining = endTime - System.currentTimeMillis()
                if (remaining <= 0L) {
                    _state.value = SleepTimerState()
                    onExpired()
                    break
                }
                _state.value = _state.value.copy(remainingMs = remaining)
                delay(500L)
            }
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
        _state.value = SleepTimerState()
    }
}
