package com.futbolpro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val CoachGreen = Color(0xFF13A879)
private val CoachInk get() = FutbolThemeInk
private val CoachMuted get() = FutbolThemeMuted
private val CoachBg get() = FutbolThemeBg

@Composable
fun CoachDashboard(prefs: android.content.SharedPreferences, onLogout: () -> Unit) {
    val userKey = prefs.getString("sb_user_id", "local") ?: "local"
    val scope = rememberCoroutineScope()
    var tab by remember(userKey) { mutableStateOf("Panel") }
    var inviteCode by remember(userKey) { mutableStateOf("") }
    var generatedCode by remember(userKey) { mutableStateOf("") }
    var message by remember(userKey) { mutableStateOf("") }
    var busy by remember(userKey) { mutableStateOf(false) }
    var playerRecords by remember(userKey) { mutableStateOf(listOf<CoachPlayerRecord>()) }
    var playerLoadMessage by remember(userKey) { mutableStateOf("") }
    var selectedPlayerIds by remember(userKey) { mutableStateOf(setOf<String>()) }
    var routineMessage by remember(userKey) { mutableStateOf("") }
    var routineTitle by remember(userKey) { mutableStateOf("Sesión técnica individual") }
    var routineBody by remember(userKey) { mutableStateOf("Calentamiento: 10 min\nControl orientado: 3 x 5 min\nPase y recepción: 4 x 4 min\nJuego aplicado: 10 min\nVuelta a la calma: 5 min") }
    var aiQuestion by remember(userKey) { mutableStateOf("") }
    var aiAnswer by remember(userKey) { mutableStateOf("Soy el asistente del cuerpo técnico. Puedo ayudarte con planificación, táctica, cargas, ejercicios y evaluación.") }
    var aiBusy by remember(userKey) { mutableStateOf(false) }
    val context = LocalContext.current
    val coachName = prefs.getString("name", "Entrenador") ?: "Entrenador"
    val team = prefs.getString("team_name", "Mi equipo") ?: "Mi equipo"

    LaunchedEffect(userKey) {
        if (prefs.getBoolean("coach_link_sql_ready", true)) {
            try {
                playerRecords = SupabaseRest.getCoachPlayerRecords(prefs)
                playerLoadMessage = ""
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                playerLoadMessage = "No se pudo cargar la plantilla. Comprueba tu conexión e inténtalo de nuevo."
            }
        } else {
            playerLoadMessage = "La conexión de entrenador no está configurada."
        }
    }
    Column(Modifier.fillMaxSize().background(CoachBg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(color = CoachGreen.copy(alpha = .14f), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Filled.Sports, null, tint = CoachGreen, modifier = Modifier.padding(13.dp).size(30.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("FUTBOL PRO · MODO ENTRENADOR", color = CoachGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Hola, $coachName", color = CoachInk, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text(team, color = CoachMuted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
                IconButton(onClick = { darkMode = !darkMode; setFutbolTheme(prefs, darkMode) }) {
                    Icon(if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode, "Cambiar tema", tint = CoachGreen)
                }
                IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Filled.Logout, "Cerrar sesión", tint = CoachMuted) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Panel", "Plantilla", "Planificación", "Rutinas", "IA", "Táctica").forEach {
                FilterChip(selected = tab == it, onClick = { tab = it }, label = { Text(it, fontSize = 10.sp) })
            }
        }
        Spacer(Modifier.height(12.dp))
        when (tab) {
            "Panel" -> {
                CoachCard {
                    Text("CENTRO DE MANDO", color = CoachGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("Organiza tu equipo desde un solo lugar.", color = CoachInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoachStat("Jugadores vinculados", playerRecords.size.toString(), Modifier.weight(1f))
                        CoachStat("Categoría", prefs.getString("coaching_category", "Fútbol base") ?: "Fútbol base", Modifier.weight(1f))
                    }
                    Text("Herramientas disponibles para preparar sesiones, revisar el progreso y coordinar a tu plantilla.", color = CoachMuted, fontSize = 11.sp)
                }
                CoachCard {
                    Text("VINCULAR JUGADORES", color = CoachGreen, fontWeight = FontWeight.Bold)
                    Text("Genera una invitación. Comparte el código con tu jugador; él debe introducirlo y aceptar desde su propia cuenta.", color = CoachMuted, fontSize = 11.sp)
                    if (playerLoadMessage.isNotBlank()) {
                        Text(playerLoadMessage, color = Color(0xFFE28A34), fontSize = 10.sp)
                    }
                    Button(enabled = !busy, onClick = {
                        scope.launch {
                            busy = true
                            message = try {
                                generatedCode = SupabaseRest.createCoachInvite(prefs)
                                "Código creado. Compártelo únicamente con el jugador correspondiente."
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                e.message ?: "No se pudo crear el código."
                            } finally {
                                busy = false
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CoachGreen)) {
                        Text(if (busy) "Generando..." else "Generar código de invitación")
                    }
                    if (generatedCode.isNotBlank()) {
                        Text("CÓDIGO DE INVITACIÓN", color = CoachMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(generatedCode, color = CoachInk, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                        Text("El jugador debe confirmar la invitación desde su cuenta.", color = CoachMuted, fontSize = 10.sp)
                    }
                    if (message.isNotBlank()) Text(message, color = CoachGreen, fontSize = 11.sp)
                }
            }
            "Plantilla" -> {
                CoachCard {
                    Text("MI PLANTILLA", color = CoachGreen, fontWeight = FontWeight.Bold)
                    Text("${playerRecords.size} cuentas vinculadas", color = CoachInk, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    if (playerRecords.isEmpty()) {
                        Text(
                            playerLoadMessage.ifBlank { "Todavía no hay jugadores vinculados. Genera un código en el Panel y compártelo." },
                            color = if (playerLoadMessage.isBlank()) CoachMuted else Color(0xFFE28A34),
                            fontSize = 11.sp
                        )
                    }
                    playerRecords.forEachIndexed { index, player ->
                        ListItem(headlineContent = { Text(player.displayName, color = CoachInk) }, supportingContent = { Text("Jugador vinculado", color = CoachMuted) }, leadingContent = { Icon(Icons.Filled.Person, null, tint = CoachGreen) })
                        if (index < playerRecords.lastIndex) HorizontalDivider()
                    }
                    OutlinedButton(enabled = !busy, onClick = {
                        scope.launch {
                            busy = true
                            try {
                                playerRecords = SupabaseRest.getCoachPlayerRecords(prefs)
                                playerLoadMessage = ""
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                playerLoadMessage = "No se pudo cargar la plantilla. Comprueba tu conexión e inténtalo de nuevo."
                            } finally {
                                busy = false
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Actualizar plantilla") }
                }
            }
            "Planificación" -> {
                CoachCard {
                    Text("PLANIFICACIÓN DE ENTRENAMIENTOS", color = CoachGreen, fontWeight = FontWeight.Bold)
                    Text("Plan semanal", color = CoachInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("• Lunes: técnica individual y control orientado\n• Martes: velocidad y coordinación\n• Miércoles: recuperación activa\n• Jueves: táctica por líneas\n• Viernes: balón parado y estrategia\n• Sábado: partido o juego aplicado\n• Domingo: descanso", color = CoachMuted, fontSize = 12.sp, lineHeight = 20.sp)
                    Text("Ajusta las cargas a la edad, nivel, calendario y recuperación de cada jugador.", color = CoachMuted, fontSize = 10.sp)
                }
                CoachCard {
                    Text("GESTIÓN DEL CUERPO TÉCNICO", color = CoachGreen, fontWeight = FontWeight.Bold)
                    Text("Usa el apartado de notas para registrar objetivos de la semana, observaciones y acuerdos del equipo.", color = CoachMuted, fontSize = 11.sp)
                    var notes by remember { mutableStateOf(prefs.getString("pro_coach_notes", "") ?: "") }
                    OutlinedTextField(notes, { notes = it; prefs.edit().putString("pro_coach_notes", it).apply() }, modifier = Modifier.fillMaxWidth(), minLines = 4, label = { Text("Notas del entrenador") })
                }
            }
            "Rutinas" -> {
                CoachCard {
                    Text("CREADOR DE RUTINAS", color = CoachGreen, fontWeight = FontWeight.Bold)
                    Text("Prepara una sesión y compártela con tus jugadores.", color = CoachInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(routineTitle, { routineTitle = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Nombre de la rutina") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(routineBody, { routineBody = it }, modifier = Modifier.fillMaxWidth(), minLines = 7, label = { Text("Bloques, ejercicios, series, descansos y duración") })
                    Text("ASIGNAR DENTRO DE FUTBOL PRO", color = CoachGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (playerRecords.isEmpty()) {
                        Text("Todavía no hay jugadores vinculados. En Panel genera un código y pide a cada jugador que lo acepte.", color = CoachMuted, fontSize = 10.sp)
                    } else {
                        playerRecords.forEach { player ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = player.userId in selectedPlayerIds, onCheckedChange = { checked ->
                                    selectedPlayerIds = if (checked) selectedPlayerIds + player.userId else selectedPlayerIds - player.userId
                                })
                                Text(player.displayName, color = CoachInk, fontSize = 12.sp)
                            }
                        }
                        Button(enabled = !busy && selectedPlayerIds.isNotEmpty() && routineTitle.isNotBlank() && routineBody.isNotBlank(), onClick = {
                            scope.launch {
                                busy = true
                                routineMessage = ""
                                val targets = selectedPlayerIds.toList()
                                val successful = mutableSetOf<String>()
                                val failures = mutableListOf<String>()
                                try {
                                    targets.forEach { playerId ->
                                        try {
                                            SupabaseRest.assignCoachRoutine(prefs, playerId, routineTitle, routineBody)
                                            successful.add(playerId)
                                        } catch (e: kotlinx.coroutines.CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            failures.add(e.message ?: "Error desconocido")
                                        }
                                    }
                                    selectedPlayerIds = selectedPlayerIds - successful
                                    routineMessage = if (failures.isEmpty()) {
                                        "Rutina enviada dentro de FUTBOL PRO a ${successful.size} jugador(es)."
                                    } else {
                                        "Enviada a ${successful.size} jugador(es). No se pudo enviar a ${failures.size}; siguen seleccionados para reintentar. ${failures.first()}"
                                    }
                                } finally {
                                    busy = false
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CoachGreen)) {
                            Icon(Icons.AutoMirrored.Filled.Send, null); Spacer(Modifier.width(7.dp)); Text(if (busy) "Enviando..." else "Asignar rutina a jugadores")
                        }
                    }
                    if (routineMessage.isNotBlank()) Text(routineMessage, color = CoachGreen, fontSize = 10.sp)
                    OutlinedButton(enabled = routineTitle.isNotBlank() && routineBody.isNotBlank(), onClick = {
                        val shareText = "FUTBOL PRO · RUTINA: $routineTitle\n\n$routineBody\n\nCompleta la sesión y registra tu progreso en FUTBOL PRO."
                        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, routineTitle); putExtra(Intent.EXTRA_TEXT, shareText) }
                        context.startActivity(Intent.createChooser(send, "Compartir rutina"))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Compartir también por WhatsApp o correo")
                    }
                }
                CoachCard {
                    Text("PLANTILLA DE SESIÓN", color = CoachGreen, fontWeight = FontWeight.Bold)
                    Text("Incluye siempre: objetivo, calentamiento, parte principal, pausas, vuelta a la calma y criterio para adaptar la carga.", color = CoachMuted, fontSize = 11.sp, lineHeight = 17.sp)
                }
            }
            "IA" -> {
                CoachCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ASISTENTE DEL CUERPO TÉCNICO", color = CoachGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            Text("Prepara tu próxima sesión.", color = CoachInk, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Ideas para planificación, táctica, cargas y ejercicios.", color = CoachMuted, fontSize = 11.sp)
                        }
                        FutbolAvatar(54.dp, coach = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        AssistTag("SERVIDOR SEGURO")
                        AssistTag("IA CONFIGURABLE")
                    }
                }
                CoachCard {
                    Text("PREGUNTAS RÁPIDAS", color = CoachGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text("Elige una idea o escribe tu propia consulta.", color = CoachMuted, fontSize = 11.sp)
                    listOf(
                        "Diseña una sesión de técnica de 60 minutos.",
                        "Propón ejercicios de presión alta para juveniles.",
                        "Organiza una semana con partido el sábado.",
                        "¿Cómo puedo controlar la carga y recuperación?"
                    ).forEach { suggestion ->
                        OutlinedButton(
                            onClick = { aiQuestion = suggestion },
                            modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(suggestion, color = CoachInk, fontSize = 11.sp)
                        }
                    }
                }
                CoachCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("CONSULTA AL ENTRENADOR", color = CoachGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        if (aiBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CoachGreen)
                    }
                    OutlinedTextField(aiQuestion, { aiQuestion = it }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("¿Qué necesitas preparar?") }, placeholder = { Text("Ej.: diseña una semana para 18 jugadores juveniles con partido el sábado.") })
                    Button(enabled = !aiBusy && aiQuestion.isNotBlank(), onClick = {
                        val prompt = "Actúa como asistente técnico de un entrenador de fútbol. Contexto: equipo " + (prefs.getString("team_name", "Mi equipo") ?: "Mi equipo") + ", categoría " + (prefs.getString("coaching_category", "Fútbol base") ?: "Fútbol base") + ". Responde con pasos claros y propuestas realistas. Pregunta: " + aiQuestion
                        scope.launch {
                            aiBusy = true
                            try {
                                aiAnswer = SupabaseRest.askCoach(prefs, prompt).answer
                                aiQuestion = ""
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                aiAnswer = e.message ?: "No se pudo generar una respuesta."
                            } finally {
                                aiBusy = false
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CoachGreen)) {
                        Icon(Icons.Filled.AutoAwesome, null); Spacer(Modifier.width(7.dp)); Text(if (aiBusy) "Preparando..." else "Consultar entrenador")
                    }
                }
                CoachCard {
                    Text("RESPUESTA DEL ENTRENADOR", color = CoachGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text(aiAnswer, color = CoachInk, fontSize = 13.sp, lineHeight = 20.sp)
                    Text("La IA solo estará disponible cuando el endpoint seguro y un proveedor autorizado estén configurados en Supabase. No se afirma que sea gratuita ni se envían claves desde la app.", color = CoachMuted, fontSize = 10.sp)
                }
                CoachCard {
                    Text("RECUERDA", color = CoachGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text("Adapta cada propuesta a la edad, experiencia, calendario y estado físico de tus jugadores. Detén la actividad si alguien siente dolor o malestar.", color = CoachMuted, fontSize = 11.sp, lineHeight = 17.sp)
                }
            }
            else -> {
                CoachCard {
                    Text("PIZARRA TÁCTICA", color = CoachGreen, fontWeight = FontWeight.Bold)
                    Text("Diseña tu formación y prepara movimientos de equipo.", color = CoachMuted, fontSize = 11.sp)
                    Text("La pizarra interactiva está disponible en Centro PRO.", color = CoachInk, fontSize = 13.sp)
                }
                AdvancedHub(prefs)
            }
        }
        Spacer(Modifier.height(12.dp))
        CoachCard {
            Text("HERRAMIENTAS DEL ENTRENADOR", color = CoachGreen, fontWeight = FontWeight.Bold)
            Text("Evaluación individual · control de asistencia · informes de rendimiento · biblioteca de ejercicios · seguimiento de objetivos · planificación táctica · calendario de partidos.", color = CoachMuted, fontSize = 11.sp, lineHeight = 18.sp)
            Text("Algunas herramientas avanzadas se irán activando conforme conectemos sus datos reales.", color = CoachMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun AssistTag(label: String) {
    Surface(color = Color(0xFFE5F4ED), shape = RoundedCornerShape(30.dp)) {
        Text(
            label,
            color = CoachGreen,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable private fun CoachCard(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = FutbolThemeCard)) {
        Column(Modifier.padding(15.dp), content = content)
    }
}
@Composable private fun CoachStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color(0xFFEAF4F0), RoundedCornerShape(12.dp)).padding(11.dp)) {
        Text(label, color = CoachMuted, fontSize = 9.sp)
        Text(value, color = CoachInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
fun PlayerCoachInvitePage(prefs: android.content.SharedPreferences) {
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text("VINCULAR CON MI ENTRENADOR", color = CoachGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("Confirma quién dirige tu entrenamiento.", color = CoachInk, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        CoachCard {
            Text("Tu entrenador debe generar un código de invitación y compartirlo contigo.", color = CoachMuted, fontSize = 12.sp)
            OutlinedTextField(code, { code = it.uppercase().take(12) }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Código de invitación") })
            Button(enabled = !busy && code.trim().length >= 6, onClick = {
                scope.launch {
                    busy = true
                    try {
                        val result = SupabaseRest.acceptCoachInvite(prefs, code)
                        message = "¡Listo! $result"
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message = e.message ?: "No se pudo aceptar la invitación."
                    } finally {
                        busy = false
                    }
                }
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CoachGreen)) {
                Text(if (busy) "Confirmando..." else "Confirmar que es mi entrenador")
            }
            if (message.isNotBlank()) Text(message, color = CoachGreen, fontSize = 11.sp)
        }
        Text("La vinculación requiere que el código esté activo y que tú la confirmes desde tu propia cuenta.", color = CoachMuted, fontSize = 10.sp)
    }
}
