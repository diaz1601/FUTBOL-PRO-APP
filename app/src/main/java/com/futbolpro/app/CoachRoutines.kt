package com.futbolpro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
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
        Modifier.fillMaxSize().background(FutbolThemeBg).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Text("TU PLAN DE EQUIPO", color = Color(0xFF13A879), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("Mis rutinas", color = FutbolThemeInk, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("Aquí aparecen las sesiones que tu entrenador te asigna.", color = FutbolThemeMuted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { scope.launch { reload() } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(7.dp))
            Text(if (busy) "Actualizando..." else "Actualizar rutinas")
        }
        if (message.isNotBlank()) {
            Text(message, color = Color(0xFFE28A34), fontSize = 11.sp, modifier = Modifier.padding(vertical = 10.dp))
        }
        if (!busy && routines.isEmpty() && message.isBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = FutbolThemeCard), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Assignment, null, tint = Color(0xFF13A879), modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Todavía no tienes rutinas asignadas", color = FutbolThemeInk, fontWeight = FontWeight.Bold)
                    Text("Cuando un entrenador te envíe una sesión, la verás aquí.", color = FutbolThemeMuted, fontSize = 11.sp)
                }
            }
        }
        routines.forEach { routine ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = FutbolThemeCard),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(routine.title, color = FutbolThemeInk, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (routine.status == "completed") {
                            Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF13A879))
                        }
                    }
                    Text(routine.createdAt.take(10), color = FutbolThemeMuted, fontSize = 9.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(routine.instructions, color = FutbolThemeInk, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(10.dp))
                    if (routine.status == "completed") {
                        Text("SESIÓN COMPLETADA", color = Color(0xFF13A879), fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13A879))
                        ) { Text("Marcar como completada") }
                    }
                }
            }
        }
    }
}
