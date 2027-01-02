package com.futbolpro.app

internal data class PlayerRoutineSyncState(val localId: String, val cloudId: String?)

internal object PlayerRoutineSyncPolicy {
    fun pendingUploads(routines: List<PlayerRoutineSyncState>): List<PlayerRoutineSyncState> =
        routines.filter { it.localId.isNotBlank() && it.cloudId.isNullOrBlank() }
}
