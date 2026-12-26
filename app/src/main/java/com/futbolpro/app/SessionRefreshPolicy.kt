package com.futbolpro.app

internal sealed interface SessionRefreshAttempt {
    data class Refreshed(val accessToken: String) : SessionRefreshAttempt
    data object InvalidRefreshToken : SessionRefreshAttempt
    data object TemporarilyUnavailable : SessionRefreshAttempt
}

internal sealed interface SessionAccessDecision {
    data class Available(val accessToken: String) : SessionAccessDecision
    data object AuthenticationRequired : SessionAccessDecision
    data object TemporarilyUnavailable : SessionAccessDecision
}

internal object SessionRefreshPolicy {
    fun requiresRefresh(expiresAtSeconds: Long?, nowSeconds: Long): Boolean {
        return expiresAtSeconds == null || expiresAtSeconds <= nowSeconds + 60L
    }

    fun resolve(
        accessToken: String,
        requiresRefresh: Boolean,
        hasRefreshToken: Boolean,
        refresh: () -> SessionRefreshAttempt
    ): SessionAccessDecision {
        if (!requiresRefresh) return SessionAccessDecision.Available(accessToken)
        if (!hasRefreshToken) return SessionAccessDecision.AuthenticationRequired

        return when (val attempt = refresh()) {
            is SessionRefreshAttempt.Refreshed ->
                if (attempt.accessToken.isNotBlank()) {
                    SessionAccessDecision.Available(attempt.accessToken)
                } else {
                    SessionAccessDecision.TemporarilyUnavailable
                }
            SessionRefreshAttempt.InvalidRefreshToken ->
                SessionAccessDecision.AuthenticationRequired
            SessionRefreshAttempt.TemporarilyUnavailable ->
                SessionAccessDecision.TemporarilyUnavailable
        }
    }
}
