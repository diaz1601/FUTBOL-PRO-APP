package com.futbolpro.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF090D0B)
private val Panel = Color(0xFF151D19)
private val Lime = Color(0xFFB7F34A)
private val Muted = Color(0xFF9AA69E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FutbolProApp() }
    }
}

@Composable
fun FutbolProApp() {
    var tab by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("Jugador") }
    var position by remember { mutableStateOf("Delantero") }
    var level by remember { mutableStateOf("Intermedio") }
    var goal by remember { mutableStateOf("Mejorar rendimiento") }
    var water by remember { mutableIntStateOf(0) }
    var sessions by remember { mutableIntStateOf(0) }
    val titles = listOf("Inicio", "Entrenar", "Nutrición", "Coach IA", "Mi perfil")
    val icons = listOf(Icons.Filled.Home, Icons.Filled.FitnessCenter, Icons.Filled.Restaurant, Icons.Filled.AutoAwesome, Icons.Filled.Person)
    MaterialTheme(colorScheme = darkColorScheme(primary = Lime, background = Bg, surface = Panel, onPrimary = Bg)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel) {
                titles.forEachIndexed { i, title ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(icons[i], null) },
                        label = { Text(title, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Lime, selectedTextColor = Lime, indicatorColor = Color(0xFF293522), unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().background(Bg).padding(padding).verticalScroll(rememberScrollState()).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("FUTBOL", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Text(" PRO", color = Lime, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    Text("● EN FORMA", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(20.dp))
                when (tab) {
                    0 -> HomeScreen(name, position, level, water, sessions, { tab = 1 }, { water++ })
                    1 -> TrainingScreen(position, level, { sessions++ })
                    2 -> NutritionScreen()
                    3 -> CoachScreen(name, position, level, goal)
                    else -> ProfileScreen(name, { name = it }, position, { position = it }, level, { level = it }, goal, { goal = it }, water, { water = it })
                }
            }
        }
    }
}

@Composable fun Heading(text: String) { Text(text, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(12.dp)) }
@Composable fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) { Column(Modifier.padding(16.dp), content = content) }
}
@Composable fun ActionButton(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg), modifier = Modifier.fillMaxWidth()) { Text(text, fontWeight = FontWeight.Bold) }
}
@Composable fun HomeScreen(name: String, position: String, level: String, water: Int, sessions: Int, train: () -> Unit, drink: () -> Unit) {
    Text("¡Vamos, $name!", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
    Text("Hoy es un buen día para mejorar.", color = Muted)
    Spacer(Modifier.height(18.dp))
    PanelCard { Text("TU OBJETIVO DE HOY", color = Lime, fontWeight = FontWeight.Bold); Text("Entrena con inteligencia. Progresa cada día.", color = Color.White, fontSize = 18.sp); Spacer(Modifier.height(12.dp)); ActionButton("Ver entrenamiento", train) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { StatCard("AGUA", "$water vasos", Modifier.weight(1f)); StatCard("SESIONES", "$sessions", Modifier.weight(1f)) }
    PanelCard { Text("HIDRATACIÓN", color = Lime, fontWeight = FontWeight.Bold); Text("Lleva un registro sencillo de lo que bebes.", color = Color.White); Spacer(Modifier.height(8.dp)); ActionButton("Añadir un vaso", drink) }
    PanelCard { Text("TU PERFIL", color = Lime); Text("$position · Nivel $level", color = Color.White) }
}
@Composable fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) { Column(Modifier.padding(14.dp)) { Text(label, color = Muted, fontSize = 11.sp); Text(value, color = Lime, fontSize = 20.sp, fontWeight = FontWeight.Bold) } }
}
@Composable fun TrainingScreen(position: String, level: String, done: () -> Unit) {
    Heading("Entrenamiento")
    Text("Plan orientativo para $position · $level", color = Muted)
    val drills = listOf("Calentamiento dinámico — 8 min", "Control y conducción — 3 × 4 min", "Pases y primer toque — 4 × 2 min", "Aceleraciones cortas — 5 repeticiones", "Vuelta a la calma — 5 min")
    drills.forEachIndexed { i, d -> PanelCard { Text("0${i+1}", color = Lime, fontWeight = FontWeight.Bold); Text(d, color = Color.White, fontSize = 16.sp) } }
    Text("Adapta la intensidad a tu condición y evita entrenar con dolor.", color = Muted, fontSize = 12.sp)
    ActionButton("Marcar sesión completada", done)
}
@Composable fun NutritionScreen() {
    Heading("Nutrición deportiva")
    Text("Ideas generales para comer suficiente y recuperarte.", color = Muted)
    listOf("DESAYUNO" to "Avena con leche o yogur, fruta y frutos secos.", "COMIDA" to "Arroz o patata, pollo/legumbres y verduras.", "ANTES DE ENTRENAR" to "Plátano, tostada o yogur, según tolerancia.", "DESPUÉS DE ENTRENAR" to "Agua y una comida con carbohidratos y proteína.", "MERIENDA" to "Fruta y yogur o un sándwich sencillo.").forEach { (a,b) -> PanelCard { Text(a, color = Lime, fontWeight = FontWeight.Bold); Text(b, color = Color.White) } }
    Text("No es una dieta médica ni un plan para perder peso. Si eres menor, prioriza crecimiento, energía suficiente y habla con un adulto responsable o profesional para necesidades especiales.", color = Muted, fontSize = 12.sp)
}
@Composable fun CoachScreen(name: String, position: String, level: String, goal: String) {
    Heading("Coach IA")
    PanelCard { Text("TU RECOMENDACIÓN", color = Lime, fontWeight = FontWeight.Bold); Text("Hola $name. Como jugador de $position de nivel $level, enfócate hoy en técnica limpia, control del balón y recuperación.", color = Color.White); Spacer(Modifier.height(8.dp)); Text("Objetivo: $goal", color = Muted) }
    PanelCard { Text("CONSEJO DEL DÍA", color = Lime, fontWeight = FontWeight.Bold); Text("Calienta antes de empezar, aumenta la dificultad poco a poco y duerme lo suficiente. Si aparece dolor, detente.", color = Color.White) }
    Text("Nota: esta primera versión usa recomendaciones locales basadas en tu perfil; todavía no está conectada a un modelo de IA en internet.", color = Muted, fontSize = 12.sp)
}
@Composable fun ProfileScreen(name: String, setName: (String) -> Unit, position: String, setPosition: (String) -> Unit, level: String, setLevel: (String) -> Unit, goal: String, setGoal: (String) -> Unit, water: Int, setWater: (Int) -> Unit) {
    Heading("Mi perfil")
    PanelCard {
        Text("Nombre", color = Lime); OutlinedTextField(name, setName, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(8.dp)); Text("Posición", color = Lime); Choice(position, listOf("Portero","Defensa","Mediocampista","Delantero"), setPosition)
        Text("Nivel", color = Lime); Choice(level, listOf("Principiante","Intermedio","Avanzado"), setLevel)
        Text("Objetivo", color = Lime); Choice(goal, listOf("Mejorar rendimiento","Ganar técnica","Aumentar resistencia","Mejorar velocidad"), setGoal)
    }
    PanelCard { Text("Registro de agua", color = Lime, fontWeight = FontWeight.Bold); Text("$water vasos registrados", color = Color.White); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onClick = { setWater((water - 1).coerceAtLeast(0)) }) { Text("−") }; OutlinedButton(onClick = { setWater(water + 1) }) { Text("+ Añadir vaso") } } }
}
@Composable fun Choice(value: String, options: List<String>, change: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(value, color = Color.White); Spacer(Modifier.weight(1f)); Icon(Icons.Filled.ArrowDropDown, null) }
        DropdownMenu(expanded, { expanded = false }) { options.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { change(it); expanded = false }) } }
    }
}
