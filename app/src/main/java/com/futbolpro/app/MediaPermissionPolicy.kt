package com.futbolpro.app

internal data class MediaSelectionResult(
    val acceptedUris: List<String>,
    val failedCount: Int
)

internal object MediaPermissionPolicy {
    fun select(
        selectedUris: List<String>,
        savedUris: Set<String>,
        persistedUris: Set<String>,
        persistPermission: (String) -> Boolean
    ): MediaSelectionResult {
        val accepted = mutableListOf<String>()
        var failed = 0
        selectedUris.distinct().forEach { uri ->
            if (uri in savedUris) return@forEach
            if (uri in persistedUris || persistPermission(uri)) {
                accepted.add(uri)
            } else {
                failed++
            }
        }
        return MediaSelectionResult(accepted, failed)
    }
}
