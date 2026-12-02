package com.finanza.core.common

/**
 * Estado unificado para operaciones asíncronas y pantallas (Loading, Success, Error, Empty).
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(
        val message: String,
        val errorCode: String? = null,
        val fieldErrors: Map<String, String> = emptyMap()
    ) : UiState<Nothing>
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : AppResult<T>
    data class Error(
        val message: String,
        val errorCode: String? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
        val httpStatus: Int? = null
    ) : AppResult<Nothing>
}
