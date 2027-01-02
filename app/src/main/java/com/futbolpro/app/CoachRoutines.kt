package com.futbolpro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun AssignedRoutinesPage(prefs: android.content.SharedPreferences) {
    val scope = rememberCoroutineScope()
    var routines by remember { mutableStateOf(listOf<AssignedCoachRoutine>()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    suspend fun reload() {
        busy = true
        try {
            routines = SupabaseRest.getMyCoachRoutines(prefs)
            message = ""
        } catch (e: Exception) {
            message = e.message ?: "No se pudieron cargar tus rutinas."
        }
        busy = false
    }

    LaunchedEffect(Unit) { reload() }

    Column(
        Modifier.fillMaxSize().background(FutbolThemeBg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TU PLAN DE EQUIPO", color = Color(0xFF13A879), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("Mis rutinas", color = FutbolThemeInk, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Organiza tus sesiones y sigue las indicaciones de tu entrenador.", color = FutbolThemeMuted, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Surface(color = FutbolThemeCard, shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = Color(0xFF13A879), modifier = Modifier.padding(13.dp).size(25.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = FutbolThemeCard), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("RESUMEN DE SESIONES", color = FutbolThemeMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                    Text(routines.size.toString() + " rutinas recibidas", color = FutbolThemeInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(routines.count { it.status == "completed" }.toString() + " completadas", color = Color(0xFF13A879), fontSize = 10.sp)
                }
                Surface(color = Color(0xFF13A879).copy(alpha = .12f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF13A879), modifier = Modifier.padding(12.dp).size(26.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { scope.launch { reload() } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(7.dp))
            Text(if (busy) "Actualizando rutinas..." else "Actualizar rutinas")
        }
        if (busy) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFF13A879))
        }
        if (message.isNotBlank()) {
            Text(message, color = Color(0xFFE28A34), fontSize = 11.sp, modifier = Modifier.padding(vertical = 10.dp))
        }
        if (!busy && routines.isEmpty() && message.isBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = FutbolThemeCard), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(color = Color(0xFF13A879).copy(alpha = .12f), shape = RoundedCornerShape(18.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = Color(0xFF13A879), modifier = Modifier.padding(16.dp).size(34.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Tu plan está esperando", color = FutbolThemeInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(5.dp))
                    Text("Cuando tu entrenador te asigne una sesión, aparecerá aquí con sus instrucciones.", color = FutbolThemeMuted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        if (routines.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("TODAS TUS SESIONES", color = FutbolThemeMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        routines.forEachIndexed { index, routine ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = FutbolThemeCard),
                shape = RoundedCornerShape(19.dp)
            ) {
                Column(Modifier.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Color(0xFF13A879).copy(alpha = .12f), shape = RoundedCornerShape(11.dp)) {
                            Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = Color(0xFF13A879), modifier = Modifier.padding(10.dp).size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("SESIÓN " + (index + 1), color = Color(0xFF13A879), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                            Text(routine.title, color = FutbolThemeInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        if (routine.status == "completed") {
                            Surface(color = Color(0xFF13A879).copy(alpha = .12f), shape = RoundedCornerShape(20.dp)) {
                                Text("COMPLETADA", color = Color(0xFF13A879), fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                            }
                        } else {
                            Surface(color = Color(0xFFE28A34).copy(alpha = .13f), shape = RoundedCornerShape(20.dp)) {
                                Text("PENDIENTE", color = Color(0xFFE28A34), fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("ASIGNADA: " + routine.createdAt.take(10), color = FutbolThemeMuted, fontSize = 9.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(routine.instructions, color = FutbolThemeInk, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    if (routine.status == "completed") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF13A879), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("¡Buen trabajo! Esta sesión ya está completada.", color = Color(0xFF13A879), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    message = try {
                                        SupabaseRest.completeCoachRoutine(prefs, routine.id)
                                        reload()
                                        "Rutina completada."
                                    } catch (e: Exception) {
                                        e.message ?: "No se pudo actualizar la rutina."
                                    }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13A879)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, null); Spacer(Modifier.width(7.dp))
                            Text("Marcar como completada", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
