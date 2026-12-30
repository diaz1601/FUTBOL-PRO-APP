package com.futbolpro.app

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val HubCard get() = FutbolThemeCard
private val HubLime = Color(0xFF45E36B)
private val HubMuted get() = FutbolThemeMuted
private val HubWhite get() = FutbolThemeInk

private data class Drill(val name: String, val category: String, val level: String, val minutes: Int, val detail: String)

private val drills = listOf(
    Drill("Conducción en zigzag", "Control", "Todos", 8, "Conduce el balón entre cinco marcas usando ambos pies. Prioriza el control."),
    Drill("Primer toque orientado", "Control", "Todos", 8, "Recibe un pase y orienta el primer toque hacia un espacio libre."),
    Drill("Dominio alternando pies", "Control", "Inicial", 5, "Alterna toques suaves con cada pie y mantén el balón cerca."),
    Drill("Protección del balón", "Control", "Intermedio", 8, "Usa el cuerpo para proteger el balón y cambia de dirección."),
    Drill("Pases contra pared", "Pase", "Todos", 10, "Pasa contra una pared, controla y alterna los pies."),
    Drill("Pase a objetivo", "Pase", "Todos", 8, "Marca una zona y realiza pases rasos buscando precisión."),
    Drill("Pared y desmarque", "Pase", "Intermedio", 10, "Pasa a un compañero, cambia de posición y recibe en movimiento."),
    Drill("Cambio de orientación", "Pase", "Avanzado", 10, "Alterna pases diagonales hacia dos objetivos."),
    Drill("Definición a zonas", "Disparo", "Todos", 10, "Divide la portería en zonas y apunta con disparos controlados."),
    Drill("Remate tras control", "Disparo", "Intermedio", 10, "Controla un pase hacia delante y finaliza con pocos toques."),
    Drill("Pierna menos hábil", "Disparo", "Intermedio", 8, "Realiza disparos suaves y precisos con tu pierna menos hábil."),
    Drill("Volea técnica", "Disparo", "Avanzado", 8, "Practica golpeos técnicos con un compañero y sin forzar."),
    Drill("Amago de cuerpo", "Regate", "Todos", 6, "Finge salir hacia un lado y cambia al otro con un toque corto."),
    Drill("Bicicleta y aceleración", "Regate", "Intermedio", 8, "Practica lentamente la bicicleta y acelera al salir."),
    Drill("Uno contra uno", "Regate", "Intermedio", 10, "En un espacio delimitado, supera al defensor con cambios de ritmo."),
    Drill("Cambios de dirección", "Agilidad", "Todos", 8, "Corre entre marcas, frena con control y cambia de dirección."),
    Drill("Aceleraciones cortas", "Velocidad", "Intermedio", 8, "Haz de cuatro a seis aceleraciones cortas con recuperación completa."),
    Drill("Reacción a señal", "Velocidad", "Todos", 6, "Un compañero da una señal y sales hacia una marca cercana."),
    Drill("Movilidad de cadera y tobillo", "Movilidad", "Todos", 6, "Realiza movimientos controlados sin rebotes ni dolor."),
    Drill("Equilibrio a una pierna", "Fuerza", "Todos", 5, "Mantén el equilibrio sobre una pierna y cambia de lado."),
    Drill("Sentadilla controlada", "Fuerza", "Todos", 6, "Baja solo hasta donde mantengas una postura cómoda y estable."),
    Drill("Puente de glúteos", "Fuerza", "Todos", 6, "Eleva la cadera de forma controlada y baja lentamente."),
    Drill("Plancha adaptada", "Fuerza", "Todos", 4, "Mantén el tronco estable con una variante adecuada a tu nivel."),
    Drill("Pase y escaneo", "Táctica", "Intermedio", 8, "Mira alrededor antes de recibir y decide el siguiente pase."),
    Drill("Rondo de posesión", "Táctica", "Intermedio", 10, "Conserva el balón en grupo y crea líneas de pase."),
    Drill("Desmarque de apoyo", "Táctica", "Todos", 8, "Acércate para apoyar y muévete después de pasar."),
    Drill("Defensa de perfil", "Defensa", "Intermedio", 8, "Adopta una postura equilibrada y evita lanzarte sin control."),
    Drill("Blocaje frontal", "Portero", "Todos", 8, "Recibe balones suaves y asegura el balón contra el pecho."),
    Drill("Desplazamiento lateral", "Portero", "Todos", 6, "Muévete lateralmente con pasos cortos y postura básica."),
    Drill("Salida y distribución", "Portero", "Intermedio", 10, "Practica pases cortos y lanzamientos precisos a objetivos seguros."),
    Drill("Control con planta", "Control", "Todos", 6, "Alterna contactos con la planta y el interior de ambos pies sin alejar el balón."),
    Drill("Recepción perfilada", "Control", "Intermedio", 8, "Coloca el cuerpo de lado, observa antes de recibir y orienta el balón hacia delante."),
    Drill("Conducción con cambios de ritmo", "Control", "Intermedio", 8, "Combina conducción lenta con aceleraciones breves manteniendo el balón cerca."),
    Drill("Pase de primera", "Pase", "Intermedio", 8, "Devuelve el balón de primera a un objetivo, alternando ambos perfiles."),
    Drill("Pase largo por zonas", "Pase", "Avanzado", 10, "Busca zonas amplias con golpeos progresivos y técnica relajada."),
    Drill("Triángulos de pase", "Pase", "Todos", 10, "Forma un triángulo, pasa y cambia de posición para ofrecer una nueva línea."),
    Drill("Remate al primer palo", "Disparo", "Intermedio", 8, "Llega en carrera controlada y dirige el remate a una zona marcada."),
    Drill("Finalización tras pared", "Disparo", "Intermedio", 10, "Combina con un compañero, ataca el espacio y finaliza con precisión."),
    Drill("Finta y salida explosiva", "Regate", "Intermedio", 8, "Engaña con hombros y cadera y sal con un toque hacia el espacio libre."),
    Drill("Slalom con ambos perfiles", "Regate", "Todos", 8, "Completa un recorrido corto usando interior, exterior y ambos pies."),
    Drill("Arranque desde parado", "Velocidad", "Todos", 6, "Realiza salidas cortas con técnica estable y recuperación suficiente."),
    Drill("Saltos laterales suaves", "Agilidad", "Intermedio", 5, "Salta lateralmente sobre una línea con aterrizajes suaves y controlados."),
    Drill("Elevación de talones", "Fuerza", "Todos", 6, "Eleva los talones lentamente, mantén el equilibrio y baja con control."),
    Drill("Giro y pase bajo presión", "Táctica", "Intermedio", 8, "Escanea antes de recibir, gira hacia el espacio libre y juega el pase seguro."),
    Drill("Temporización defensiva", "Defensa", "Intermedio", 8, "Acompaña al atacante, mantén distancia y espera el momento adecuado para intervenir."),
    Drill("Posición básica de portero", "Portero", "Todos", 5, "Practica postura equilibrada, manos preparadas y pequeños ajustes laterales.")
)

