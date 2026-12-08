package com.example.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process bridge between [PlaybackService] (MediaSessionService) and UI/audio enhancement managers.
 */
object PlaybackBridge {
    private val _audioSessionId = MutableStateFlow(0)
    val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val _serviceErrors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val serviceErrors: SharedFlow<String> = _serviceErrors.asSharedFlow()

    fun updateAudioSessionId(sessionId: Int) {
        if (sessionId > 0) {
            _audioSessionId.value = sessionId
        }
    }

    fun emitError(message: String) {
        _serviceErrors.tryEmit(message)
    }
}
