package com.futbolpro.app

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AvatarBg = Color(0xFF17231A)
private val AvatarLime = Color(0xFF13A879)
private val skinOptions = listOf(Color(0xFFF4C9A8), Color(0xFFD99B72), Color(0xFFAD704C), Color(0xFF75452F), Color(0xFF5A382B))
private val hairOptions = listOf(Color(0xFF241A16), Color(0xFF573A25), Color(0xFFB77A35), Color(0xFF292D35), Color(0xFFB9B6A8))
private val shirtOptions = listOf(Color(0xFFC2F36B), Color(0xFF2878D0), Color(0xFFE64B4B), Color(0xFFF2F2F2), Color(0xFF8C54C8), Color(0xFF20252B))

@Composable
fun CoachAvatar(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) { FutbolAvatar(112.dp, coach = true) }
}

@Composable
fun PlayerAvatarEditor(prefs: SharedPreferences) {
    var skinIndex by remember { mutableIntStateOf(prefs.getInt("avatar_skin", 1).coerceIn(skinOptions.indices)) }
    var hairIndex by remember { mutableIntStateOf(prefs.getInt("avatar_hair", 0).coerceIn(hairOptions.indices)) }
    var shirtIndex by remember { mutableIntStateOf(prefs.getInt("avatar_shirt", 0).coerceIn(shirtOptions.indices)) }
    var avatarStyle by remember { mutableStateOf(prefs.getString("avatar_style", "realistic") ?: "realistic") }

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("MI AVATAR", color = AvatarLime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Crea tu jugador", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text("Elige un avatar realista o crea uno a tu gusto.", color = FutbolThemeMuted, fontSize = 11.sp)
            }
            if (avatarStyle == "realistic") FutbolAvatar(116.dp) else AvatarArt(
                skinOptions[skinIndex], shirtOptions[shirtIndex], hairOptions[hairIndex], Modifier.size(116.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = avatarStyle == "realistic", onClick = {
                avatarStyle = "realistic"; prefs.edit().putString("avatar_style", avatarStyle).apply()
            }, label = { Text("Avatar 3D realista") })
            FilterChip(selected = avatarStyle == "custom", onClick = {
                avatarStyle = "custom"; prefs.edit().putString("avatar_style", avatarStyle).apply()
            }, label = { Text("Crear el mío") })
        }
        if (avatarStyle == "custom") {
        Text("TONO DE PIEL", color = Color(0xFF91A095), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        PaletteRow(skinOptions, skinIndex) {
            skinIndex = it
            prefs.edit().putInt("avatar_skin", it).apply()
        }
        Spacer(Modifier.height(7.dp))
        Text("CABELLO", color = Color(0xFF91A095), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        PaletteRow(hairOptions, hairIndex) {
            hairIndex = it
            prefs.edit().putInt("avatar_hair", it).apply()
        }
        Spacer(Modifier.height(7.dp))
        Text("UNIFORME", color = Color(0xFF91A095), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        PaletteRow(shirtOptions, shirtIndex) {
            shirtIndex = it
            prefs.edit().putInt("avatar_shirt", it).apply()
        }
        }
        Text("Tu avatar queda guardado en este teléfono.", color = FutbolThemeMuted, fontSize = 9.sp)
    }
}

@Composable
private fun PaletteRow(colors: List<Color>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        colors.forEachIndexed { index, color ->
            Box(
                Modifier.size(30.dp).clip(CircleShape)
                    .background(color)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                if (selected == index) Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color.White, style = Stroke(width = 3.dp.toPx()), radius = size.minDimension * .42f)
                }
            }
        }
    }
}

@Composable
private fun AvatarArt(skin: Color, shirt: Color, hair: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.clip(CircleShape).background(AvatarBg)) {
        val w = size.width
        val h = size.height
        drawCircle(Color(0xFF25372A), radius = w * .48f, center = Offset(w * .5f, h * .5f))
        drawRoundRect(shirt, Offset(w * .13f, h * .61f), Size(w * .74f, h * .42f), androidx.compose.ui.geometry.CornerRadius(w * .18f))
        drawRoundRect(skin, Offset(w * .42f, h * .49f), Size(w * .16f, h * .19f), androidx.compose.ui.geometry.CornerRadius(w * .04f))
        drawOval(skin, Offset(w * .27f, h * .12f), Size(w * .46f, h * .48f))
        drawArc(hair, 180f, 180f, true, Offset(w * .25f, h * .08f), Size(w * .5f, h * .30f))
        drawCircle(Color(0xFF29231F), w * .022f, Offset(w * .41f, h * .37f))
        drawCircle(Color(0xFF29231F), w * .022f, Offset(w * .59f, h * .37f))
        drawLine(Color(0xFF8E4E3E), Offset(w * .45f, h * .49f), Offset(w * .55f, h * .49f), w * .012f)
        drawCircle(Color.White.copy(alpha = .9f), w * .035f, Offset(w * .5f, h * .79f))
    }
}

@Composable
fun ExerciseVideoButton(exerciseName: String, category: String) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val search = Uri.encode("$exerciseName fútbol $category demostración ejercicio español")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$search"))
            try { context.startActivity(intent) } catch (_: Exception) { }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AvatarLime)
    ) {
        Icon(Icons.Filled.PlayCircle, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text("Ver demostración en vídeo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