@Composable
fun FeaturesHub(prefs: SharedPreferences, initialSection: String = "Biblioteca", onSessionRegistered: () -> Unit = {}) {
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    val coroutineScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var profileSyncRevision by remember { mutableIntStateOf(0) }
    var nutritionDay by remember { mutableStateOf(java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())) }
    var waterGlasses by remember { mutableIntStateOf(if (prefs.getString("nutrition_water_day", "") == nutritionDay) prefs.getInt("nutrition_water_glasses", 0) else 0) }
    var mealBreakfast by remember { mutableStateOf(prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_breakfast", false)) }
    var mealLunch by remember { mutableStateOf(prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_lunch", false)) }
    var mealDinner by remember { mutableStateOf(prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_dinner", false)) }
    var mealSnack by remember { mutableStateOf(prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_snack", false)) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todos") }
    var favoritesRevision by remember { mutableIntStateOf(0) }
    var formation by remember { mutableStateOf("4-3-3") }
    var formationMenu by remember { mutableStateOf(false) }
    var opponent by remember { mutableStateOf("") }
    var matchGoals by remember { mutableStateOf("") }
    var matchAssists by remember { mutableStateOf("") }
    var matchMinutes by remember { mutableStateOf("") }
    var matchKeyPasses by remember { mutableStateOf("") }
    var matchTackles by remember { mutableStateOf("") }
    var matchInterceptions by remember { mutableStateOf("") }
    var matchRecoveries by remember { mutableStateOf("") }
    var matchShotsOnTarget by remember { mutableStateOf("") }
    var matchDuelsWon by remember { mutableStateOf("") }
    var matchTotalShots by remember { mutableStateOf("") }
    var matchFoulsSuffered by remember { mutableStateOf("") }
    var matchRating by remember { mutableFloatStateOf(7f) }
    var result by remember { mutableStateOf("Victoria") }
    var resultMenu by remember { mutableStateOf(false) }
    var savedMessage by remember { mutableStateOf("") }
    var goalWeekKey by remember { mutableStateOf(java.text.SimpleDateFormat("yyyy-'W'ww", java.util.Locale.US).format(java.util.Date())) }
    var weeklySessionGoal by remember { mutableIntStateOf(prefs.getInt("goal_weekly_sessions", 4).coerceIn(1, 7)) }
    var weeklySessionsDone by remember { mutableIntStateOf(prefs.getInt("goal_sessions_done_$goalWeekKey", 0)) }
    var sessionRegisteredToday by remember(nutritionDay) {
        mutableStateOf(prefs.getString("goal_session_day", "") == nutritionDay)
    }
    var weeklyMinutesGoal by remember { mutableIntStateOf(prefs.getInt("goal_weekly_minutes", 180).coerceIn(30, 1200)) }
    var weeklyMinutesDone by remember { mutableIntStateOf(prefs.getInt("goal_minutes_done_$goalWeekKey", 0)) }
    // Actualiza los periodos mientras la pantalla permanece abierta, incluso al cruzar medianoche o semana.
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            nutritionDay = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
            goalWeekKey = java.text.SimpleDateFormat("yyyy-'W'ww", java.util.Locale.US).format(java.util.Date())
        }
    }
    LaunchedEffect(nutritionDay) {
        waterGlasses = if (prefs.getString("nutrition_water_day", "") == nutritionDay) {
            prefs.getInt("nutrition_water_glasses", 0)
        } else 0
        mealBreakfast = prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_breakfast", false)
        mealLunch = prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_lunch", false)
        mealDinner = prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_dinner", false)
        mealSnack = prefs.getString("nutrition_meals_day", "") == nutritionDay && prefs.getBoolean("nutrition_snack", false)
        sessionRegisteredToday = prefs.getString("goal_session_day", "") == nutritionDay
    }
    LaunchedEffect(goalWeekKey) {
        weeklySessionsDone = prefs.getInt("goal_sessions_done_$goalWeekKey", 0)
        weeklyMinutesDone = prefs.getInt("goal_minutes_done_$goalWeekKey", 0)
    }
    var challengeDone by remember { mutableIntStateOf(prefs.getInt("challenge_done", 0)) }
    var matchCount by remember { mutableIntStateOf(prefs.getInt("match_count", 0)) }
    var goals by remember { mutableIntStateOf(prefs.getInt("match_goals", 0)) }
    var assists by remember { mutableIntStateOf(prefs.getInt("match_assists", 0)) }
    val matchHistory = remember {
        mutableStateListOf<org.json.JSONObject>().apply {
            runCatching {
                val saved = org.json.JSONArray(prefs.getString("match_history", "[]") ?: "[]")
                for (index in 0 until saved.length()) saved.optJSONObject(index)?.let { add(it) }
            }
        }
    }
    val performanceSkills = listOf("Técnica", "Velocidad", "Resistencia", "Control del balón", "Pase", "Disparo")
    val performanceScores = remember {
        mutableStateListOf<Float>().apply {
            performanceSkills.forEach { add(prefs.getFloat("performance_$it", 5f)) }
        }
    }
    val performanceAverage = performanceScores.average().toFloat()
    LaunchedEffect(
        waterGlasses, mealBreakfast, mealLunch, mealDinner, mealSnack,
        weeklySessionGoal, weeklySessionsDone, weeklyMinutesGoal, weeklyMinutesDone,
        challengeDone, matchCount, goals, assists, sessionRegisteredToday, profileSyncRevision
    ) {
        if (prefs.getString("sb_user_id", null) != null) {
            val syncResult = try {
                Result.success(SupabaseRest.savePlayerProfile(prefs))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            if (syncResult.isFailure) {
                android.widget.Toast.makeText(
                    context,
                    "Los cambios quedaron guardados en este teléfono, pero no se pudieron sincronizar. Revisa tu conexión.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    val categories = listOf("Todos", "Favoritos", "Control", "Pase", "Disparo", "Regate", "Velocidad", "Agilidad", "Fuerza", "Movilidad", "Táctica", "Defensa", "Portero")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(color = HubLime.copy(alpha = .13f), shape = RoundedCornerShape(30.dp)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, null, tint = HubLime, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("CENTRO DE DESARROLLO", color = HubLime, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text("Explora FOOTBALL PLAYER", color = HubWhite, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("Herramientas para entrenar, competir y progresar.", color = HubMuted, fontSize = 11.sp)
        val sectionArtwork = when (section) {
            "Biblioteca" -> R.drawable.art_training
            "Retos" -> R.drawable.art_challenges
            "Partidos" -> R.drawable.art_achievements
            "Rendimiento" -> R.drawable.art_stadium_profile
            "Nutrición" -> R.drawable.art_nutrition_energy
            else -> R.drawable.art_brand_stadium
        }
        Spacer(Modifier.height(11.dp))
        Image(
            painter = painterResource(id = sectionArtwork),
            contentDescription = "Imagen de la sección $section",
            modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(18.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            listOf("Biblioteca", "Retos", "Partidos", "Rendimiento", "Nutrición", "Metas").forEach { tab ->
                val selected = section == tab
                Surface(onClick = { section = tab }, color = if (selected) HubLime else HubCard,
                    shape = RoundedCornerShape(10.dp), modifier = Modifier.width(88.dp)) {
                    Text(tab, color = if (selected) Color(0xFF080B09) else HubMuted, fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 11.dp), textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        when (section) {
            "Biblioteca" -> {
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ENTRENAMIENTO DESTACADO", color = HubLime, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            Text("Empieza con técnica y control", color = HubWhite, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Una buena sesión empieza dominando el balón.", color = HubMuted, fontSize = 10.sp)
                        }
                        DrillVisual("Control")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    HubStat("EJERCICIOS", drills.size.toString(), Modifier.weight(1f))
                    HubStat("CATEGORÍAS", (categories.size - 2).toString(), Modifier.weight(1f))
                    HubStat("FAVORITOS", remember(favoritesRevision) { drills.count { prefs.getBoolean("favorite_${it.name}", false) } }.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Buscar ejercicio...", color = HubMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = HubMuted) }, colors = hubFieldColors())
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    categories.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, fontSize = 9.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HubLime, selectedLabelColor = Color(0xFF080B09)))
                    }
                }
                val filtered = remember(category, query, favoritesRevision) {
                    drills.filter {
                        (category == "Todos" || (category == "Favoritos" && prefs.getBoolean("favorite_${it.name}", false)) || it.category == category) &&
                        (query.isBlank() || it.name.contains(query, true) || it.detail.contains(query, true))
                    }
                }
                var drillsCompletedToday by remember(nutritionDay) {
                    mutableIntStateOf(drills.count { prefs.getBoolean("drill_done_${nutritionDay}_${it.name}", false) })
                }
                Text("${filtered.size} ejercicios encontrados · ${drillsCompletedToday} completados hoy", color = HubMuted, fontSize = 10.sp)
                filtered.forEach { drill ->
                    var drillCompleted by remember(drill.name, nutritionDay) {
                        mutableStateOf(prefs.getBoolean("drill_done_${nutritionDay}_${drill.name}", false))
                    }
                    HubPanel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DrillVisual(drill.category)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(drill.name, color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${drill.category} · ${drill.level} · ${drill.minutes} min", color = HubLime, fontSize = 9.sp)
                            }
                            var favorite by remember(drill.name) { mutableStateOf(prefs.getBoolean("favorite_${drill.name}", false)) }
                            IconButton(onClick = {
                                favorite = !favorite
                                prefs.edit().putBoolean("favorite_${drill.name}", favorite).apply()
                                profileSyncRevision++
                                favoritesRevision++
                            }) {
                                Icon(if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                    contentDescription = if (favorite) "Quitar de favoritos" else "Añadir a favoritos",
                                    tint = if (favorite) Color(0xFFFFC56B) else HubMuted)
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(drill.detail, color = HubMuted, fontSize = 11.sp, lineHeight = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(drillTips(drill.category),
                            color = HubWhite, fontSize = 10.sp, lineHeight = 15.sp)
                        Spacer(Modifier.height(7.dp))
                        ExerciseVideoButton(drill.name, drill.category)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (!drillCompleted) {
                                    drillCompleted = true
                                    drillsCompletedToday += 1
                                    prefs.edit()
                                        .putBoolean("drill_done_${nutritionDay}_${drill.name}", true)
                                        .putInt("goal_minutes_done_$goalWeekKey",
                                            (weeklyMinutesDone + drill.minutes).coerceAtMost(weeklyMinutesGoal * 2))
                                        .apply()
                                    weeklyMinutesDone = (weeklyMinutesDone + drill.minutes).coerceAtMost(weeklyMinutesGoal * 2)
                                    profileSyncRevision++
                                    if (!sessionRegisteredToday) {
                                        val progress = WeeklySessionProgressPolicy.recordSession(
                                            currentCount = weeklySessionsDone,
                                            weeklyGoal = weeklySessionGoal,
                                            previousRecordedDay = prefs.getString("goal_session_day", "").orEmpty(),
                                            currentDay = nutritionDay
                                        )
                                        weeklySessionsDone = progress.count
                                        sessionRegisteredToday = true
                                        prefs.edit()
                                            .putInt("goal_sessions_done_$goalWeekKey", progress.count)
                                            .putString("goal_session_day", progress.recordedDay)
                                            .apply()
                                    }
                                }
                            },
                            enabled = !drillCompleted,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (drillCompleted) HubCard else HubLime,
                                contentColor = if (drillCompleted) HubMuted else Color(0xFF080B09),
                                disabledContainerColor = HubCard,
                                disabledContentColor = HubLime
                            )
                        ) {
                            Icon(if (drillCompleted) Icons.Filled.CheckCircle else Icons.Filled.Check, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (drillCompleted) "Ejercicio completado" else "Completar · +${drill.minutes} min")
                        }
                    }
                }
                if (filtered.isEmpty()) Text("No hay ejercicios con esa búsqueda.", color = HubMuted, fontSize = 12.sp)
            }
            "Nutrición" -> {
                Text("ENERGÍA PARA TU FÚTBOL", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Ideas sencillas para comer variado, recuperarte y mantenerte hidratado.", color = HubMuted, fontSize = 11.sp, lineHeight = 16.sp)
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("RECARGA TU ENERGÍA", color = HubLime, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            Text("Come variado.\nJuega con energía.", color = HubWhite, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 23.sp)
                            Text("Una guía visual para acompañar tus entrenamientos.", color = HubMuted, fontSize = 10.sp, lineHeight = 14.sp)
                        }
                        NutritionPlateVisual()
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealHighlight("DESAYUNO", "Energía", Icons.Filled.WbSunny, Color(0xFFFFC56B), Modifier.weight(1f))
                    MealHighlight("COMIDA", "Recarga", Icons.Filled.Restaurant, Color(0xFF79D99D), Modifier.weight(1f))
                    MealHighlight("RECUPERAR", "Después", Icons.Filled.Favorite, Color(0xFF8BCBFF), Modifier.weight(1f))
                }
                HubPanel {
                    Text("GUÍA DE COMIDAS", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Desayuno", color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Avena o pan integral, yogur o leche y una fruta.", color = HubMuted, fontSize = 11.sp)
                    HorizontalDivider(color = HubCard)
                    Text("Comida principal", color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Arroz, pasta o patata; acompaña con pollo, pescado, huevo o legumbres y verduras.", color = HubMuted, fontSize = 11.sp)
                    HorizontalDivider(color = HubCard)
                    Text("Antes de entrenar", color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Si tienes hambre, una fruta, tostada o yogur puede ser una opción sencilla.", color = HubMuted, fontSize = 11.sp)
                    HorizontalDivider(color = HubCard)
                    Text("Después de entrenar", color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Haz una comida normal que combine alimentos con carbohidratos y proteína, además de agua.", color = HubMuted, fontSize = 11.sp)
                }
                HubPanel {
                    val completedMeals = listOf(mealBreakfast, mealLunch, mealDinner, mealSnack).count { it }
                    Text("REGISTRO DE COMIDAS", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("$completedMeals de 4 momentos registrados", color = HubWhite, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    LinearProgressIndicator(progress = { completedMeals / 4f }, modifier = Modifier.fillMaxWidth(),
                        color = HubLime, trackColor = Color(0xFF263128))
                    Text("Marca lo que ya comiste hoy. Es solo un recordatorio, no una obligación ni una meta de cantidad.",
                        color = HubMuted, fontSize = 10.sp, lineHeight = 15.sp)
                    listOf(
                        Triple("Desayuno", mealBreakfast, "nutrition_breakfast"),
                        Triple("Comida", mealLunch, "nutrition_lunch"),
                        Triple("Merienda", mealSnack, "nutrition_snack"),
                        Triple("Cena", mealDinner, "nutrition_dinner")
                    ).forEach { (label, checked, key) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = checked, onCheckedChange = { value ->
                                when (key) {
                                    "nutrition_breakfast" -> mealBreakfast = value
                                    "nutrition_lunch" -> mealLunch = value
                                    "nutrition_snack" -> mealSnack = value
                                    "nutrition_dinner" -> mealDinner = value
                                }
                                prefs.edit().putString("nutrition_meals_day", nutritionDay).putBoolean(key, value).apply()
                                profileSyncRevision++
                            }, colors = CheckboxDefaults.colors(checkedColor = HubLime, uncheckedColor = HubMuted))
                            Text(label, color = HubWhite, fontSize = 12.sp)
                        }
                    }
                }
                HubPanel {
                    Text("HIDRATACIÓN DE HOY", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("$waterGlasses vasos registrados", color = HubWhite, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Registra cada vaso que bebas. La cantidad que necesitas cambia según el calor, el esfuerzo y tus necesidades.", color = HubMuted, fontSize = 10.sp, lineHeight = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                waterGlasses = (waterGlasses - 1).coerceAtLeast(0)
                                prefs.edit().putString("nutrition_water_day", nutritionDay).putInt("nutrition_water_glasses", waterGlasses).apply()
                                profileSyncRevision++
                            },
                            modifier = Modifier.weight(1f),
                            enabled = waterGlasses > 0
                        ) { Text("− 1 vaso") }
                        Button(
                            onClick = {
                                waterGlasses += 1
                                prefs.edit().putString("nutrition_water_day", nutritionDay).putInt("nutrition_water_glasses", waterGlasses).apply()
                                profileSyncRevision++
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = HubLime, contentColor = Color(0xFF080B09))
                        ) { Text("+ 1 vaso") }
                    }
                    Text("El contador comienza de nuevo cada día. Se guarda en este teléfono y, con tu sesión iniciada y conexión a internet, también se respalda en tu cuenta.", color = HubMuted, fontSize = 9.sp, lineHeight = 14.sp)
                }
                HubPanel {
                    Text("RECUERDA", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("No necesitas suplementos para empezar ni saltarte comidas. Evita dietas restrictivas: esta es una guía general, no un plan médico o nutricional personalizado. Si necesitas cantidades concretas por edad, salud o entrenamiento, consulta a un profesional de nutrición.", color = HubMuted, fontSize = 10.sp, lineHeight = 15.sp)
                }
            }
            "Metas" -> {
                Text("TUS OBJETIVOS SEMANALES", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Elige metas realistas y registra tus avances. Con tu cuenta iniciada, también se respaldan en la nube.", color = HubMuted, fontSize = 11.sp, lineHeight = 16.sp)
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("SESIONES DE ENTRENAMIENTO", color = HubWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${weeklySessionsDone} de ${weeklySessionGoal} sesiones esta semana", color = HubMuted, fontSize = 10.sp)
                        }
                        Text("${(weeklySessionsDone * 100 / weeklySessionGoal).coerceAtMost(100)}%", color = HubLime, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    LinearProgressIndicator(progress = { (weeklySessionsDone.toFloat() / weeklySessionGoal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(), color = HubLime, trackColor = Color(0xFF263128))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Meta: ${weeklySessionGoal} sesiones", color = HubMuted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            weeklySessionGoal = (weeklySessionGoal - 1).coerceAtLeast(1)
                            prefs.edit().putInt("goal_weekly_sessions", weeklySessionGoal).apply()
                            profileSyncRevision++
                        }) { Text("−", color = HubLime, fontSize = 18.sp) }
                        TextButton(onClick = {
                            weeklySessionGoal = (weeklySessionGoal + 1).coerceAtMost(7)
                            prefs.edit().putInt("goal_weekly_sessions", weeklySessionGoal).apply()
                            profileSyncRevision++
                        }) { Text("+", color = HubLime, fontSize = 18.sp) }
                    }
                    Button(onClick = {
                        val alreadyRecordedToday = prefs.getString("goal_session_day", "") == nutritionDay
                        val progress = WeeklySessionProgressPolicy.recordSession(
                            currentCount = weeklySessionsDone,
                            weeklyGoal = weeklySessionGoal,
                            previousRecordedDay = prefs.getString("goal_session_day", "").orEmpty(),
                            currentDay = nutritionDay
                        )
                        weeklySessionsDone = progress.count
                        sessionRegisteredToday = progress.recordedDay == nutritionDay
                        prefs.edit()
                            .putInt("goal_sessions_done_$goalWeekKey", progress.count)
                            .putString("goal_session_day", progress.recordedDay)
                            .apply()
                        profileSyncRevision++
                        if (!alreadyRecordedToday) onSessionRegistered()
                        savedMessage = if (!alreadyRecordedToday) {
                            "Sesión registrada. ¡Buen trabajo!"
                        } else {
                            "Ya registraste una sesión hoy."
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = HubLime, contentColor = Color(0xFF080B09))) {
                        Icon(if (sessionRegisteredToday) Icons.Filled.Check else Icons.Filled.Add, null)
                        Spacer(Modifier.width(5.dp))
                        Text(if (sessionRegisteredToday) "Sesión registrada hoy" else "Registrar una sesión")
                    }
                }
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("MINUTOS DE ENTRENAMIENTO", color = HubWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${weeklyMinutesDone} de ${weeklyMinutesGoal} minutos esta semana", color = HubMuted, fontSize = 10.sp)
                        }
                        Text("${(weeklyMinutesDone * 100 / weeklyMinutesGoal).coerceAtMost(100)}%", color = HubLime, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    LinearProgressIndicator(progress = { (weeklyMinutesDone.toFloat() / weeklyMinutesGoal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(), color = HubLime, trackColor = Color(0xFF263128))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Meta: ${weeklyMinutesGoal} minutos", color = HubMuted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            weeklyMinutesGoal = (weeklyMinutesGoal - 15).coerceAtLeast(30)
                            prefs.edit().putInt("goal_weekly_minutes", weeklyMinutesGoal).apply()
                            profileSyncRevision++
                        }) { Text("−", color = HubLime, fontSize = 18.sp) }
                        TextButton(onClick = {
                            weeklyMinutesGoal = (weeklyMinutesGoal + 15).coerceAtMost(1200)
                            prefs.edit().putInt("goal_weekly_minutes", weeklyMinutesGoal).apply()
                            profileSyncRevision++
                        }) { Text("+", color = HubLime, fontSize = 18.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            weeklyMinutesDone = (weeklyMinutesDone - 15).coerceAtLeast(0)
                            prefs.edit().putInt("goal_minutes_done_$goalWeekKey", weeklyMinutesDone).apply()
                            profileSyncRevision++
                        }, modifier = Modifier.weight(1f)) { Text("− 15 min") }
                        Button(onClick = {
                            weeklyMinutesDone = (weeklyMinutesDone + 15).coerceAtMost(weeklyMinutesGoal * 2)
                            prefs.edit().putInt("goal_minutes_done_$goalWeekKey", weeklyMinutesDone).apply()
                            profileSyncRevision++
                            savedMessage = "15 minutos añadidos a tu progreso."
                        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = HubLime, contentColor = Color(0xFF080B09))) {
                            Text("+ 15 min")
                        }
                    }
                }
                HubPanel {
                    Text("CONSEJO DEL ENTRENADOR", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("La constancia importa más que entrenar de más. Aumenta tus metas poco a poco y deja tiempo para descansar.", color = HubMuted, fontSize = 11.sp, lineHeight = 16.sp)
                    OutlinedButton(onClick = {
                        weeklySessionsDone = 0
                        weeklyMinutesDone = 0
                        prefs.edit().putInt("goal_sessions_done_$goalWeekKey", 0).putInt("goal_minutes_done_$goalWeekKey", 0).apply()
                        savedMessage = "Progreso semanal reiniciado."
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(6.dp)); Text("Reiniciar progreso semanal")
                    }
                    if (savedMessage.isNotBlank()) Text(savedMessage, color = HubLime, fontSize = 10.sp)
                }
            }
            "Retos" -> {
                Text("RETOS Y CONSTANCIA", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Marca los desafíos que completes. Con tu cuenta iniciada, se respaldan y recuperan al volver a entrar.", color = HubMuted, fontSize = 11.sp)
                val challengeSessions = prefs.getInt("sessions", 0).coerceAtLeast(0)
                val challengeDrills = prefs.all.entries.count { it.key.startsWith("drill_done_") && it.value == true }
                val challengeMatches = matchCount.coerceAtLeast(0)
                val badges = listOf(
                    Triple("Primer entrenamiento", challengeSessions, 1),
                    Triple("Constancia de 5 sesiones", challengeSessions, 5),
                    Triple("Jugador disciplinado", challengeSessions, 20),
                    Triple("Técnica en progreso", challengeDrills, 10),
                    Triple("Primer partido registrado", challengeMatches, 1),
                    Triple("Experiencia competitiva", challengeMatches, 5),
                    Triple("Cinco retos completados", challengeDone, 5),
                    Triple("Maestro de los retos", challengeDone, 10)
                )
                HubPanel {
                    Text("INSIGNIAS DEL JUGADOR", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Se desbloquean automáticamente con tu actividad registrada.", color = HubMuted, fontSize = 10.sp)
                    badges.forEach { (title, current, target) ->
                        val unlocked = current >= target
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = if (unlocked) HubLime.copy(alpha = .16f) else HubCard,
                                shape = RoundedCornerShape(11.dp)) {
                                Icon(if (unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) HubLime else HubMuted,
                                    modifier = Modifier.padding(9.dp).size(20.dp))
                            }
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(title, color = if (unlocked) HubWhite else HubMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("$current / $target", color = HubMuted, fontSize = 9.sp)
                                LinearProgressIndicator(progress = { (current.toFloat() / target).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    color = if (unlocked) HubLime else HubMuted, trackColor = Color(0xFF263128))
                            }
                            if (unlocked) {
                                Spacer(Modifier.width(7.dp))
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Insignia desbloqueada", tint = HubLime, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
                val challenges = listOf("Completar una sesión técnica", "Practicar la pierna menos hábil", "Realizar movilidad y calentamiento", "Hacer 10 minutos de control", "Practicar pases con precisión", "Registrar un partido", "Hacer recuperación después de entrenar", "Revisar mis objetivos semanales", "Practicar escaneo antes de recibir", "Respetar un día de descanso")
                HubPanel {
                    Text("$challengeDone / ${challenges.size} retos completados", color = HubLime, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { challengeDone / challenges.size.toFloat() }, modifier = Modifier.fillMaxWidth(), color = HubLime, trackColor = Color(0xFF263128))
                }
                challenges.forEachIndexed { index, item ->
                    var checked by remember { mutableStateOf(prefs.getBoolean("challenge_$index", false)) }
                    HubPanel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { value ->
                                checked = value
                                prefs.edit().putBoolean("challenge_$index", value).apply()
                                profileSyncRevision++
                                challengeDone = challenges.indices.count { i -> prefs.getBoolean("challenge_$i", false) }
                                prefs.edit().putInt("challenge_done", challengeDone).apply()
                            }, colors = CheckboxDefaults.colors(checkedColor = HubLime, checkmarkColor = Color(0xFF080B09), uncheckedColor = HubMuted))
                            Text(item, color = HubWhite, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            "Partidos" -> {
                Text("MI REGISTRO DE PARTIDOS", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    HubStat("PARTIDOS", matchCount.toString(), Modifier.weight(1f))
                    HubStat("GOLES", goals.toString(), Modifier.weight(1f))
                    HubStat("ASIST.", assists.toString(), Modifier.weight(1f))
                }
                if (matchHistory.isNotEmpty()) {
                    val recentContributions = matchHistory.take(8).reversed().map {
                        (it.optInt("goals") + it.optInt("assists")).toFloat()
                    }
                    HubPanel {
                        Text("EVOLUCIÓN EN TUS ÚLTIMOS PARTIDOS", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Goles + asistencias por partido · del más antiguo al más reciente", color = HubMuted, fontSize = 9.sp)
                        PerformanceHistoryChart(recentContributions)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Últimos " + recentContributions.size + " partidos registrados", color = HubMuted, fontSize = 9.sp)
                            Spacer(Modifier.weight(1f))
                            Text("Total: " + recentContributions.sum().toInt(), color = HubLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (matchHistory.isNotEmpty()) {
                    val recordedMatches = matchHistory.toList()
                    val played = recordedMatches.size
                    val wins = recordedMatches.count { it.optString("result") == "Victoria" }
                    val draws = recordedMatches.count { it.optString("result") == "Empate" }
                    val losses = recordedMatches.count { it.optString("result") == "Derrota" }
                    val recordedGoals = recordedMatches.sumOf { it.optInt("goals").coerceAtLeast(0) }
                    val recordedAssists = recordedMatches.sumOf { it.optInt("assists").coerceAtLeast(0) }
                    val ratedMatches = recordedMatches.filter { it.has("rating") && it.optInt("rating") in 1..10 }
                    val averageRating = ratedMatches.map { it.optInt("rating").toFloat() }.average().toFloat()
                    val goalAverage = recordedGoals.toFloat() / played.coerceAtLeast(1)
                    val assistAverage = recordedAssists.toFloat() / played.coerceAtLeast(1)
                    val contributionAverage = (recordedGoals + recordedAssists).toFloat() / played.coerceAtLeast(1)
                    val winRate = wins * 100 / played.coerceAtLeast(1)
                    val recentThree = recordedMatches.take(3)
                    val recentContributions = recentThree.sumOf { it.optInt("goals") + it.optInt("assists") }
                    val recentAverage = recentContributions.toFloat() / recentThree.size.coerceAtLeast(1)
                    val previousThree = recordedMatches.drop(3).take(3)
                    val previousAverage = if (previousThree.isEmpty()) null else
                        previousThree.sumOf { it.optInt("goals") + it.optInt("assists") }.toFloat() / previousThree.size
                    val trendText = when {
                        previousAverage == null -> "Registra al menos 4 partidos para comparar tu evolución reciente."
                        recentAverage > previousAverage -> "En tus últimos 3 partidos generaste más goles y asistencias por encuentro que en los 3 anteriores."
                        recentAverage < previousAverage -> "En tus últimos 3 partidos bajaron tus participaciones de gol; revisa tus desmarques, decisiones y ocasiones."
                        else -> "Tus participaciones de gol se mantienen estables respecto a los 3 partidos anteriores."
                    }
                    val contributionText = when {
                        contributionAverage >= 1f -> "Buen aporte ofensivo: estás generando al menos una participación de gol por partido registrado."
                        recordedGoals + recordedAssists > 0 -> "Ya estás aportando en ataque. Busca mejorar la regularidad y crear ocasiones también para tus compañeros."
                        else -> "Todavía no aparecen goles ni asistencias. Registra tus acciones y céntrate también en pases clave, desmarques y trabajo defensivo."
                    }
                    HubPanel {
                        Text("ANÁLISIS DE TU RENDIMIENTO", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Resumen calculado con los últimos 30 registros conservados (o menos, si aún no has llegado a 30).", color = HubMuted, fontSize = 9.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            HubStat("GOLES/PARTIDO", String.format(java.util.Locale.US, "%.2f", goalAverage), Modifier.weight(1f))
                            HubStat("ASIST./PARTIDO", String.format(java.util.Locale.US, "%.2f", assistAverage), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            HubStat("VICTORIAS", wins.toString(), Modifier.weight(1f))
                            HubStat("EMPATES", draws.toString(), Modifier.weight(1f))
                            HubStat("DERROTAS", losses.toString(), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Victorias: $winRate% · Participaciones de gol por partido: " +
                            String.format(java.util.Locale.US, "%.2f", contributionAverage),
                            color = HubWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        if (ratedMatches.isNotEmpty()) {
                            Spacer(Modifier.height(7.dp))
                            HubStat("VALORACIÓN MEDIA", String.format(java.util.Locale.US, "%.1f / 10", averageRating), Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("TU PUNTO FUERTE", color = HubLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(contributionText, color = HubWhite, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("EVOLUCIÓN RECIENTE", color = HubLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(trendText, color = HubWhite, fontSize = 11.sp)
                        val matchesWithMinutes = recordedMatches.filter { it.has("minutes") && it.optInt("minutes") > 0 }
                        val matchesWithKeyPasses = recordedMatches.filter { it.has("keyPasses") }
                        val matchesWithTackles = recordedMatches.filter { it.has("tackles") }
                        val matchesWithInterceptions = recordedMatches.filter { it.has("interceptions") }
                        val matchesWithRecoveries = recordedMatches.filter { it.has("recoveries") }
                        val matchesWithShotsOnTarget = recordedMatches.filter { it.has("shotsOnTarget") }
                        val matchesWithDuelsWon = recordedMatches.filter { it.has("duelsWon") }
                        val matchesWithTotalShots = recordedMatches.filter { it.has("totalShots") }
                        val matchesWithFoulsSuffered = recordedMatches.filter { it.has("foulsSuffered") }
                        if (matchesWithMinutes.isNotEmpty() || matchesWithKeyPasses.isNotEmpty() || matchesWithTackles.isNotEmpty() || matchesWithInterceptions.isNotEmpty() || matchesWithRecoveries.isNotEmpty() || matchesWithShotsOnTarget.isNotEmpty() || matchesWithDuelsWon.isNotEmpty() || matchesWithTotalShots.isNotEmpty() || matchesWithFoulsSuffered.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("OTROS DATOS DE TU JUEGO", color = HubLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            if (matchesWithMinutes.isNotEmpty()) {
                                val averageMinutes = matchesWithMinutes.sumOf { it.optInt("minutes") }.toFloat() / matchesWithMinutes.size
                                Text("Minutos jugados por partido: " + String.format(java.util.Locale.US, "%.0f", averageMinutes),
                                    color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithKeyPasses.isNotEmpty()) {
                                val averageKeyPasses = matchesWithKeyPasses.sumOf { it.optInt("keyPasses") }.toFloat() / matchesWithKeyPasses.size
                                Text("Pases clave por partido: " + String.format(java.util.Locale.US, "%.2f", averageKeyPasses),
                                    color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithTackles.isNotEmpty()) {
                                val average = matchesWithTackles.sumOf { it.optInt("tackles") }.toFloat() / matchesWithTackles.size
                                Text("Entradas por partido: " + String.format(java.util.Locale.US, "%.2f", average), color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithInterceptions.isNotEmpty()) {
                                val average = matchesWithInterceptions.sumOf { it.optInt("interceptions") }.toFloat() / matchesWithInterceptions.size
                                Text("Intercepciones por partido: " + String.format(java.util.Locale.US, "%.2f", average), color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithRecoveries.isNotEmpty()) {
                                val average = matchesWithRecoveries.sumOf { it.optInt("recoveries") }.toFloat() / matchesWithRecoveries.size
                                Text("Recuperaciones por partido: " + String.format(java.util.Locale.US, "%.2f", average), color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithShotsOnTarget.isNotEmpty()) {
                                val average = matchesWithShotsOnTarget.sumOf { it.optInt("shotsOnTarget") }.toFloat() / matchesWithShotsOnTarget.size
                                Text("Tiros a puerta por partido: " + String.format(java.util.Locale.US, "%.2f", average), color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithDuelsWon.isNotEmpty()) {
                                val average = matchesWithDuelsWon.sumOf { it.optInt("duelsWon") }.toFloat() / matchesWithDuelsWon.size
                                Text("Duelos ganados por partido: " + String.format(java.util.Locale.US, "%.2f", average), color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithTotalShots.isNotEmpty()) {
                                val average = matchesWithTotalShots.sumOf { it.optInt("totalShots") }.toFloat() / matchesWithTotalShots.size
                                Text("Tiros totales por partido: " + String.format(java.util.Locale.US, "%.2f", average), color = HubWhite, fontSize = 11.sp)
                            }
                            val matchesWithBothShotStats = recordedMatches.filter {
                                it.has("totalShots") && it.has("shotsOnTarget") && it.optInt("totalShots") > 0
                            }
                            val totalShotsRecorded = matchesWithBothShotStats.sumOf { it.optInt("totalShots") }
                            val shotsOnTargetRecorded = matchesWithBothShotStats.sumOf { it.optInt("shotsOnTarget") }
                            if (totalShotsRecorded > 0) {
                                val shotAccuracy = (shotsOnTargetRecorded.toFloat() / totalShotsRecorded * 100f).coerceIn(0f, 100f)
                                Text("Precisión de tiro: " + String.format(java.util.Locale.US, "%.1f%%", shotAccuracy),
                                    color = HubWhite, fontSize = 11.sp)
                            }
                            if (matchesWithFoulsSuffered.isNotEmpty()) {
                                val average = matchesWithFoulsSuffered.sumOf { it.optInt("foulsSuffered") }.toFloat() / matchesWithFoulsSuffered.size
                                Text("Faltas recibidas por partido: " + String.format(java.util.Locale.US, "%.2f", average), color = HubWhite, fontSize = 11.sp)
                            }
                        }
                    }
                }
                HubPanel {
                    Text("REGISTRAR PARTIDO", color = HubWhite, fontWeight = FontWeight.Bold)
                    OutlinedTextField(opponent, { opponent = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Rival (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchGoals, { matchGoals = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Goles") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchAssists, { matchAssists = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Asistencias") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchMinutes, { matchMinutes = it.filter(Char::isDigit).take(3) }, modifier = Modifier.fillMaxWidth(), label = { Text("Minutos jugados (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchKeyPasses, { matchKeyPasses = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Pases clave (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchTackles, { matchTackles = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Entradas defensivas (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchInterceptions, { matchInterceptions = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Intercepciones (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchRecoveries, { matchRecoveries = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Balones recuperados (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchShotsOnTarget, { matchShotsOnTarget = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Tiros a puerta (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchDuelsWon, { matchDuelsWon = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Duelos ganados (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchTotalShots, { matchTotalShots = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Tiros totales (opcional)") }, singleLine = true, colors = hubFieldColors())
                    OutlinedTextField(matchFoulsSuffered, { matchFoulsSuffered = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Faltas recibidas (opcional)") }, singleLine = true, colors = hubFieldColors())
                    Spacer(Modifier.height(6.dp))
                    Text("¿CÓMO VALORAS TU PARTIDO?", color = HubMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("1", color = HubMuted, fontSize = 10.sp)
                        Slider(value = matchRating, onValueChange = { matchRating = it }, valueRange = 1f..10f, steps = 8, modifier = Modifier.weight(1f))
                        Text("10", color = HubMuted, fontSize = 10.sp)
                        Text(String.format(java.util.Locale.US, "%.0f", matchRating), color = HubLime, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 8.dp))
                    }
                    Box {
                        OutlinedButton(onClick = { resultMenu = true }) { Text(result, color = HubWhite); Icon(Icons.Filled.ExpandMore, null, tint = HubLime) }
                        DropdownMenu(resultMenu, { resultMenu = false }) {
                            listOf("Victoria", "Empate", "Derrota").forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { result = option; resultMenu = false }) }
                        }
                    }
                    val shotStatsConflict = matchShotsOnTarget.toIntOrNull()?.let { onTarget ->
                        matchTotalShots.toIntOrNull()?.let { total -> onTarget > total }
                    } == true
                    if (shotStatsConflict) {
                        Text("Los tiros a puerta no pueden superar los tiros totales.", color = Color(0xFFFFA5A5), fontSize = 10.sp)
                    }
                    Button(onClick = {
                        matchCount += 1
                        val newGoals = matchGoals.toIntOrNull() ?: 0
                        val newAssists = matchAssists.toIntOrNull() ?: 0
                        goals += newGoals
                        assists += newAssists
                        val matchDate = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                        val match = org.json.JSONObject()
                            .put("date", matchDate)
                            .put("opponent", opponent.trim().ifBlank { "Rival no indicado" })
                            .put("goals", newGoals)
                            .put("assists", newAssists)
                            .put("rating", matchRating.toInt().coerceIn(1, 10))
                            .put("result", result)
                        listOf(
                            "minutes" to matchMinutes,
                            "keyPasses" to matchKeyPasses,
                            "tackles" to matchTackles,
                            "interceptions" to matchInterceptions,
                            "recoveries" to matchRecoveries,
                            "shotsOnTarget" to matchShotsOnTarget,
                            "duelsWon" to matchDuelsWon,
                            "totalShots" to matchTotalShots,
                            "foulsSuffered" to matchFoulsSuffered
                        ).forEach { (key, value) ->
                            value.toIntOrNull()?.let { match.put(key, it) }
                        }
                        matchHistory.add(0, match)
                        while (matchHistory.size > 30) matchHistory.removeAt(matchHistory.lastIndex)
                        val historyJson = org.json.JSONArray()
                        matchHistory.forEach { historyJson.put(it) }
                        prefs.edit().putInt("match_count", matchCount).putInt("match_goals", goals).putInt("match_assists", assists)
                            .putString("match_history", historyJson.toString())
                            .putString("last_match", "$result · ${opponent.ifBlank { "Rival no indicado" }} · $matchGoals goles · $matchAssists asistencias").apply()
                        profileSyncRevision++
                        savedMessage = "Partido guardado correctamente."
                        opponent = ""; matchGoals = ""; matchAssists = ""; matchMinutes = ""; matchKeyPasses = ""
                        matchTackles = ""; matchInterceptions = ""; matchRecoveries = ""; matchShotsOnTarget = ""; matchDuelsWon = ""; matchTotalShots = ""; matchFoulsSuffered = ""; matchRating = 7f
                    }, enabled = !shotStatsConflict, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = HubLime, contentColor = Color(0xFF080B09))) {
                        Icon(Icons.Filled.Save, null); Spacer(Modifier.width(5.dp)); Text("Guardar partido", fontWeight = FontWeight.Bold)
                    }
                    if (savedMessage.isNotBlank()) Text(savedMessage, color = HubLime, fontSize = 10.sp)
                }
                prefs.getString("last_match", null)?.let { last ->
                    HubPanel { Text("ÚLTIMO REGISTRO", color = HubLime, fontSize = 9.sp, fontWeight = FontWeight.Bold); Text(last, color = HubWhite, fontSize = 12.sp) }
                }
                if (matchHistory.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("HISTORIAL DE PARTIDOS", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    matchHistory.take(10).forEach { item ->
                        HubPanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.optString("opponent", "Rival no indicado"), color = HubWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(item.optString("date"), color = HubMuted, fontSize = 9.sp)
                                }
                                Text(item.optString("result"), color = when (item.optString("result")) {
                                    "Victoria" -> HubLime
                                    "Derrota" -> Color(0xFFFF7777)
                                    else -> HubMuted
                                }, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("${item.optInt("goals")} goles · ${item.optInt("assists")} asistencias", color = HubMuted, fontSize = 10.sp)
                            if (item.has("minutes") || item.has("keyPasses")) {
                                Text("${item.optInt("minutes")} min · ${item.optInt("keyPasses")} pases clave", color = HubMuted, fontSize = 9.sp)
                            }
                            if (item.has("tackles") || item.has("interceptions") || item.has("recoveries")) {
                                Text("${item.optInt("tackles")} entradas · ${item.optInt("interceptions")} intercepciones · ${item.optInt("recoveries")} recuperaciones", color = HubMuted, fontSize = 9.sp)
                            }
                            if (item.has("shotsOnTarget") || item.has("duelsWon")) {
                                Text("${item.optInt("shotsOnTarget")} tiros a puerta · ${item.optInt("duelsWon")} duelos ganados", color = HubMuted, fontSize = 9.sp)
                            }
                            if (item.has("totalShots") || item.has("foulsSuffered")) {
                                Text("${if (item.has("totalShots")) item.optInt("totalShots").toString() else "—"} tiros totales · ${if (item.has("foulsSuffered")) item.optInt("foulsSuffered").toString() else "—"} faltas recibidas", color = HubMuted, fontSize = 9.sp)
                            }
                            if (item.has("rating")) {
                                Text("Tu valoración: ${item.optInt("rating")}/10", color = HubLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Text("Registro manual: las estadísticas no se verifican automáticamente.", color = HubMuted, fontSize = 10.sp)
            }
            "Rendimiento" -> {
                var completedVideos by remember { mutableIntStateOf(prefs.getInt("completed_video_analyses",0)) }
                LaunchedEffect(Unit) {
                    try {
                        val records = SupabaseRest.getVideoAnalyses(prefs)
                        completedVideos = records.count { it.status.equals("completed",true) }
                        prefs.edit().putInt("completed_video_analyses",completedVideos).apply()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // La biblioteca sigue mostrando el último dato guardado si falla la red.
                    }
                }
                val totalSessions = prefs.getInt("sessions",0).coerceAtLeast(0)
                val drillCompletions = prefs.all.entries.count { it.key.startsWith("drill_done_") && it.value == true }
                val recordedMatches = prefs.getInt("match_count",0).coerceAtLeast(0)
                val recordedGoals = prefs.getInt("match_goals",0).coerceAtLeast(0)
                val recordedAssists = prefs.getInt("match_assists",0).coerceAtLeast(0)
                val matchHistoryCount = runCatching {
                    org.json.JSONArray(prefs.getString("match_history","[]") ?: "[]").length()
                }.getOrDefault(0)
                Text("TU ACTIVIDAD REGISTRADA", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Aquí ves datos guardados en la aplicación. No son una medición automática de tu nivel técnico o físico.", color = HubMuted, fontSize = 11.sp, lineHeight = 16.sp)
                HubPanel {
                    Text("ENTRENAMIENTOS", color = HubMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("$totalSessions", color = HubWhite, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Sesiones registradas en este dispositivo.", color = HubMuted, fontSize = 10.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                    HubPanel {
                        Text("EJERCICIOS", color = HubMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("$drillCompletions", color = HubWhite, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Completados", color = HubMuted, fontSize = 10.sp)
                    }
                    }
                    Column(Modifier.weight(1f)) {
                    HubPanel {
                        Text("ANÁLISIS", color = HubMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("$completedVideos", color = HubWhite, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Vídeos con análisis completado", color = HubMuted, fontSize = 10.sp)
                    }
                    }
                }
                HubPanel {
                    Text("ESTADÍSTICAS DE PARTIDOS", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("$recordedMatches partidos · $recordedGoals goles · $recordedAssists asistencias", color = HubWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("$matchHistoryCount registros conservados en el historial reciente. Los datos se introducen manualmente y no se verifican automáticamente.", color = HubMuted, fontSize = 10.sp, lineHeight = 15.sp)
                }
                Text("Las puntuaciones por habilidad se mostrarán cuando existan mediciones específicas y fiables para cada una. No calculamos notas técnicas a partir de la cantidad de entrenamientos.", color = HubMuted, fontSize = 10.sp, lineHeight = 15.sp)
            }
            else -> {
                Text("PIZARRA TÁCTICA", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Elige una formación y consulta una distribución orientativa.", color = HubMuted, fontSize = 11.sp)
                Box {
                    OutlinedButton(onClick = { formationMenu = true }) { Text("Formación: $formation", color = HubWhite); Icon(Icons.Filled.ExpandMore, null, tint = HubLime) }
                    DropdownMenu(formationMenu, { formationMenu = false }) {
                        listOf("4-3-3", "4-4-2", "4-2-3-1", "3-5-2", "3-4-3", "5-3-2", "4-1-4-1", "4-3-1-2", "4-2-2-2").forEach { f ->
                            DropdownMenuItem(text = { Text(f) }, onClick = { formation = f; formationMenu = false })
                        }
                    }
                }
                HubPanel {
                    Text("CAMPO TÁCTICO · $formation", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Vista desde arriba · once posiciones", color = HubMuted, fontSize = 9.sp)
                    Spacer(Modifier.height(8.dp))
                    TacticalPitch(formation)
                    Spacer(Modifier.height(8.dp))
                    Text("PORTERO · DEFENSA · MEDIOCAMPO · ATAQUE", color = HubMuted,
                        fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth())
                }
                var opponentStyle by remember { mutableStateOf(prefs.getString("opponent_style", "Presión alta") ?: "Presión alta") }
                var priority by remember { mutableStateOf(prefs.getString("match_priority", "Mantener la posesión") ?: "Mantener la posesión") }
                var styleMenu by remember { mutableStateOf(false) }
                var priorityMenu by remember { mutableStateOf(false) }
                HubPanel {
                    Text("PREPARA EL PARTIDO", color = HubLime, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    Text("Elige cómo juega el rival y qué quieres priorizar. FUTBOL PRO te mostrará una guía táctica local, sin usar créditos.", color = HubMuted, fontSize = 10.sp, lineHeight = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("¿CÓMO JUEGA EL RIVAL?", color = HubMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { styleMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(opponentStyle, color = HubWhite, modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ExpandMore, null, tint = HubLime)
                        }
                        DropdownMenu(styleMenu, { styleMenu = false }) {
                            listOf("Presión alta", "Defensa cerrada", "Contraataque", "Posesión larga", "Juego directo").forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    opponentStyle = option
                                    prefs.edit().putString("opponent_style", option).apply()
                                    profileSyncRevision++
                                    styleMenu = false
                                })
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("TU OBJETIVO PRINCIPAL", color = HubMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { priorityMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(priority, color = HubWhite, modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ExpandMore, null, tint = HubLime)
                        }
                        DropdownMenu(priorityMenu, { priorityMenu = false }) {
                            listOf("Mantener la posesión", "Crear ocasiones", "Defender mejor", "Salir rápido al ataque", "Presionar arriba").forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    priority = option
                                    prefs.edit().putString("match_priority", option).apply()
                                    profileSyncRevision++
                                    priorityMenu = false
                                })
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("TU PLAN DE PARTIDO", color = HubLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(matchPlan(opponentStyle, priority, formation), color = HubWhite, fontSize = 11.sp, lineHeight = 17.sp)
                }
                Text("Guía educativa: adapta estas ideas a tus compañeros, rival y entrenador.", color = HubMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun PerformanceHistoryChart(values: List<Float>) {
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val left = 12.dp.toPx()
        val right = size.width - 12.dp.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - 12.dp.toPx()
        val plotHeight = bottom - top
        val plotWidth = right - left
        for (step in 0..4) {
            val y = top + plotHeight * step / 4f
            drawLine(Color.White.copy(alpha = .16f),
                androidx.compose.ui.geometry.Offset(left, y),
                androidx.compose.ui.geometry.Offset(right, y), 1.dp.toPx())
        }
        if (values.isNotEmpty()) {
            val points = values.mapIndexed { index, value ->
                val x = if (values.size == 1) left + plotWidth / 2f
                    else left + plotWidth * index / (values.size - 1).toFloat()
                val y = bottom - ((value.coerceIn(1f, 10f) - 1f) / 9f) * plotHeight
                androidx.compose.ui.geometry.Offset(x, y)
            }
            if (points.size > 1) {
                for (index in 0 until points.lastIndex) {
                    drawLine(HubLime, points[index], points[index + 1], 3.dp.toPx())
                }
            }
            points.forEach { point ->
                drawCircle(Color(0xFF071A13), 6.dp.toPx(), point)
                drawCircle(Color(0xFFB8FF70), 4.dp.toPx(), point)
            }
        }
    }
}

@Composable
private fun TacticalPitch(formation: String) {
    val players = when (formation) {
        "4-4-2" -> listOf(.50f to .91f, .28f to .73f, .43f to .73f, .57f to .73f, .72f to .73f, .25f to .51f, .42f to .51f, .58f to .51f, .75f to .51f, .39f to .25f, .61f to .25f)
        "3-5-2" -> listOf(.50f to .91f, .35f to .73f, .50f to .73f, .65f to .73f, .15f to .51f, .33f to .51f, .50f to .51f, .67f to .51f, .85f to .51f, .39f to .25f, .61f to .25f)
        "5-3-2" -> listOf(.50f to .91f, .15f to .73f, .33f to .73f, .50f to .73f, .67f to .73f, .85f to .73f, .35f to .51f, .50f to .51f, .65f to .51f, .40f to .25f, .60f to .25f)
        "4-2-3-1" -> listOf(.50f to .91f, .20f to .73f, .40f to .73f, .60f to .73f, .80f to .73f, .40f to .57f, .60f to .57f, .22f to .37f, .50f to .37f, .78f to .37f, .50f to .18f)
        "3-4-3" -> listOf(.50f to .91f, .33f to .73f, .50f to .73f, .67f to .73f, .20f to .51f, .40f to .51f, .60f to .51f, .80f to .51f, .22f to .25f, .50f to .25f, .78f to .25f)
        else -> listOf(.50f to .91f, .20f to .73f, .40f to .73f, .60f to .73f, .80f to .73f, .32f to .51f, .50f to .51f, .68f to .51f, .22f to .25f, .50f to .25f, .78f to .25f)
    }
    Canvas(Modifier.fillMaxWidth().height(250.dp)) {
        val w = size.width
        val h = size.height
        val white = Color.White.copy(alpha = .72f)
        drawRoundRect(Color(0xFF145B3B), cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()))
        drawRoundRect(white, topLeft = androidx.compose.ui.geometry.Offset(7.dp.toPx(), 7.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(w - 14.dp.toPx(), h - 14.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(9.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx()))
        drawLine(white, androidx.compose.ui.geometry.Offset(7.dp.toPx(), h / 2),
            androidx.compose.ui.geometry.Offset(w - 7.dp.toPx(), h / 2), 1.2.dp.toPx())
        drawCircle(white, h * .105f, androidx.compose.ui.geometry.Offset(w / 2, h / 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
        drawRect(white, topLeft = androidx.compose.ui.geometry.Offset(w * .27f, 7.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(w * .46f, h * .14f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        drawRect(white, topLeft = androidx.compose.ui.geometry.Offset(w * .27f, h * .79f),
            size = androidx.compose.ui.geometry.Size(w * .46f, h * .14f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        players.forEachIndexed { index, point ->
            val center = androidx.compose.ui.geometry.Offset(w * point.first, h * point.second)
            drawCircle(Color(0xFF071A13), 11.dp.toPx(), center)
            drawCircle(if (index == 0) Color(0xFFFFC56B) else Color(0xFFB8FF70), 8.dp.toPx(), center)
        }
    }
}

@Composable
private fun drillTips(category: String): String = when (category) {
    "Control" -> "CLAVES: rodillas flexionadas · balón cerca del pie · levanta la mirada con frecuencia."
    "Pase" -> "CLAVES: pie de apoyo junto al balón · tobillo firme · mira el objetivo antes de pasar."
    "Disparo" -> "CLAVES: cuerpo equilibrado · golpeo limpio · prioriza precisión antes que potencia."
    "Regate" -> "CLAVES: engaña con el cuerpo · cambia de ritmo · acelera al superar la marca."
    "Velocidad" -> "CLAVES: tronco ligeramente inclinado · brazos activos · descansa entre repeticiones."
    "Agilidad" -> "CLAVES: pasos cortos · centro de gravedad estable · aterriza suavemente."
    "Fuerza" -> "CLAVES: movimiento controlado · espalda estable · detente si aparece dolor."
    "Movilidad" -> "CLAVES: amplitud cómoda · respiración tranquila · nunca fuerces una articulación."
    "Táctica" -> "CLAVES: escanea antes de recibir · ofrece línea de pase · decide con anticipación."
    "Defensa" -> "CLAVES: postura lateral · distancia segura · acompaña antes de intentar robar."
    else -> "CLAVES: posición preparada · movimientos equilibrados · prioriza técnica y seguridad."
}

@Composable
private fun HubPanel(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = HubCard),
        shape = RoundedCornerShape(20.dp)) {
        Column(
            Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(HubCard, Color(0xFF182B2B), HubCard)))
                .padding(15.dp),
            content = content
        )
    }
}

@Composable
private fun HubStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(HubCard, RoundedCornerShape(13.dp)).padding(10.dp)) {
        Text(label, color = HubMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(value, color = HubWhite, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun DrillVisual(category: String) {
    val icon = when (category) {
        "Control", "Regate" -> Icons.Filled.SportsSoccer
        "Pase" -> Icons.Filled.SwapHoriz
        "Disparo" -> Icons.Filled.Sports
        "Velocidad", "Agilidad" -> Icons.Filled.Bolt
        "Fuerza" -> Icons.Filled.FitnessCenter
        "Movilidad" -> Icons.Filled.AccessibilityNew
        "Táctica", "Defensa" -> Icons.Filled.SportsScore
        else -> Icons.Filled.Sports
    }
    val accent = when (category) {
        "Disparo" -> Color(0xFFFFC56B)
        "Velocidad", "Agilidad" -> Color(0xFF8BE6FF)
        "Fuerza", "Movilidad" -> Color(0xFFD1B4FF)
        "Defensa", "Portero" -> Color(0xFFFFA5A5)
        else -> Color(0xFF9FFFD1)
    }
    Box(
        Modifier.size(104.dp, 78.dp).background(
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(Color(0xFF101C24), Color(0xFF164A38), Color(0xFF142832))
            ), RoundedCornerShape(15.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val line = Color.White.copy(alpha = .25f)
            drawRoundRect(line, androidx.compose.ui.geometry.Offset(w * .08f, h * .08f),
                androidx.compose.ui.geometry.Size(w * .84f, h * .84f),
                androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
            drawLine(line, androidx.compose.ui.geometry.Offset(w * .5f, h * .08f),
                androidx.compose.ui.geometry.Offset(w * .5f, h * .92f), 1.dp.toPx())
            drawCircle(line, h * .14f, androidx.compose.ui.geometry.Offset(w * .5f, h * .5f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
            // Silueta sencilla de un futbolista en movimiento.
            drawCircle(accent, h * .065f, androidx.compose.ui.geometry.Offset(w * .40f, h * .29f))
            drawLine(accent, androidx.compose.ui.geometry.Offset(w * .40f, h * .37f),
                androidx.compose.ui.geometry.Offset(w * .47f, h * .59f), 3.dp.toPx())
            drawLine(accent, androidx.compose.ui.geometry.Offset(w * .43f, h * .43f),
                androidx.compose.ui.geometry.Offset(w * .30f, h * .54f), 2.5.dp.toPx())
            drawLine(accent, androidx.compose.ui.geometry.Offset(w * .44f, h * .43f),
                androidx.compose.ui.geometry.Offset(w * .56f, h * .48f), 2.5.dp.toPx())
            drawLine(accent, androidx.compose.ui.geometry.Offset(w * .47f, h * .59f),
                androidx.compose.ui.geometry.Offset(w * .34f, h * .76f), 2.5.dp.toPx())
            drawLine(accent, androidx.compose.ui.geometry.Offset(w * .47f, h * .59f),
                androidx.compose.ui.geometry.Offset(w * .62f, h * .73f), 2.5.dp.toPx())
            drawCircle(Color.White, h * .045f, androidx.compose.ui.geometry.Offset(w * .73f, h * .72f))
            drawCircle(accent, h * .018f, androidx.compose.ui.geometry.Offset(w * .73f, h * .72f))
            drawCircle(accent.copy(alpha = .8f), 2.dp.toPx(), androidx.compose.ui.geometry.Offset(w * .82f, h * .22f))
        }
        Icon(icon, contentDescription = category, tint = Color.White,
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(17.dp))
        Text(category.uppercase(), color = Color.White, fontSize = 7.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
            fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp)
    }
}

@Composable
private fun NutritionPlateVisual() {
    Box(
        Modifier.size(112.dp).background(Color(0xFF102B25), RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(7.dp)) {
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color(0xFFDAE8D9), size.minDimension * .39f, center)
            drawCircle(Color(0xFF78998A), size.minDimension * .33f, center)
            drawCircle(Color(0xFFF1E9D6), size.minDimension * .29f, center)
            drawCircle(Color(0xFF5DBB72), size.minDimension * .105f,
                androidx.compose.ui.geometry.Offset(size.width * .36f, size.height * .40f))
            drawCircle(Color(0xFFFFC45C), size.minDimension * .09f,
                androidx.compose.ui.geometry.Offset(size.width * .61f, size.height * .37f))
            drawCircle(Color(0xFFE87555), size.minDimension * .085f,
                androidx.compose.ui.geometry.Offset(size.width * .61f, size.height * .61f))
            drawCircle(Color(0xFF9BCB65), size.minDimension * .075f,
                androidx.compose.ui.geometry.Offset(size.width * .38f, size.height * .64f))
            drawCircle(Color(0xFFB98255), size.minDimension * .055f,
                androidx.compose.ui.geometry.Offset(size.width * .49f, size.height * .49f))
        }
    }
}

@Composable
private fun MealHighlight(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.background(
            androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF142B27), Color(0xFF203B35))),
            RoundedCornerShape(15.dp)
        ).padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            Modifier.size(42.dp).background(accent.copy(alpha = .16f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
        }
        Text(title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(subtitle, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun hubFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = HubWhite, unfocusedTextColor = HubWhite,
    focusedBorderColor = HubLime, unfocusedBorderColor = Color(0xFF3B493F),
    focusedLabelColor = HubLime, unfocusedLabelColor = HubMuted, cursorColor = HubLime
)

private fun matchPlan(style: String, priority: String, formation: String): String {
    val response = when (style) {
        "Presión alta" -> "• Supera la primera presión con apoyos cercanos y pases rápidos.\\n• Evita pases horizontales arriesgados cerca de tu área.\\n• Cuando recuperes, busca el espacio a la espalda de sus jugadores."
        "Defensa cerrada" -> "• Mueve el balón de un lado a otro con paciencia.\\n• Busca desmarques entre lateral y central.\\n• Prueba cambios de orientación para abrir espacios."
        "Contraataque" -> "• Mantén equilibrio: no suban todos al mismo tiempo.\\n• Al perder el balón, protege primero el centro.\\n• Tras recuperar, mira si hay espacio para salir rápido."
        "Posesión larga" -> "• Mantén líneas de pase y cambia el ritmo cuando aparezca espacio.\\n• Presiona coordinadamente cuando pierdas el balón.\\n• No fuerces pases interiores si no hay ventaja."
        else -> "• Gana los segundos balones y mantén compactas las líneas.\\n• Vigila los espacios detrás de la defensa.\\n• Evita despejes al centro cuando tengas tiempo para jugar."
    }
    val goal = when (priority) {
        "Mantener la posesión" -> "Prioridad: ofrecer siempre dos apoyos al jugador con balón."
        "Crear ocasiones" -> "Prioridad: atacar espacios libres y acompañar las jugadas sin perder el equilibrio."
        "Defender mejor" -> "Prioridad: cerrar el centro, comunicar marcas y defender juntos."
        "Salir rápido al ataque" -> "Prioridad: primer pase seguro hacia delante y desmarques rápidos."
        else -> "Prioridad: presionar en equipo con una señal clara y cubrir al compañero que salta."
    }
    return "Formación: $formation\\n\\n$goal\\n\\n$response"
}

private fun forwards(f: String) = when (f) {
    "4-4-2", "3-5-2", "5-3-2", "4-3-1-2", "4-2-2-2" -> "DC          DC"
    "4-2-3-1", "4-1-4-1" -> "             DC"
    else -> "EI          DC          ED"
}
private fun midfield(f: String) = when (f) {
    "4-4-2" -> "MI       MC       MC       MD"
    "3-5-2" -> "CAI    MC    MCD    MC    CAD"
    "3-4-3" -> "MI       MC       MC       MD"
    "5-3-2" -> "       MC    MCD    MC"
    "4-2-3-1" -> "EI        MCO        ED\n         MCD    MCD"
    "4-1-4-1" -> "MI    MC    MC    MD\n          MCD"
    "4-3-1-2" -> "           MCO\n      MC    MCD    MC"
    "4-2-2-2" -> "      MCO        MCO\n        MCD    MCD"
    else -> "       MC    MCD    MC"
}
private fun defence(f: String) = if (f == "3-5-2" || f == "3-4-3") "       DFC    DFC    DFC"
    else if (f == "5-3-2") "LI    DFC    DFC    DFC    LD" else "LI     DFC     DFC     LD"
