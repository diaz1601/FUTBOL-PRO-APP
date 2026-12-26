package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileBootstrapPolicyTest {
    @Test
    fun createsCloudProfileForNewSignupWithoutExistingProfile() {
        assertEquals(true, ProfileBootstrapPolicy.shouldCreateProfile(signUp = true, profileExists = false))
    }

    @Test
    fun doesNotOverwriteExistingProfileOnSignup() {
        assertEquals(false, ProfileBootstrapPolicy.shouldCreateProfile(signUp = true, profileExists = true))
    }

    @Test
    fun signInNeverBootstrapsFromPotentiallyStaleLocalData() {
        assertEquals(false, ProfileBootstrapPolicy.shouldCreateProfile(signUp = false, profileExists = false))
    }

    @Test
    fun unavailableProfileLookupNeverOverwritesCloudProfileWithLocalData() {
        assertEquals(true, ProfileBootstrapPolicy.shouldCreateProfile(signUp = true, profileExists = false))
        assertEquals(false, ProfileBootstrapPolicy.shouldCreateProfile(signUp = true, profileExists = null))
        assertEquals(false, ProfileBootstrapPolicy.shouldCreateProfile(signUp = false, profileExists = null))
    }
}
