package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaPermissionPolicyTest {
    @Test
    fun onlyStoresUrisWithPersistedOrNewlyGrantedAccess() {
        val attempted = mutableListOf<String>()
        val result = MediaPermissionPolicy.select(
            selectedUris = listOf("saved", "already-granted", "new-granted", "denied", "new-granted"),
            savedUris = setOf("saved"),
            persistedUris = setOf("already-granted"),
            persistPermission = { uri ->
                attempted.add(uri)
                uri == "new-granted"
            }
        )

        assertEquals(listOf("already-granted", "new-granted"), result.acceptedUris)
        assertEquals(1, result.failedCount)
        assertEquals(listOf("new-granted", "denied"), attempted)
    }
}
