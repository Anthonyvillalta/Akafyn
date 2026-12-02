package com.finanza.core.common

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bus de eventos para sincronizar automáticamente Dashboard, Movimientos, Cuentas y Presupuestos
 * después de cada operación financiera exitosa.
 */
@Singleton
class FinancialEventsBus @Inject constructor() {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val events: SharedFlow<Unit> = _events.asSharedFlow()

    fun notifyDataChanged() {
        _events.tryEmit(Unit)
    }
}
