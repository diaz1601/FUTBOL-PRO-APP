package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionRefreshPolicyTest {
    @Test
    fun refreshSuccessReturnsNewAccessToken() {
        val result = SessionRefreshPolicy.resolve(
            accessToken = "expired-access",
            requiresRefresh = true,
            hasRefreshToken = true
        ) { SessionRefreshAttempt.Refreshed("new-access") }

        assertEquals(SessionAccessDecision.Available("new-access"), result)
    }

    @Test
    fun revokedRefreshTokenRequiresAuthentication() {
        val result = SessionRefreshPolicy.resolve(
            accessToken = "expired-access",
            requiresRefresh = true,
            hasRefreshToken = true
        ) { SessionRefreshAttempt.InvalidRefreshToken }

        assertEquals(SessionAccessDecision.AuthenticationRequired, result)
    }

    @Test
    fun expiredLegacySessionWithoutRefreshTokenRequiresAuthentication() {
        var refreshAttempted = false
        val expired = SessionRefreshPolicy.requiresRefresh(expiresAtSeconds = 900L, nowSeconds = 1_000L)
        val result = SessionRefreshPolicy.resolve(
            accessToken = "expired-access",
            requiresRefresh = expired,
            hasRefreshToken = false
        ) {
            refreshAttempted = true
            SessionRefreshAttempt.Refreshed("unexpected-access")
        }

        assertEquals(SessionAccessDecision.AuthenticationRequired, result)
        assertEquals(false, refreshAttempted)
    }

    @Test
    fun tokenWithinRefreshWindowRequiresRefresh() {
        assertEquals(true, SessionRefreshPolicy.requiresRefresh(expiresAtSeconds = 1_050L, nowSeconds = 1_000L))
        assertEquals(false, SessionRefreshPolicy.requiresRefresh(expiresAtSeconds = 1_061L, nowSeconds = 1_000L))
    }

    @Test
    fun unexpiredLegacySessionWithoutRefreshTokenRemainsUsable() {
        val result = SessionRefreshPolicy.resolve(
            accessToken = "legacy-access",
            requiresRefresh = false,
            hasRefreshToken = false
        ) { SessionRefreshAttempt.InvalidRefreshToken }

        assertEquals(SessionAccessDecision.Available("legacy-access"), result)
    }

    @Test
    fun connectionFailureDoesNotReturnExpiredTokenOrInvalidateSession() {
        val result = SessionRefreshPolicy.resolve(
            accessToken = "expired-access",
            requiresRefresh = true,
            hasRefreshToken = true
        ) { SessionRefreshAttempt.TemporarilyUnavailable }

        assertEquals(SessionAccessDecision.TemporarilyUnavailable, result)
    }
}
