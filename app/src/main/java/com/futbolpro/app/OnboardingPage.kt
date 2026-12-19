package com.futbolpro.app

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val OnboardBg = Color(0xFFF3F7FB)
private val OnboardCard = Color(0xFFFFFFFF)
private val OnboardLime = Color(0xFF13A879)
private val OnboardWhite = Color(0xFF172B3A)
private val OnboardMuted = Color(0xFF60758A)

@Composable
fun OnboardingPage(prefs: SharedPreferences, onComplete: () -> Unit) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var playerName by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var userRole by remember { mutableStateOf(prefs.getString("user_role", "player") ?: "player") }
    var coachExperience by remember { mutableStateOf("1–3 años") }
    var teamName by remember { mutableStateOf("Mi equipo") }
    var coachingCategory by remember { mutableStateOf("Fútbol base") }
    var ageGroup by remember { mutableStateOf(prefs.getString("age_group", "18–24 años") ?: "18–24 años") }
    var position by remember { mutableStateOf(prefs.getString("position", "Delantero") ?: "Delantero") }
    var foot by remember { mutableStateOf(prefs.getString("preferred_foot", "Derecho") ?: "Derecho") }
    var level by remember { mutableStateOf(prefs.getString("level", "Intermedio") ?: "Intermedio") }
    var experience by remember { mutableStateOf("1–3 años") }
    var goal by remember { mutableStateOf(prefs.getString("goal", "Mejorar rendimiento") ?: "Mejorar rendimiento") }
    var secondaryGoal by remember { mutableStateOf("Mejorar técnica") }
    var days by remember { mutableStateOf("4 días") }
    var duration by remember { mutableStateOf("45–60 minutos") }
    var location by remember { mutableStateOf("Campo de fútbol") }
    var teamStatus by remember { mutableStateOf("No, entreno por mi cuenta") }
    var trainingEnvironment by remember { mutableStateOf("En casa") }
    var equipment by remember { mutableStateOf(setOf("Balón", "Conos")) }
    var style by remember { mutableStateOf("Equilibrado") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val positions = listOf("Portero", "Defensa central", "Lateral", "Mediocampista", "Extremo", "Delantero")
    val equipmentOptions = listOf("Balón", "Conos", "Escalera de agilidad", "Bandas elásticas", "Pesas / gimnasio", "Vallas", "No tengo equipamiento")
    val goals = listOf("Mejorar rendimiento", "Mejorar técnica", "Aumentar velocidad", "Mejorar resistencia", "Ganar fuerza", "Prepararme para pruebas", "Mejorar táctica")

    MaterialTheme(colorScheme = lightColorScheme(primary = OnboardLime, background = OnboardBg, surface = OnboardCard, onSurface = OnboardWhite, onBackground = OnboardWhite, onPrimary = Color.White)) {
        Column(
            Modifier.fillMaxSize().background(OnboardBg).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text("FUTBOL PRO", color = OnboardWhite, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(5.dp))
            Text("VAMOS A CONOCER TU JUEGO", color = OnboardLime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(4) { index ->
                    Box(Modifier.weight(1f).height(5.dp).background(if (index <= step) OnboardLime else Color(0xFFD8E5EA), RoundedCornerShape(8.dp)))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("PASO ${step + 1} DE 4", color = OnboardMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(
                listOf("Tu perfil", "Tus objetivos", "Tu disponibilidad", "Tu FUTBOL PRO")[step],
                color = OnboardWhite, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold
            )
            Text(
                listOf("Primero elegiremos tu espacio de trabajo.", "Personalizaremos las herramientas para tu función.", "Ajustaremos tu semana y tus recursos.", "Últimos detalles para configurar tu cuenta.")[step],
                color = OnboardMuted, fontSize = 12.sp
            )
            Spacer(Modifier.height(18.dp))
            when (step) {
                0 -> {
                    OnboardChoice("¿Cómo vas a usar FUTBOL PRO?", if (userRole == "coach") "Entrenador" else "Jugador", listOf("Jugador", "Entrenador")) { userRole = if (it == "Entrenador") "coach" else "player" }
                    OnboardField(if (userRole == "coach") "¿Cómo te llamas, entrenador?" else "¿Cómo te llamas?") {
                        OutlinedTextField(playerName, { playerName = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Tu nombre") })
                    }
                    if (userRole == "coach") {
                        OnboardChoice("¿Cuánto tiempo llevas entrenando?", coachExperience, listOf("Estoy empezando", "Menos de 1 año", "1–3 años", "4–7 años", "Más de 7 años")) { coachExperience = it }
                        OnboardChoice("¿A qué categoría entrenas?", coachingCategory, listOf("Fútbol base", "Juvenil", "Amateur", "Semiprofesional", "Profesional", "Entrenamiento personal", "Varias categorías")) { coachingCategory = it }
                        OnboardField("¿Cómo se llama tu equipo o academia?") {
                            OutlinedTextField(teamName, { teamName = it }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        }
                    } else {
                    OnboardChoice("¿En qué grupo de edad estás?", ageGroup, listOf("Menos de 13 años", "13–15 años", "16–17 años", "18–24 años", "25–34 años", "35 años o más", "Prefiero no decirlo")) { ageGroup = it }
                    OnboardChoice("¿Cuál es tu posición principal?", position, positions) { position = it }
                    OnboardChoice("¿Con qué pie juegas mejor?", foot, listOf("Derecho", "Izquierdo", "Ambos")) { foot = it }
                    OnboardChoice("¿Qué nivel tienes actualmente?", level, listOf("Principiante", "Intermedio", "Avanzado", "Competitivo")) { level = it }
                    OnboardChoice("¿Cuánto tiempo llevas jugando?", experience, listOf("Estoy empezando", "Menos de 1 año", "1–3 años", "4–7 años", "Más de 7 años")) { experience = it }
                    }
                }
                1 -> {
                    OnboardChoice("¿Cuál es tu objetivo principal?", goal, goals) { goal = it }
                    OnboardChoice("¿Qué más quieres mejorar?", secondaryGoal, goals.filter { it != goal }) { secondaryGoal = it }
                    OnboardInfo("Tu plan se centrará primero en tu objetivo principal. La IA podrá ajustar el plan según tus resultados y comentarios.")
                }
                2 -> {
                    OnboardChoice("¿Cuántos días puedes entrenar por semana?", days, listOf("1 día", "2 días", "3 días", "4 días", "5 días", "6 días", "7 días")) { days = it }
                    OnboardChoice("¿Cuánto tiempo tienes por sesión?", duration, listOf("15–20 minutos", "30 minutos", "45–60 minutos", "60–90 minutos", "Más de 90 minutos")) { duration = it }
                    OnboardChoice("¿Actualmente perteneces a un equipo?", teamStatus, listOf("Sí, estoy en un equipo", "No, entreno por mi cuenta", "Estoy en una academia o escuela", "Juego con amigos")) { teamStatus = it }
                    OnboardChoice("¿Dónde entrenas o qué instalaciones tienes?", trainingEnvironment, listOf("Solo en casa", "En gimnasio", "En campo con mi equipo", "En parque o espacio abierto", "Casa y gimnasio", "Campo y gimnasio", "En varios lugares")) { trainingEnvironment = it }
                    OnboardChoice("¿Dónde entrenas principalmente?", location, listOf("Campo de fútbol", "Gimnasio", "Casa", "Parque / espacio abierto", "Un poco de todo")) { location = it }
                    OnboardInfo("Selecciona el material que tienes disponible:")
                    equipmentOptions.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                equipment = if (item in equipment) equipment - item else equipment + item
                            }.padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = item in equipment, onCheckedChange = { checked ->
                                equipment = if (checked) equipment + item else equipment - item
                            }, colors = CheckboxDefaults.colors(checkedColor = OnboardLime, checkmarkColor = OnboardBg))
                            Text(item, color = OnboardWhite, fontSize = 13.sp)
                        }
                    }
                }
                3 -> {
                    OnboardChoice("¿Cómo prefieres que te entrene la IA?", style, listOf("Equilibrado", "Exigente y directo", "Explicaciones detalladas", "Motivador y positivo", "Breve y práctico")) { style = it }
                    OnboardInfo("Tu perfil inicial quedará guardado en tu cuenta. Podrás cambiar estos datos desde Mi perfil y completar más información después.")
                    OnboardInfo("La app utiliza tus respuestas para personalizar sugerencias deportivas. No sustituye a un entrenador, nutricionista ni profesional sanitario.")
                    if (ageGroup == "Menos de 13 años") {
                        OnboardInfo("Si tienes menos de 13 años, pide a tu padre, madre o tutor que revise el uso de la app y sus condiciones antes de continuar.")
                    }
                }
            }
            if (error.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = Color(0xFFFFB86B), fontSize = 12.sp)
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (step > 0) {
                    OutlinedButton(onClick = { step--; error = "" }, modifier = Modifier.weight(1f)) { Text("Atrás") }
                }
                Button(
                    onClick = {
                        error = ""
                        if (step == 0 && playerName.isBlank()) {
                            error = "Escribe tu nombre para continuar."
                        } else if (step < 3) {
                            step++
                        } else {
                            scope.launch {
                                busy = true
                                try {
                                    val data = JSONObject()
                                        .put("player_name", playerName.trim())
                                        .put("user_role", userRole)
                                        .put("coach_experience", coachExperience)
                                        .put("team_name", teamName.trim())
                                        .put("coaching_category", coachingCategory)
                                        .put("age_group", ageGroup)
                                        .put("position", position)
                                        .put("preferred_foot", foot)
                                        .put("skill_level", level)
                                        .put("experience", experience)
                                        .put("primary_goal", goal)
                                        .put("secondary_goal", secondaryGoal)
                                        .put("training_days_per_week", days)
                                        .put("session_duration", duration)
                                        .put("training_location", location)
                                        .put("team_status", teamStatus)
                                        .put("training_environment", trainingEnvironment)
                                        .put("equipment", JSONArray(equipment.toList()))
                                        .put("coach_style", style)
                                    prefs.edit()
                                        .putString("name", playerName.trim())
                                        .putString("user_role", userRole)
                                        .putString("team_name", teamName.trim())
                                        .putString("coaching_category", coachingCategory)
                                        .putString("position", position)
                                        .putString("preferred_foot", foot)
                                        .putString("level", level)
                                        .putString("goal", goal)
                                        .putString("age_group", ageGroup)
                                        .putString("team_status", teamStatus)
                                        .putString("training_environment", trainingEnvironment)
                                        .putString("onboarding_data", data.toString())
                                        .apply()
                                    SupabaseRest.saveOnboarding(prefs, data)
                                    onComplete()
                                } catch (e: Exception) {
                                    error = (e.message ?: "No se pudo guardar el perfil.") + " Puedes intentarlo de nuevo."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OnboardLime, contentColor = OnboardBg),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text(if (busy) "Guardando..." else if (step == 3) "Guardar mi perfil" else "Continuar", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Puedes actualizar tus respuestas más adelante.", color = OnboardMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun OnboardField(label: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(bottom = 13.dp)) {
        Text(label, color = OnboardMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        content()
    }
}

@Composable
private fun OnboardChoice(label: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(label, color = OnboardMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Text(value, color = OnboardWhite)
                Spacer(Modifier.weight(1f))
                Text("⌄", color = OnboardLime)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
                }
            }
        }
    }
}

@Composable
private fun OnboardInfo(message: String) {
    Surface(color = OnboardCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Text(message, color = OnboardMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(13.dp))
    }
}
