package com.futbolpro.app

internal object ProfileBootstrapPolicy {
    fun shouldCreateProfile(signUp: Boolean, profileExists: Boolean?): Boolean =
        signUp && profileExists == false
}
