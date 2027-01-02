package com.futbolpro.app

import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private suspend fun <T> runRoutineSyncCatching(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (error: kotlinx.coroutines.CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}

internal object PlayerRoutineStore {
    private const val KEY = "player_ai_routines_v1"
    private val weekdays = listOf("lunes","martes","miércoles","miercoles","jueves","viernes","sábado","sabado","domingo")
    fun looksLikeRoutine(answer: String): Boolean {
        val t = answer.lowercase()
        return listOf("rutina","sesión","sesion","calentamiento","series","repeticiones","ejercicios").count { t.contains(it) } >= 2
    }
    private fun clean(line: String) = line.trim().replace(Regex("^#+\\s*"), "").replace("**","").trim()
    private fun dayName(line: String): String? {
        val value = clean(line).lowercase().replace(Regex("^[\\d.)\\-: ]+"), "")
        val day = weekdays.firstOrNull { value.startsWith(it) }
        if (day != null) return day.replaceFirstChar { it.uppercase() }
        val match = Regex("^(?:día|dia)\\s*(\\d+)\\s*[:.\\-–— ]*([a-záéíóúñ]+)?", RegexOption.IGNORE_CASE).find(value)
        if (match != null) return (match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "Día " + match.groupValues[1]).replaceFirstChar { it.uppercase() }
        return null
    }
    private fun isExercise(line: String): Boolean {
        val value = clean(line).replace(Regex("^\\*+|\\*+$"), "").trim()
        if (value.length !in 5..220) return false
        val body = value.replace(Regex("^(?:[-•*]|\\d+[.)])\\s+"), "")
            .replace(Regex("^ejercicio\\s*\\d+\\s*[:.-]\\s*", RegexOption.IGNORE_CASE), "")
            .trim().trim('*', ' ')
        if (body.length < 5) return false
        if (dayName(body) != null) return false
        // Estas líneas son explicaciones o datos de la rutina, nunca ejercicios.
        val metadata = Regex("^(?:por qué|porque|nota|consejo|errores comunes|posición|series(?: y repeticiones)?|repeticiones|duración|duracion|tiempo total|objetivo|material|frecuencia|descanso|descanso entre días|día|dia|beneficio|importante)\\b", RegexOption.IGNORE_CASE)
        if (metadata.containsMatchIn(body)) return false
        if (body.matches(Regex("^(lunes|martes|miércoles|miercoles|jueves|viernes|sábado|sabado|domingo)$", RegexOption.IGNORE_CASE))) return false
        if (Regex("^\\d+\\s*(?:min|minutos|h|horas)\\b", RegexOption.IGNORE_CASE).containsMatchIn(body)) return false
        if (value.startsWith("ejercicio ", true)) return body.length >= 5
        if (Regex("^(?:[-•*]|\\d+[.)])\\s+.+").matches(value)) return true
        return value.startsWith("calentamiento ", true) || value.startsWith("vuelta a la calma", true)
    }
    private fun parseDays(answer: String): List<Pair<String,List<String>>> {
        val groups = mutableListOf<Pair<String,MutableList<String>>>()
        var current = "Rutina completa"
        answer.lines().forEach { raw ->
            val line = clean(raw)
            if (line.isBlank()) return@forEach
            val heading = dayName(line)
            if (heading != null) {
                current = heading
                if (groups.none { it.first.equals(current,true) }) groups.add(current to mutableListOf())
                return@forEach
            }
            if (isExercise(line)) {
                var group = groups.lastOrNull { it.first.equals(current,true) }
                if (group == null) {
                    val created = current to mutableListOf<String>()
                    groups.add(created); group = created
                }
                val exercise = line.replace(Regex("^(?:[-•*]|\\d+[.)])\\s+"), "").trim()
                if (exercise.isNotBlank() && group.second.none { it.equals(exercise,true) }) group.second.add(exercise)
            }
        }
        // No inventar un ejercicio de relleno: si la IA no entrega ejercicios claros,
        // no se guarda una rutina falsa con instrucciones o mensajes como si fueran ejercicios.
        return groups.filter { it.second.isNotEmpty() }
    }
    fun save(prefs: SharedPreferences, answer: String, place: String = "", focus: Set<String> = emptySet(), duration: String = ""): List<JSONObject> {
        val all = read(prefs).toMutableList()
        val days = parseDays(answer)
        val created = mutableListOf<JSONObject>()
        days.forEachIndexed { index, day ->
            val item = JSONObject().put("id", System.currentTimeMillis().toString() + "_" + index)
                .put("title", if (days.size > 1) "Rutina · " + day.first else answer.lines().firstOrNull { it.contains("rutina",true) }?.replace("*","")?.take(65) ?: "Rutina personalizada")
                .put("day", day.first).put("content", answer).put("exercises", JSONArray(day.second))
                .put("place", place.trim()).put("focus", JSONArray(focus.sorted())).put("duration", duration.trim())
                .put("completed", JSONArray()).put("created", System.currentTimeMillis())
            all.add(0,item)
            created.add(item)
        }
        val saved = JSONArray(); all.take(60).forEach { saved.put(it) }
        prefs.edit().putString(KEY,saved.toString()).apply()
        return created
    }
    fun read(prefs: SharedPreferences): List<JSONObject> = try {
        val a=JSONArray(prefs.getString(KEY,"[]") ?: "[]")
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    } catch (_:Exception) { emptyList() }
    fun exercises(item: JSONObject): List<String> {
        val a=item.optJSONArray("exercises") ?: JSONArray()
        return (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
    }
    fun completed(item: JSONObject): Set<Int> {
        val a=item.optJSONArray("completed") ?: JSONArray()
        return (0 until a.length()).map { a.optInt(it) }.toSet()
    }
    fun attachCloudId(prefs: SharedPreferences, id: String, cloudId: String) {
        if (cloudId.isBlank()) return
        val out = JSONArray()
        read(prefs).forEach { item ->
            if (item.optString("id") == id) item.put("_cloud_id", cloudId)
            out.put(item)
        }
        prefs.edit().putString(KEY, out.toString()).apply()
    }
    fun update(prefs: SharedPreferences,id:String,done:Set<Int>) {
        val out=JSONArray()
        read(prefs).forEach { item ->
            if(item.optString("id")==id) {
                item.put("completed",JSONArray(done.sorted()))
                if (item.optString("_cloud_id").isNotBlank()) item.put("_progress_pending",true)
            }
            out.put(item)
        }
        prefs.edit().putString(KEY,out.toString()).apply()
    }
    fun clearProgressPending(prefs: SharedPreferences,id:String) {
        val out=JSONArray()
        read(prefs).forEach { item ->
            if(item.optString("id")==id) item.remove("_progress_pending")
            out.put(item)
        }
        prefs.edit().putString(KEY,out.toString()).apply()
    }
    fun delete(prefs: SharedPreferences,id:String) {
        val out=JSONArray(); read(prefs).filter { it.optString("id")!=id }.forEach { out.put(it) }
        prefs.edit().putString(KEY,out.toString()).apply()
    }
}

@Composable
fun PlayerRoutinesPage(prefs: SharedPreferences) {
    val routines = remember { mutableStateListOf<JSONObject>().apply { addAll(PlayerRoutineStore.read(prefs)) } }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val selected = routines.firstOrNull { it.optString("id") == selectedId }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        try {
            val cloud = SupabaseRest.getPlayerRoutines(prefs)
            val local = PlayerRoutineStore.read(prefs)
            val localById = local.associateBy { it.optString("id") }
            val mergedCloud = cloud.map { cloudRoutine ->
                val localRoutine = localById[cloudRoutine.optString("id")]
                if (localRoutine?.optBoolean("_progress_pending", false) == true) {
                    cloudRoutine.put("completed", localRoutine.optJSONArray("completed") ?: JSONArray())
                    cloudRoutine.put("_progress_pending", true)
                }
                cloudRoutine
            }
            val merged = (local.filter { item ->
                cloud.none { it.optString("id") == item.optString("id") }
            } + mergedCloud).take(60)
            val array = JSONArray(); merged.forEach { array.put(it) }
            prefs.edit().putString("player_ai_routines_v1", array.toString()).apply()
            routines.clear(); routines.addAll(merged)

            var routineSyncFailed = false
            val pendingUploads = PlayerRoutineSyncPolicy.pendingUploads(
                merged.map { item ->
                    PlayerRoutineSyncState(
                        localId = item.optString("id"),
                        cloudId = item.optString("_cloud_id").takeIf { it.isNotBlank() }
                    )
                }
            )
            pendingUploads.forEach { candidate ->
                val pending = PlayerRoutineStore.read(prefs).firstOrNull {
                    it.optString("id") == candidate.localId
                } ?: return@forEach
                val syncResult = runRoutineSyncCatching {
                    val cloudId = SupabaseRest.savePlayerRoutine(prefs, pending)
                    if (cloudId.isBlank()) error("No se recibió confirmación de la nube.")
                    PlayerRoutineStore.attachCloudId(prefs, candidate.localId, cloudId)
                }
                if (syncResult.isFailure) routineSyncFailed = true
            }

            var progressSyncFailed = false
            PlayerRoutineStore.read(prefs)
                .filter { it.optBoolean("_progress_pending", false) }
                .forEach { pending ->
                    val synced = runRoutineSyncCatching { SupabaseRest.updatePlayerRoutine(prefs, pending) }.isSuccess
                    if (synced) {
                        PlayerRoutineStore.clearProgressPending(prefs, pending.optString("id"))
                    } else {
                        progressSyncFailed = true
                    }
                }
            routines.clear(); routines.addAll(PlayerRoutineStore.read(prefs))
            if (routineSyncFailed || progressSyncFailed) android.widget.Toast.makeText(
                context,
                "Algunas rutinas siguen pendientes de sincronización. Se conservaron en este teléfono.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            android.widget.Toast.makeText(
                context,
                "No se pudieron actualizar tus rutinas desde la nube. Se muestran las guardadas en este teléfono.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ENTRENAMIENTO PERSONAL", color = Color(0xFF13A879), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(if (selected == null) "Mis rutinas" else selected.optString("title"), color = FutbolThemeInk, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Tus sesiones personalizadas, listas para entrenar.", color = FutbolThemeMuted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.FitnessCenter, null, tint = Color(0xFF13A879), modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            if (selected == null) {
                if (routines.isEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = FutbolThemeCard), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = Color(0xFF13A879), modifier = Modifier.size(36.dp))
                            Text("Todavía no tienes rutinas guardadas", color = FutbolThemeInk, fontWeight = FontWeight.Bold)
                            Text("Ve a Entrenamiento, elige dónde vas a entrenar y selecciona tus objetivos para crear tu primera rutina personalizada.", color = FutbolThemeMuted, fontSize = 11.sp)
                        }
                    }
                }
                routines.forEach { item ->
                    val count = PlayerRoutineStore.exercises(item).size
                    val done = PlayerRoutineStore.completed(item).size
                    Card(Modifier.fillMaxWidth().padding(bottom = 9.dp).clickable { selectedId = item.optString("id") },
                        colors = CardDefaults.cardColors(containerColor = FutbolThemeCard), shape = RoundedCornerShape(17.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(item.optString("day", item.optString("title")), color = FutbolThemeInk, fontWeight = FontWeight.Bold)
                            Text(count.toString() + " ejercicios · " + done + " completados", color = FutbolThemeMuted, fontSize = 10.sp)
                            val place = item.optString("place")
                            val duration = item.optString("duration")
                            val focus = item.optJSONArray("focus")
                            val focusText = focus?.let { array -> (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }.joinToString(" · ") }.orEmpty()
                            if (place.isNotBlank() || duration.isNotBlank()) Text(listOf(place, duration).filter { it.isNotBlank() }.joinToString(" · "), color = Color(0xFF13A879), fontSize = 9.sp)
                            if (focusText.isNotBlank()) Text(focusText, color = FutbolThemeMuted, fontSize = 9.sp, lineHeight = 13.sp)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { if (count == 0) 0f else done.toFloat() / count }, modifier = Modifier.fillMaxWidth())
                            Text("ABRIR RUTINA  →", color = Color(0xFF13A879), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                PlayerRoutineSession(prefs, selected, onBack = { selectedId = null }, onDelete = {
                    scope.launch {
                        val cloudId = selected.optString("_cloud_id")
                        val deleted = if (cloudId.isBlank()) {
                            true
                        } else {
                            runRoutineSyncCatching { SupabaseRest.deletePlayerRoutine(prefs, selected) }.isSuccess
                        }
                        if (deleted) {
                            PlayerRoutineStore.delete(prefs, selected.optString("id"))
                            routines.clear()
                            routines.addAll(PlayerRoutineStore.read(prefs))
                            selectedId = null
                        } else {
                            android.widget.Toast.makeText(
                                context,
                                "No se pudo eliminar de la nube. Comprueba tu conexión e inténtalo de nuevo.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                })
            }
            Spacer(Modifier.height(85.dp))
        }
    }
}

@Composable
private fun PlayerRoutineSession(prefs: SharedPreferences, routine: JSONObject, onBack: () -> Unit, onDelete: () -> Unit) {
    val id = routine.optString("id")
    val exercises = PlayerRoutineStore.exercises(routine)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var completed by remember(id) { mutableStateOf(PlayerRoutineStore.completed(routine)) }
    var running by remember(id) { mutableStateOf(false) }
    var elapsed by remember(id) { mutableIntStateOf(0) }
    var timerDuration by remember(id) { mutableIntStateOf(60) }
    var remaining by remember(id) { mutableIntStateOf(60) }
    var timerRunning by remember(id) { mutableStateOf(false) }
    var restSeconds by remember(id) { mutableIntStateOf(30) }
    var autoRest by remember(id) { mutableStateOf(true) }
    LaunchedEffect(running) { while (running) { delay(1000); elapsed++ } }
    LaunchedEffect(timerRunning) {
        while (timerRunning && remaining > 0) { delay(1000); remaining-- }
        if (remaining == 0) timerRunning = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null); Text("Volver a mis rutinas") }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF10382F)), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp)) {
                Text("SESIÓN DE ENTRENAMIENTO", color = Color(0xFF9DECCB), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(routine.optString("title"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                val routinePlace = routine.optString("place")
                val routineDuration = routine.optString("duration")
                val routineFocus = routine.optJSONArray("focus")
                val routineFocusText = routineFocus?.let { array -> (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }.joinToString(" · ") }.orEmpty()
                if (routinePlace.isNotBlank() || routineDuration.isNotBlank()) Text(listOf(routinePlace, routineDuration).filter { it.isNotBlank() }.joinToString(" · "), color = Color(0xFFB9E8D3), fontSize = 10.sp)
                if (routineFocusText.isNotBlank()) Text("Objetivos: $routineFocusText", color = Color(0xFFD0E8DF), fontSize = 10.sp, lineHeight = 14.sp)
                Text(completed.size.toString() + " de " + exercises.size + " ejercicios completados", color = Color(0xFFD0E8DF), fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                Text(String.format("%02d:%02d", elapsed / 60, elapsed % 60), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13A879))) {
                        Icon(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, null); Text(if (running) "Pausar" else "Iniciar sesión")
                    }
                    OutlinedButton(onClick = { running = false; elapsed = 0 }) { Text("Reiniciar") }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = FutbolThemeCard), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(13.dp)) {
                Text("DESCANSO ENTRE EJERCICIOS", color = Color(0xFF13A879), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Iniciar al completar ejercicio", color = FutbolThemeMuted, fontSize = 10.sp, modifier = Modifier.weight(1f)); Switch(checked = autoRest, onCheckedChange = { autoRest = it }) }
                Text(String.format("%02d:%02d", remaining / 60, remaining % 60), color = FutbolThemeInk, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(15, 30, 45, 60).forEach { sec ->
                        FilterChip(selected = timerDuration == sec, onClick = { timerDuration = sec; remaining = sec; restSeconds = sec; timerRunning = false }, label = { Text(sec.toString() + "s") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { if (remaining == 0) remaining = timerDuration; timerRunning = !timerRunning },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13A879))) {
                        Icon(if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, null); Text(if (timerRunning) "Pausar" else "Comenzar")
                    }
                    OutlinedButton(onClick = { timerRunning = false; remaining = timerDuration }) { Text("Reiniciar") }
                }
            }
        }
        Text("MARCA CADA EJERCICIO AL TERMINAR", color = FutbolThemeMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        exercises.forEachIndexed { index, exercise ->
            Card(colors = CardDefaults.cardColors(containerColor = FutbolThemeCard), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = index in completed, onCheckedChange = { checked ->
                        val nextCompleted = if (checked) completed + index else completed - index
                        completed = nextCompleted
                        if (checked && autoRest) {
                            remaining = timerDuration
                            timerRunning = true
                        }
                        routine.put("completed", JSONArray(nextCompleted.sorted()))
                        PlayerRoutineStore.update(prefs, id, nextCompleted)
                        if (routine.optString("_cloud_id").isNotBlank()) {
                            scope.launch {
                                val synced = runRoutineSyncCatching { SupabaseRest.updatePlayerRoutine(prefs, routine) }.isSuccess
                                if (synced) {
                                    PlayerRoutineStore.clearProgressPending(prefs, id)
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Progreso guardado en el teléfono; se volverá a sincronizar cuando haya conexión.",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    })
                    Column(Modifier.weight(1f)) {
                        Text("EJERCICIO " + (index + 1), color = Color(0xFF13A879), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(exercise, color = FutbolThemeInk, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                    if (index in completed) Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF13A879))
                }
            }
        }
        if (exercises.isNotEmpty() && completed.size == exercises.size) {
            Text("¡Rutina completada! Tu progreso quedó guardado.", color = Color(0xFF13A879), fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.DeleteOutline, null); Text("Eliminar rutina") }
    }
}


