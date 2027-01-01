package com.futbolpro.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ayuda contextual completamente interna a FUTBOL PRO.
 * No crea ventanas del sistema, servicios en segundo plano ni permisos especiales.
 */
@Composable
internal fun FutbolHelpBubble(page: Int, extra: String) {
    var expanded by remember(page, extra) { mutableStateOf(false) }

    val (title, message) = when {
        extra == "settings" -> "Consejo de configuración" to
            "Revisa tus preferencias, privacidad y notificaciones desde este apartado."
        extra == "more" -> "Accesos rápidos" to
            "Desde aquí puedes abrir otras secciones sin llenar la pantalla principal."
        page == 0 -> "Tu espacio de jugador" to
            "Completa tu perfil y registra tus entrenamientos para seguir tu evolución."
        page == 1 -> "Entrena con un objetivo" to
            "Elige primero dónde entrenar y después selecciona uno o varios objetivos. La rutina se adapta a tus elecciones."
        page == 2 -> "Sigue tu progreso" to
            "Registra tus sesiones y consulta tus estadísticas para ver tu constancia."
        page == 3 -> "IA del Jugador" to
            "Aquí se concentran las herramientas de inteligencia artificial. Revisa cualquier coste antes de enviar un análisis."
        page == 4 -> "Tu perfil" to
            "Mantén actualizados tu posición, nivel y datos deportivos para que tus herramientas sean más útiles."
        page == 13 -> "GPS y actividad" to
            "Inicia el seguimiento solo cuando vayas a registrar una actividad. Puedes detenerlo al terminar."
        page == 14 -> "Tus vídeos" to
            "Subir un vídeo no inicia un análisis de IA. La app debe pedirte confirmación antes de cualquier análisis que pueda generar costes."
        page == 17 -> "CV futbolístico" to
            "Completa tus datos deportivos y revisa el resultado antes de compartirlo."
        else -> "Ayuda rápida" to
            "Explora las secciones desde el menú. Tus datos y herramientas están organizados dentro de FUTBOL PRO."
    }

    Column(horizontalAlignment = Alignment.End) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(0.86f).padding(bottom = 10.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = FutbolThemeCard),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                            Text(title, color = FutbolThemeInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        IconButton(onClick = { expanded = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar ayuda", tint = FutbolThemeMuted)
                        }
                    }
                    Text(message, color = FutbolThemeInk, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Consejo dentro de la app · Sin permisos especiales",
                        color = FutbolThemeMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = { expanded = !expanded },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color(0xFF07130D)
        ) {
            Icon(
                imageVector = if (expanded) Icons.Filled.Close else Icons.Filled.Lightbulb,
                contentDescription = if (expanded) "Cerrar ayuda" else "Abrir ayuda rápida"
            )
        }
    }
}
