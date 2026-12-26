package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerRoutineSyncPolicyTest {
    @Test
    fun selectsOnlyLocalRoutinesWithoutCloudIds() {
        val localPending = PlayerRoutineSyncState("local-1", null)
        val localPendingBlankId = PlayerRoutineSyncState("local-2", "")
        val alreadySynced = PlayerRoutineSyncState("local-3", "cloud-3")
        val invalidLocalId = PlayerRoutineSyncState("", null)

        assertEquals(
            listOf(localPending, localPendingBlankId),
            PlayerRoutineSyncPolicy.pendingUploads(
                listOf(localPending, localPendingBlankId, alreadySynced, invalidLocalId)
            )
        )
    }
}
