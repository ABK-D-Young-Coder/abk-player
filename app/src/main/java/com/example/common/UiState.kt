package com.example.common

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MediaPermissionState {
    UNKNOWN,
    GRANTED,
    PARTIALLY_GRANTED,
    DENIED
}
