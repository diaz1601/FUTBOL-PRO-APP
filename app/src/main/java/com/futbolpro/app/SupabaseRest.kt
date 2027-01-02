package com.futbolpro.app

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

data class CoachPlayerRecord(val userId: String, val displayName: String)
data class PlayerAiReply(val answer: String, val remaining: Int, val used: Int)
data class AssignedCoachRoutine(
    val id: String, val title: String, val instructions: String,
    val status: String, val createdAt: String
)
data class VideoAnalysisRecord(
    val id: String, val storagePath: String, val status: String,
    val report: String, val createdAt: String
)

object SupabaseRest {
    private const val BASE_URL = "https://onywsxnxfwsuedmjajkm.supabase.co"
    private const val PUBLIC_KEY = "sb_publishable_lzebv0yZSVZePmczoip9NQ_-9mj1OHw"


    private const val TOKEN_ALIAS = "futbolpro_supabase_token_key"
    private val sessionLock = Any()
    private val routineUploadLock = Any()
    private val devicePreferenceKeys = setOf(
        "dark_mode",
        "training_reminder_enabled",
        "training_reminder_hour",
        "training_reminder_minute",
        "rest_sound_enabled",
        "rest_vibration_enabled"
    )

    private fun putPreference(
        editor: android.content.SharedPreferences.Editor,
        key: String,
        value: Any
    ) {
        when (value) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            else -> error("Tipo de preferencia local no compatible.")
        }
    }

    private fun switchLocalAccount(
        prefs: android.content.SharedPreferences,
        previousUserId: String,
        userId: String,
        displayName: String
    ) {
        val currentPreferences = prefs.all
        val cachePrefix = "account_cache_$previousUserId::"
        val accountCache = currentPreferences.filterKeys { it.startsWith("account_cache_") }.toMutableMap()
        val cachedAccount = currentPreferences.filterKeys { it.startsWith("account_cache_$userId::") }
        val archivedPreviousAccount = currentPreferences.filterKeys {
            it !in devicePreferenceKeys &&
                it != "onboarding_user_id" &&
                !it.startsWith("sb_") &&
                !it.startsWith("account_cache_")
        }
        accountCache.keys.filter { it.startsWith(cachePrefix) }.forEach(accountCache::remove)
        archivedPreviousAccount.forEach { (key, value) ->
            if (value != null) accountCache["$cachePrefix$key"] = value
        }

        val editor = prefs.edit().clear()
        devicePreferenceKeys.forEach { key ->
            currentPreferences[key]?.let { putPreference(editor, key, it) }
        }
        accountCache.forEach { (key, value) ->
            if (value != null) putPreference(editor, key, value)
        }
        cachedAccount.forEach { (key, value) ->
            if (value != null) putPreference(editor, key.removePrefix("account_cache_$userId::"), value)
        }
        if (!cachedAccount.containsKey("account_cache_$userId::name")) {
            editor.putString("name", displayName)
        }
        editor.putString("onboarding_user_id", userId)
        check(editor.commit()) { "No se pudieron separar los datos locales de la cuenta." }
    }

    private fun tokenKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(TOKEN_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(TOKEN_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    private fun saveToken(prefs: android.content.SharedPreferences, value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, tokenKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        prefs.edit().putString("sb_access_token_enc", Base64.encodeToString(packed, Base64.NO_WRAP)).remove("sb_access_token").apply()
    }

    private fun readToken(prefs: android.content.SharedPreferences): String? {
        return synchronized(sessionLock) {
            val access = try {
                val packed = Base64.decode(prefs.getString("sb_access_token_enc", null) ?: return@synchronized null, Base64.NO_WRAP)
                if (packed.size <= 12) {
                    clearAuthentication(prefs)
                    return@synchronized null
                }
                val iv = packed.copyOfRange(0, 12)
                val encrypted = packed.copyOfRange(12, packed.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, tokenKey(), javax.crypto.spec.GCMParameterSpec(128, iv))
                String(cipher.doFinal(encrypted), Charsets.UTF_8)
            } catch (_: Exception) {
                clearAuthentication(prefs)
                return@synchronized null
            }
            val refresh = readRefreshToken(prefs)
            when (val decision = SessionRefreshPolicy.resolve(
                accessToken = access,
                requiresRefresh = accessTokenNeedsRefresh(access),
                hasRefreshToken = !refresh.isNullOrBlank()
            ) {
                refreshSession(prefs, refresh.orEmpty())
            }) {
                is SessionAccessDecision.Available -> decision.accessToken
                SessionAccessDecision.AuthenticationRequired -> {
                    clearAuthentication(prefs)
                    null
                }
                SessionAccessDecision.TemporarilyUnavailable -> null
            }
        }
    }

    private fun saveRefreshToken(prefs: android.content.SharedPreferences, value: String) {
        if (value.isBlank()) return
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, tokenKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        prefs.edit().putString("sb_refresh_token_enc", Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
    }

    private fun readRefreshToken(prefs: android.content.SharedPreferences): String? {
        return try {
            val packed = Base64.decode(prefs.getString("sb_refresh_token_enc", null) ?: return null, Base64.NO_WRAP)
            val iv = packed.copyOfRange(0, 12)
            val encrypted = packed.copyOfRange(12, packed.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, tokenKey(), javax.crypto.spec.GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) { null }
    }

    private fun accessTokenNeedsRefresh(token: String): Boolean {
        val parts = token.split(".")
        val expiresAt = if (parts.size == 3) try {
            val payload = JSONObject(String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP), Charsets.UTF_8))
            payload.optLong("exp").takeIf { it > 0L }
        } catch (_: Exception) {
            null
        } else null
        return SessionRefreshPolicy.requiresRefresh(expiresAt, System.currentTimeMillis() / 1000L)
    }

    private fun refreshSession(
        prefs: android.content.SharedPreferences,
        refreshToken: String
    ): SessionRefreshAttempt {
        return try {
            val result = JSONObject(request(
                "/auth/v1/token?grant_type=refresh_token",
                "POST",
                body = JSONObject().put("refresh_token", refreshToken).toString()
            ))
            val access = result.optString("access_token")
            val refresh = result.optString("refresh_token")
            if (access.isBlank()) return SessionRefreshAttempt.TemporarilyUnavailable
            saveToken(prefs, access)
            if (refresh.isNotBlank()) saveRefreshToken(prefs, refresh)
            SessionRefreshAttempt.Refreshed(access)
        } catch (e: SupabaseHttpException) {
            if (e.statusCode in 400..403) {
                SessionRefreshAttempt.InvalidRefreshToken
            } else {
                SessionRefreshAttempt.TemporarilyUnavailable
            }
        } catch (_: Exception) {
            SessionRefreshAttempt.TemporarilyUnavailable
        }
    }

    private class SupabaseHttpException(val statusCode: Int) :
        IllegalStateException("Supabase request failed (HTTP $statusCode).")

    private fun request(
        path: String,
        method: String,
        token: String? = null,
        body: String? = null,
        contentType: String = "application/json",
        extraHeaders: Map<String, String> = emptyMap(),
        rawBody: ByteArray? = null,
        rawBodyStream: InputStream? = null,
        contentLength: Long = -1L,
        maxStreamBytes: Long = Long.MAX_VALUE
    ): String {
        val conn = (URL(BASE_URL + path).openConnection() as HttpURLConnection)
        try {
            conn.requestMethod = method
            conn.connectTimeout = 12000
            conn.readTimeout = 35000
            conn.setRequestProperty("apikey", PUBLIC_KEY)
            if (token != null) conn.setRequestProperty("Authorization", "Bearer " + token)
            conn.setRequestProperty("Content-Type", contentType)
            extraHeaders.forEach { (k,v) -> conn.setRequestProperty(k,v) }
            if (body != null || rawBody != null || rawBodyStream != null) {
                conn.doOutput = true
                if (rawBodyStream != null) {
                    if (contentLength >= 0L) conn.setFixedLengthStreamingMode(contentLength)
                    else conn.setChunkedStreamingMode(64 * 1024)
                    conn.outputStream.use { output ->
                        BoundedStreamTransfer.copy(rawBodyStream, output, maxStreamBytes)
                    }
                } else {
                    conn.outputStream.use { it.write(rawBody ?: body!!.toByteArray(Charsets.UTF_8)) }
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            if (code !in 200..299) {
                stream?.close()
                throw SupabaseHttpException(code)
            }
            val response = stream?.bufferedReader()?.use { it.readText() } ?: ""
            return response
        } finally { conn.disconnect() }
    }

    private fun clearAuthentication(prefs: android.content.SharedPreferences) {
        val editor = prefs.edit()
        // Keep the last account identity so a later sign-in can isolate its local data.
        val currentUserId = prefs.getString("sb_user_id", null)
        if (!currentUserId.isNullOrBlank()) {
            editor.putString("onboarding_user_id", currentUserId)
        }
        editor.remove("sb_access_token_enc")
            .remove("sb_refresh_token_enc")
            .remove("sb_access_token")
            .remove("sb_refresh_token")
            .remove("sb_user_id")
            .remove("sb_email")
            .apply()
    }

    suspend fun authenticate(email: String, password: String, signUp: Boolean, prefs: android.content.SharedPreferences): String = withContext(Dispatchers.IO) {
        require(email.contains("@") && password.length >= 8) { "Escribe un correo válido y una contraseña de al menos 8 caracteres." }
        val endpoint = if (signUp) "/auth/v1/signup?redirect_to=futbolpro%3A%2F%2Fauth%2Fcallback" else "/auth/v1/token?grant_type=password"
        val authBody = JSONObject().put("email", email.trim()).put("password", password)
        if (signUp) authBody.put("data", JSONObject().put("display_name", prefs.getString("pending_registration_name", "Jugador")))
        val result = JSONObject(request(endpoint, "POST", body=authBody.toString()))
        val access = result.optString("access_token")
        val refresh = result.optString("refresh_token")
        val user = result.optJSONObject("user") ?: result
        val userId = user.optString("id")
        if (access.isBlank() || userId.isBlank()) {
            if (signUp) return@withContext "Cuenta creada. Revisa tu correo y confirma tu dirección. Al tocar el enlace volverás a FUTBOL PRO; después inicia sesión."
            throw IllegalStateException("No se recibió una sesión válida.")
        }
        val previousProfileId = prefs.getString("onboarding_user_id", null)
        if (previousProfileId != null && previousProfileId != userId) {
            val displayName = user.optJSONObject("user_metadata")
                ?.optString("display_name", "Jugador") ?: "Jugador"
            switchLocalAccount(prefs, previousProfileId, userId, displayName)
        }
        saveToken(prefs,access)
        saveRefreshToken(prefs, refresh)
        prefs.edit().putString("sb_user_id",userId).putString("sb_email",email.trim())
            .putString("onboarding_user_id", userId).apply()
        val savedOnboarding = user.optJSONObject("user_metadata")?.optJSONObject("futbolpro_onboarding")
        if (savedOnboarding != null) {
            prefs.edit()
                .putString("onboarding_data", savedOnboarding.toString())
                .putString("user_role", savedOnboarding.optString("user_role", "player"))
                .putString("team_name", savedOnboarding.optString("team_name", "Mi equipo"))
                .putString("coaching_category", savedOnboarding.optString("coaching_category", "Fútbol base"))
                .putBoolean("onboarding_complete", true)
                .putString("name", savedOnboarding.optString("player_name", prefs.getString("name", "Jugador")))
                .putString("position", savedOnboarding.optString("position", prefs.getString("position", "Delantero")))
                .putString("preferred_foot", savedOnboarding.optString("preferred_foot", "Derecho"))
                .putString("level", savedOnboarding.optString("skill_level", prefs.getString("level", "Intermedio")))
                .putString("goal", savedOnboarding.optString("primary_goal", prefs.getString("goal", "Mejorar rendimiento")))
                .putString("age_group", savedOnboarding.optString("age_group", ""))
                .putString("team_status", savedOnboarding.optString("team_status", "No, entreno por mi cuenta"))
                .putString("training_environment", savedOnboarding.optString("training_environment", "En casa"))
                .putString("preferred_foot", savedOnboarding.optString("preferred_foot", "Derecho"))
                .apply()
        }
        var profileSyncWarning: String? = null
        val profileExists = try {
            loadPlayerProfile(prefs)
        } catch (_: Exception) {
            profileSyncWarning = "La sesión está iniciada, pero no se pudo sincronizar el perfil. Tus datos locales se conservaron."
            null
        }
        if (ProfileBootstrapPolicy.shouldCreateProfile(signUp, profileExists)) {
            try {
                savePlayerProfile(prefs)
            } catch (_: Exception) {
                profileSyncWarning = "La cuenta está creada, pero el perfil no se pudo sincronizar. Tus datos locales se conservaron."
            }
        } else if (!signUp && profileExists == false) {
            profileSyncWarning = "No se encontró un perfil en la nube; no se sustituyeron tus datos locales."
        }
        val successMessage = if (signUp) "Cuenta creada y sesión iniciada." else "Sesión iniciada correctamente."
        if (profileSyncWarning == null) successMessage else "$successMessage $profileSyncWarning"
    }

    suspend fun signOut(prefs: android.content.SharedPreferences) = withContext(Dispatchers.IO) {
        val token=readToken(prefs)
        if(token!=null) try { request("/auth/v1/logout","POST",token) } catch (_:Exception) {}
        clearAuthentication(prefs)
    }

    suspend fun saveOnboarding(prefs: android.content.SharedPreferences, data: JSONObject): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión para guardar tu perfil.")
        val payload = JSONObject().put("data", JSONObject().put("futbolpro_onboarding", data))
        request("/auth/v1/user", "PUT", token, payload.toString())
        prefs.edit().putString("onboarding_data", data.toString()).putBoolean("onboarding_complete", true).apply()
        "Tu perfil deportivo quedó guardado en tu cuenta."
    }

    suspend fun syncProfile(prefs: android.content.SharedPreferences): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Primero inicia sesión.")
        val id = prefs.getString("sb_user_id", null) ?: error("No se encontró el usuario.")

        // Reutiliza la sincronización completa del perfil para no omitir actividad,
        // hábitos, CV ni métricas que ya se guardan en activity_data.
        savePlayerProfile(prefs)

        val sessions = prefs.getInt("sessions", 0)
        val progressRow = JSONObject()
            .put("user_id", id)
            .put("metric", "sesiones_completadas")
            .put("value", sessions)
            .put("unit", "sesiones")

        // PATCH actualiza cualquier fila existente para esta métrica. Solo inserta
        // si no existe ninguna, evitando crear duplicados cada vez que se sincroniza.
        val updated = request(
            "/rest/v1/progress_entries?user_id=eq.$id&metric=eq.sesiones_completadas",
            "PATCH",
            token,
            JSONObject().put("value", sessions).put("unit", "sesiones").toString(),
            "application/json",
            mapOf("Prefer" to "return=representation")
        )
        if (runCatching { JSONArray(updated).length() }.getOrDefault(0) == 0) {
            request(
                "/rest/v1/progress_entries",
                "POST",
                token,
                progressRow.toString(),
                "application/json",
                mapOf("Prefer" to "return=minimal")
            )
        }
        "Perfil y progreso sincronizados."
    }

    private fun playerActivityData(prefs: android.content.SharedPreferences): JSONObject {
        val data = JSONObject()
        val exactKeys = setOf(
            "match_count", "match_goals", "match_assists", "last_match", "match_history",
            "challenge_done", "completed_video_analyses", "last_training_day",
            "sessions", "water", "goal_session_day", "workout_dates", "weekly_training_goal",
            "opponent_style", "match_priority", "weekly_ai_plan"
        )
        prefs.all.forEach { (key, value) ->
            val shouldKeep = key in exactKeys ||
                key.startsWith("challenge_") ||
                key.startsWith("goal_") ||
                key.startsWith("nutrition_") ||
                key.startsWith("drill_done_") ||
                key.startsWith("session_note_") ||
                key.startsWith("session_effort_") ||
                key.startsWith("recovery_marked_") ||
                key.startsWith("habit_") ||
                key.startsWith("training_block_") ||
                key.startsWith("weekly_ai_plan_") ||
                key.startsWith("cv_") ||
                key.startsWith("favorite_")
            if (shouldKeep && value != null) data.put(key, value)
        }
        return data
    }

    private fun restorePlayerActivityData(prefs: android.content.SharedPreferences, data: JSONObject) {
        val edit = prefs.edit()
        val keys = data.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            when (val value = data.opt(key)) {
                is Boolean -> edit.putBoolean(key, value)
                is Int -> edit.putInt(key, value)
                is Long -> edit.putLong(key, value)
                is Float -> edit.putFloat(key, value)
                is Double -> edit.putFloat(key, value.toFloat())
                is String -> edit.putString(key, value)
            }
        }
        edit.apply()
    }

    suspend fun loadPlayerProfile(prefs: android.content.SharedPreferences): Boolean = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: return@withContext false
        val id = prefs.getString("sb_user_id", null) ?: return@withContext false
        val rows = JSONArray(request("/rest/v1/profiles?select=display_name,playing_position,skill_level,preferred_foot,goals,performance_scores,total_sessions,water_glasses,completed_challenges,completed_drills,activity_data&id=eq.$id&limit=1", "GET", token))
        if (rows.length() == 0) return@withContext false
        val row = rows.getJSONObject(0)
        val goals = row.optJSONArray("goals")
        val scores = row.optJSONObject("performance_scores") ?: JSONObject()
        val edit = prefs.edit()
            .putString("name", row.optString("display_name", "Jugador"))
            .putString("position", row.optString("playing_position", "Delantero"))
            .putString("level", row.optString("skill_level", "Principiante"))
            .putString("preferred_foot", row.optString("preferred_foot", "Derecho"))
        if (goals != null && goals.length() > 0) edit.putString("goal", goals.optString(0))
        for (key in listOf("Tecnica","Velocidad","Resistencia","Control del balón","Pase","Finalización")) {
            val scoreKey = when(key) { "Tecnica" -> "Técnica"; else -> key }
            if (scores.has(scoreKey)) edit.putFloat("performance_$scoreKey", scores.optDouble(scoreKey,5.0).toFloat())
        }
        // Older profiles may have these totals only in their dedicated columns.
        // Prefer activity_data when present so newer local/cloud values are not replaced.
        val activityData = JSONObject(row.optJSONObject("activity_data")?.toString() ?: "{}")
        if (!activityData.has("sessions") && row.has("total_sessions")) {
            activityData.put("sessions", row.optInt("total_sessions", 0))
        }
        if (!activityData.has("water") && row.has("water_glasses")) {
            activityData.put("water", row.optInt("water_glasses", 0))
        }
        if (!activityData.has("challenge_done") && row.has("completed_challenges")) {
            activityData.put("challenge_done", row.optInt("completed_challenges", 0))
        }
        restorePlayerActivityData(prefs, activityData)
        val completedDrills = row.optJSONObject("completed_drills") ?: JSONObject()
        val drillKeys = completedDrills.keys()
        while (drillKeys.hasNext()) {
            val drillKey = drillKeys.next()
            if (completedDrills.optBoolean(drillKey, false)) edit.putBoolean(drillKey, true)
        }
        edit.apply()
        true
    }

    suspend fun savePlayerProfile(prefs: android.content.SharedPreferences): Unit = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: return@withContext
        val id = prefs.getString("sb_user_id", null) ?: return@withContext
        val scores = JSONObject()
        listOf("Técnica","Velocidad","Resistencia","Control del balón","Pase","Finalización").forEach {
            scores.put(it, prefs.getFloat("performance_$it", 5f).toDouble())
        }
        val completedDrills = JSONObject()
        prefs.all.entries.filter { it.key.startsWith("drill_done_") && it.value == true }
            .forEach { completedDrills.put(it.key, true) }
        val row = JSONObject().put("id", id)
            .put("display_name", prefs.getString("name","Jugador"))
            .put("playing_position", prefs.getString("position","Delantero"))
            .put("skill_level", prefs.getString("level","Principiante"))
            .put("preferred_foot", prefs.getString("preferred_foot","Derecho"))
            .put("goals", JSONArray().put(prefs.getString("goal","Mejorar rendimiento")))
            .put("performance_scores", scores)
            .put("total_sessions", prefs.getInt("sessions",0))
            .put("water_glasses", prefs.getInt("water",0))
            .put("completed_challenges", prefs.getInt("challenge_done",0))
            .put("completed_drills", completedDrills)
            .put("activity_data", playerActivityData(prefs))
        request("/rest/v1/profiles?on_conflict=id","POST",token,row.toString(),"application/json",
            mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"))
    }

    suspend fun getPlayerAiQuota(prefs: android.content.SharedPreferences): Int = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: return@withContext -1
        val response = JSONObject(request("/rest/v1/rpc/get_player_ai_quota","POST",token,"{}"))
        val remaining = response.optInt("remaining", -1)
        if (remaining < 0) -1 else remaining.coerceAtMost(10)
    }

        suspend fun savePlayerRoutine(prefs: android.content.SharedPreferences, routine: JSONObject): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: return@withContext ""
        val id = prefs.getString("sb_user_id", null) ?: return@withContext ""
        val routineId = routine.optString("id")
        val title = "FUTBOLPRO_ROUTINE:" + routineId + ":" + routine.optString("title","Rutina")
        val uploadRoutine = JSONObject(routine.toString()).apply { remove("_sync_pending") }
        val details = JSONObject().put("kind","player_ai_routine").put("routine",uploadRoutine)
        synchronized(routineUploadLock) {
            val existing = JSONArray(request(
                "/rest/v1/training_sessions?select=id&user_id=eq.$id&title=eq.${Uri.encode(title)}&limit=1",
                "GET",
                token
            )).optJSONObject(0)
            val existingId = existing?.optString("id").orEmpty()
            if (existingId.isNotBlank()) {
                request(
                    "/rest/v1/training_sessions?id=eq.$existingId&user_id=eq.$id",
                    "PATCH",
                    token,
                    JSONObject().put("details", details).toString(),
                    "application/json",
                    mapOf("Prefer" to "return=minimal")
                )
                existingId
            } else {
                val row = JSONObject().put("user_id",id).put("title",title).put("details",details)
                val response = request("/rest/v1/training_sessions","POST",token,row.toString(),"application/json",mapOf("Prefer" to "return=representation"))
                JSONArray(response).optJSONObject(0)?.optString("id").orEmpty()
            }
        }
    }

    suspend fun getPlayerRoutines(prefs: android.content.SharedPreferences): List<JSONObject> = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: return@withContext emptyList()
        val userId = prefs.getString("sb_user_id", null) ?: return@withContext emptyList()
        val rows = JSONArray(request("/rest/v1/training_sessions?select=id,title,details,created_at&user_id=eq.$userId&title=like.FUTBOLPRO_ROUTINE%3A*&order=created_at.desc&limit=60","GET",token))
        (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            row.optJSONObject("details")?.optJSONObject("routine")?.put("_cloud_id",row.optString("id"))
        }
    }

    suspend fun updatePlayerRoutine(prefs: android.content.SharedPreferences, routine: JSONObject): Unit = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión para sincronizar el progreso de la rutina.")
        val userId = prefs.getString("sb_user_id", null) ?: error("No se encontró tu cuenta.")
        val cloudId = routine.optString("_cloud_id").takeIf { it.isNotBlank() }
            ?: error("No se encontró el identificador de la rutina en la nube.")
        val details = JSONObject().put("kind","player_ai_routine").put("routine",routine)
        request("/rest/v1/training_sessions?id=eq.$cloudId&user_id=eq.$userId","PATCH",token,
            JSONObject().put("details",details).toString(),"application/json",mapOf("Prefer" to "return=minimal"))
        Unit
    }

    suspend fun deletePlayerRoutine(prefs: android.content.SharedPreferences, routine: JSONObject): Unit = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión para eliminar esta rutina de la nube.")
        val userId = prefs.getString("sb_user_id", null) ?: error("No se encontró tu cuenta.")
        val cloudId = routine.optString("_cloud_id").takeIf { it.isNotBlank() }
            ?: error("No se encontró el identificador de la rutina en la nube.")
        request("/rest/v1/training_sessions?id=eq.$cloudId&user_id=eq.$userId","DELETE",token)
        Unit
    }

    suspend fun saveTraining(prefs: android.content.SharedPreferences, title: String, details: String): String = withContext(Dispatchers.IO) {
        val token=readToken(prefs) ?: error("Inicia sesión para sincronizar entrenamientos.")
        val id=prefs.getString("sb_user_id",null) ?: error("No se encontró el usuario.")
        val row=JSONObject().put("user_id",id).put("title",title).put("details",JSONObject().put("summary",details))
        request("/rest/v1/training_sessions","POST",token,row.toString(),"application/json",mapOf("Prefer" to "return=minimal"))
        "Entrenamiento guardado en la nube."
    }

    suspend fun askCoach(
        prefs: android.content.SharedPreferences,
        question: String,
        history: List<Pair<String, String>> = emptyList()
    ): PlayerAiReply = withContext(Dispatchers.IO) {
        require(question.isNotBlank()) { "Escribe una pregunta para la IA del Jugador." }
        val token = readToken(prefs) ?: error("Inicia sesión para hablar con la IA del Jugador.")
        val player = JSONObject()
            .put("name", prefs.getString("player_name", prefs.getString("name", "Jugador") ?: "Jugador") ?: "Jugador")
            .put("position", prefs.getString("position", "Jugador") ?: "Jugador")
            .put("level", prefs.getString("level", "Principiante") ?: "Principiante")
            .put("goal", prefs.getString("primary_goal", prefs.getString("goal", "Mejorar mi fútbol") ?: "Mejorar mi fútbol") ?: "Mejorar mi fútbol")
        val messages = JSONArray()
        history.takeLast(12).forEach { (role, content) ->
            if ((role == "user" || role == "assistant") && content.isNotBlank()) {
                messages.put(JSONObject().put("role", role).put("content", content.take(4000)))
            }
        }
        val body = JSONObject()
            .put("action", "chat")
            .put("message", question.take(5000))
            .put("history", messages)
            .put("player", player)
        val rawResponse = try {
            request(
                "/functions/v1/futbol-coach",
                "POST",
                token,
                body.toString(),
                extraHeaders = mapOf("Content-Type" to "application/json")
            )
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (e is java.net.SocketTimeoutException) {
                throw IllegalStateException("La IA tardó demasiado en responder. Tu pregunta no se descontó; comprueba tu conexión e inténtalo otra vez.")
            }
            val detail = e.message.orEmpty()
            val jsonPart = detail.substringAfter(": ", "")
            val friendly = runCatching { JSONObject(jsonPart).optString("error") }.getOrNull()
            throw IllegalStateException(friendly?.takeIf { it.isNotBlank() } ?: detail)
        }
        val response = JSONObject(rawResponse)
        val answer = response.optString("answer").takeIf { it.isNotBlank() }
            ?: error(response.optString("error", "La IA del Jugador no pudo responder."))
        val quota = response.optJSONObject("quota") ?: JSONObject()
        PlayerAiReply(answer, quota.optInt("remaining", 10), quota.optInt("used", 0))
    }

    suspend fun createCoachInvite(prefs: android.content.SharedPreferences): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión primero.")
        val result = request("/rest/v1/rpc/create_coach_invite", "POST", token, "{}")
        val value = result.trim().removeSurrounding("\"").trim()
        if (value.isBlank()) error("No se recibió un código.")
        value
    }

    suspend fun acceptCoachInvite(prefs: android.content.SharedPreferences, code: String): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión primero.")
        require(code.trim().length >= 6) { "Escribe el código que te compartió tu entrenador." }
        val body = JSONObject().put("invite_code", code.trim().uppercase()).toString()
        val result = request("/rest/v1/rpc/accept_coach_invite", "POST", token, body)
        result.trim().removeSurrounding("\"").ifBlank { "Vinculación confirmada." }
    }

    suspend fun getCoachPlayers(prefs: android.content.SharedPreferences): List<String> = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión primero.")
        val result = JSONArray(request("/rest/v1/rpc/get_coach_players", "POST", token, "{}"))
        (0 until result.length()).mapNotNull { i ->
            val row = result.optJSONObject(i)
            row?.optString("display_name")?.takeIf { it.isNotBlank() }
        }
    }


    suspend fun getCoachPlayerRecords(prefs: android.content.SharedPreferences): List<CoachPlayerRecord> = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión primero.")
        val rows = JSONArray(request("/rest/v1/rpc/get_coach_players", "POST", token, "{}"))
        (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            val id = row.optString("user_id")
            val name = row.optString("display_name")
            if (id.isBlank()) null else CoachPlayerRecord(id, name.ifBlank { "Jugador" })
        }
    }

    suspend fun assignCoachRoutine(
        prefs: android.content.SharedPreferences, playerId: String, title: String, instructions: String
    ): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión como entrenador.")
        val coachId = prefs.getString("sb_user_id", null) ?: error("No se encontró la cuenta del entrenador.")
        require(playerId.isNotBlank() && title.isNotBlank() && instructions.isNotBlank()) { "Completa la rutina y elige al menos un jugador." }
        val row = JSONObject().put("coach_id", coachId).put("player_id", playerId)
            .put("title", title.trim()).put("instructions", instructions.trim())
        request("/rest/v1/coach_routines", "POST", token, row.toString(), "application/json", mapOf("Prefer" to "return=minimal"))
        "Rutina asignada correctamente."
    }

    suspend fun getMyCoachRoutines(prefs: android.content.SharedPreferences): List<AssignedCoachRoutine> = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión para ver tus rutinas.")
        val playerId = prefs.getString("sb_user_id", null) ?: error("No se encontró tu cuenta.")
        val path = "/rest/v1/coach_routines?select=id,title,instructions,status,created_at&player_id=eq.$playerId&order=created_at.desc"
        val rows = JSONArray(request(path, "GET", token))
        (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            AssignedCoachRoutine(row.optString("id"), row.optString("title"), row.optString("instructions"),
                row.optString("status", "assigned"), row.optString("created_at"))
        }
    }

    suspend fun completeCoachRoutine(prefs: android.content.SharedPreferences, routineId: String): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión para actualizar tu rutina.")
        val playerId = prefs.getString("sb_user_id", null) ?: error("No se encontró tu cuenta.")
        val path = "/rest/v1/coach_routines?id=eq.$routineId&player_id=eq.$playerId"
        request(path, "PATCH", token, JSONObject().put("status", "completed").put("completed_at", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())).toString(),
            "application/json", mapOf("Prefer" to "return=minimal"))
        "Rutina marcada como completada."
    }

    suspend fun analyzeVideo(storagePath: String, prefs: android.content.SharedPreferences): String = withContext(Dispatchers.IO) {
        require(storagePath.isNotBlank() && storagePath.length <= 500) { "No se indicó un vídeo válido." }
        val token = readToken(prefs) ?: error("Inicia sesión para analizar vídeos.")
        val player = JSONObject()
            .put("name", prefs.getString("name", "Jugador"))
            .put("position", prefs.getString("position", "Sin especificar"))
            .put("level", prefs.getString("level", "Sin especificar"))
            .put("goal", prefs.getString("goal", "Mejorar rendimiento"))
        val payload = JSONObject()
            .put("action", "analyze_video")
            .put("storage_path", storagePath)
            .put("player", player)
        try {
            val response = JSONObject(request(
                "/functions/v1/futbol-coach",
                "POST",
                token,
                payload.toString(),
                extraHeaders = mapOf("Content-Type" to "application/json")
            ))
            response.optString("answer").takeIf { it.isNotBlank() }
                ?: error(response.optString("error", "El servicio no devolvió un análisis."))
        } catch (e: SupabaseHttpException) {
            val message = when (e.statusCode) {
                401, 403 -> "Tu sesión no permite analizar este vídeo. Inicia sesión de nuevo."
                413 -> "El vídeo supera el límite admitido de 100 MB."
                429 -> "El servicio de análisis alcanzó su límite temporal. Inténtalo más tarde."
                503 -> "El análisis no está disponible. Puede faltar configurar la clave de OpenAI o el acceso al servicio."
                else -> "No se pudo completar el análisis (HTTP ${e.statusCode}). Comprueba la conexión e inténtalo de nuevo."
            }
            throw IllegalStateException(message, e)
        }
    }

    suspend fun getVideoAnalyses(prefs: android.content.SharedPreferences): List<VideoAnalysisRecord> = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión para ver tus análisis.")
        val userId = prefs.getString("sb_user_id", null) ?: error("No se encontró tu cuenta.")
        val rows = JSONArray(request(
            "/rest/v1/video_analyses?select=id,storage_path,status,analysis,created_at&user_id=eq.$userId&order=created_at.desc&limit=10",
            "GET",
            token
        ))
        (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            val analysis = row.optJSONObject("analysis") ?: JSONObject()
            VideoAnalysisRecord(
                row.optString("id"),
                row.optString("storage_path"),
                row.optString("status"),
                analysis.optString("report"),
                row.optString("created_at")
            )
        }
    }

    suspend fun uploadVideo(context: Context, uri: Uri, prefs: android.content.SharedPreferences): String = withContext(Dispatchers.IO) {
        val token = readToken(prefs) ?: error("Inicia sesión para subir vídeos.")
        val id = prefs.getString("sb_user_id", null) ?: error("No se encontró el usuario.")
        val mime = context.contentResolver.getType(uri) ?: "video/mp4"
        val extension = android.webkit.MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mime)
            ?.takeIf { it.isNotBlank() } ?: "mp4"
        val name = "video_" + java.util.UUID.randomUUID().toString() + "." + extension
        val path = "$id/$name"
        val maxVideoBytes = 100L * 1024 * 1024
        val declaredSize = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull() ?: -1L
        require(declaredSize < 0L || declaredSize <= maxVideoBytes) {
            "El vídeo supera el límite de 100 MB."
        }
        val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo leer el vídeo.")
        input.use { stream ->
            request(
                "/storage/v1/object/football-videos/$path",
                "POST",
                token,
                contentType = mime,
                extraHeaders = mapOf("x-upsert" to "false"),
                rawBodyStream = stream,
                contentLength = declaredSize,
                maxStreamBytes = maxVideoBytes
            )
        }
        try {
            request("/rest/v1/video_analyses", "POST", token,
                JSONObject().put("user_id", id).put("storage_path", path).put("status", "uploaded").toString(),
                "application/json", mapOf("Prefer" to "return=minimal"))
        } catch (metadataError: Exception) {
            // Avoid leaving an unlisted object in Storage when its database row fails.
            runCatching {
                request(
                    "/storage/v1/object/football-videos",
                    "DELETE",
                    token,
                    JSONObject().put("prefixes", JSONArray().put(path)).toString()
                )
            }
            throw metadataError
        }
        "Vídeo guardado correctamente. Puedes conservarlo en tu biblioteca o solicitar un análisis manual cuando lo necesites."
    }

}
