package com.futbolpro.app

import android.os.Bundle
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private suspend fun <T> runSuspendCatching(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}

private data class FutbolPalette(
    val bg: Color, val card: Color, val cardAlt: Color, val lime: Color,
    val muted: Color, val ink: Color, val blue: Color, val orange: Color, val dark: Boolean
)
private val lightPalette = FutbolPalette(Color(0xFFF3F7FB), Color(0xFFFFFFFF), Color(0xFFE6F0F4),
    Color(0xFF13A879), Color(0xFF60758A), Color(0xFF172B3A), Color(0xFF2878C7), Color(0xFFE28A34), false)
private val darkPalette = FutbolPalette(Color(0xFF050B12), Color(0xFF101820), Color(0xFF1B2933),
    Color(0xFF28E840), Color(0xFFB2C0CA), Color(0xFFF5F8FA), Color(0xFF35C6F4), Color(0xFFFFC247), true)
private val activePalette = mutableStateOf(lightPalette)
private val Bg get() = activePalette.value.bg
private val CardBg get() = activePalette.value.card
private val CardAlt get() = activePalette.value.cardAlt
private val Lime get() = activePalette.value.lime
private val Muted get() = activePalette.value.muted
private val White get() = activePalette.value.ink
private val Blue get() = activePalette.value.blue
private val Orange get() = activePalette.value.orange
internal val FutbolThemeBg get() = activePalette.value.bg
internal val FutbolThemeCard get() = activePalette.value.card
internal val FutbolThemeInk get() = activePalette.value.ink
internal val FutbolThemeMuted get() = activePalette.value.muted
internal fun setFutbolTheme(prefs: android.content.SharedPreferences, dark: Boolean) {
    prefs.edit().putBoolean("dark_mode", dark).apply()
    activePalette.value = if (dark) darkPalette else lightPalette
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("futbol_pro", MODE_PRIVATE)
        if (intent?.data?.scheme == "futbolpro") prefs.edit().putBoolean("email_confirmed", true).apply()
        setContent {
            Box(Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.stadium_futuristic_green),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color(0xA6050B12), Color(0x97050B12), Color(0xA6050B12))
                        )
                    )
                )
                FutbolPro(
                prefs,
                prefs.getString("name", "Jugador") ?: "Jugador",
                prefs.getString("position", "Delantero") ?: "Delantero",
                prefs.getString("level", "Intermedio") ?: "Intermedio",
                prefs.getString("goal", "Mejorar rendimiento") ?: "Mejorar rendimiento",
                if (prefs.getString("nutrition_water_day", "") == SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())) prefs.getInt("nutrition_water_glasses", 0) else 0,
                prefs.getInt("sessions", 0),
                { n, p, l, g, w, s ->
                    prefs.edit().putString("name", n).putString("position", p)
                        .putString("level", l).putString("goal", g)
                        .putInt("water", w)
                        .putString("nutrition_water_day", SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()))
                        .putInt("nutrition_water_glasses", w)
                        .putInt("sessions", s).apply()
                }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data?.scheme == "futbolpro") {
            getSharedPreferences("futbol_pro", MODE_PRIVATE).edit().putBoolean("email_confirmed", true).apply()
            recreate()
        }
    }
}

@Composable
private fun FutbolPro(
    prefs: android.content.SharedPreferences,
    initialName: String, initialPosition: String, initialLevel: String, initialGoal: String,
    initialWater: Int, initialSessions: Int,
    save: (String, String, String, String, Int, Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    SideEffect { activePalette.value = if (prefs.getBoolean("dark_mode", true)) darkPalette else lightPalette }
    var page by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(initialName) }
    var position by remember { mutableStateOf(initialPosition) }
    var level by remember { mutableStateOf(initialLevel) }
    var goal by remember { mutableStateOf(initialGoal) }
    var water by remember { mutableIntStateOf(initialWater) }
    var sessions by remember { mutableIntStateOf(initialSessions) }
    LaunchedEffect(page) {
        val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        water = if (prefs.getString("nutrition_water_day", "") == today) {
            prefs.getInt("nutrition_water_glasses", 0)
        } else 0
    }
    var doneToday by remember { mutableStateOf(prefs.getString("last_training_day", "") == todayKey()) }
    var currentTrainingDay by remember { mutableStateOf(todayKey()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val refreshedDay = todayKey()
            if (refreshedDay != currentTrainingDay) {
                currentTrainingDay = refreshedDay
                doneToday = prefs.getString("last_training_day", "") == refreshedDay
            }
        }
    }
    var extra by remember { mutableStateOf("") }
    var signedIn by remember { mutableStateOf(!prefs.getString("sb_access_token_enc", null).isNullOrBlank()) }
    var onboardingComplete by remember { mutableStateOf(prefs.getBoolean("onboarding_complete", false)) }
    DisposableEffect(prefs) {
        val authListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "sb_access_token_enc") {
                signedIn = !prefs.getString("sb_access_token_enc", null).isNullOrBlank()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(authListener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(authListener) }
    }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var notificationsOpen by remember { mutableStateOf(false) }
    var notificationsRead by remember { mutableStateOf(prefs.getBoolean("notifications_read", false)) }

    LaunchedEffect(signedIn, name, position, level, goal, water, sessions) {
        save(name, position, level, goal, water, sessions)
        if (signedIn) {
            val syncResult = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
            if (syncResult.isFailure) {
                android.widget.Toast.makeText(
                    context,
                    "Los datos del jugador quedaron guardados en este teléfono, pero no se pudieron sincronizar. Revisa tu conexión.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    MaterialTheme(colorScheme = if (activePalette.value.dark) darkColorScheme(primary = Lime, background = Bg, surface = CardBg, onSurface = White, onBackground = White, onPrimary = Color(0xFF08120E), onSecondary = White) else lightColorScheme(primary = Lime, background = Bg, surface = CardBg, onSurface = White, onBackground = White, onPrimary = Color.White, onSecondary = White)) {
        if (!signedIn) {
            AuthPage(prefs) {
                name = prefs.getString("name", "Jugador") ?: "Jugador"
                position = prefs.getString("position", "Delantero") ?: "Delantero"
                level = prefs.getString("level", "Principiante") ?: "Principiante"
                goal = prefs.getString("goal", "Mejorar rendimiento") ?: "Mejorar rendimiento"
                water = prefs.getInt("water", 0)
                sessions = prefs.getInt("sessions", 0)
                signedIn = true
                onboardingComplete = prefs.getBoolean("onboarding_complete", false)
            }
        } else if (!onboardingComplete) {
            OnboardingPage(prefs) {
                name = prefs.getString("name", "Jugador") ?: "Jugador"
                position = prefs.getString("position", "Delantero") ?: "Delantero"
                level = prefs.getString("level", "Intermedio") ?: "Intermedio"
                goal = prefs.getString("goal", "Mejorar rendimiento") ?: "Mejorar rendimiento"
                onboardingComplete = true
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = CardBg, drawerContentColor = White) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            BrandHeader()
                            Spacer(Modifier.height(18.dp))
                            Text("TU ESPACIO DE JUGADOR", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        listOf(
                            Triple("Inicio", Icons.Filled.Home, 0),
                            Triple("Entrenamiento", Icons.Filled.FitnessCenter, 1),
                            Triple("Progreso y estadísticas", Icons.AutoMirrored.Filled.TrendingUp, 2),
                            Triple("IA del Jugador", Icons.Filled.AutoAwesome, 3),
                            Triple("Mi perfil", Icons.Filled.Person, 4),
                            Triple("Biblioteca", Icons.Filled.Explore, 5),
                            Triple("Retos", Icons.Filled.EmojiEvents, 6),
                            Triple("Partidos", Icons.Filled.SportsSoccer, 7),
                            Triple("Rendimiento", Icons.Filled.Insights, 9),
                            Triple("Nutrición", Icons.Filled.Restaurant, 10),
                            Triple("Metas", Icons.Filled.Flag, 11),
                            Triple("GPS y actividad", Icons.Filled.MyLocation, 13),
                            Triple("Mis videos", Icons.Filled.VideoLibrary, 14),
                            Triple("Conexiones", Icons.Filled.CloudSync, 15),
                            Triple("Mis rutinas", Icons.AutoMirrored.Filled.Assignment, 16),
                            Triple("CV futbolístico", Icons.Filled.Badge, 17)
                        ).forEach { item ->
                            NavigationDrawerItem(
                                label = { Text(item.first, fontWeight = if (page == item.third && extra.isEmpty()) FontWeight.Bold else FontWeight.Normal) },
                                selected = page == item.third && extra.isEmpty(),
                                icon = { Icon(item.second, null) },
                                onClick = { page = item.third; extra = ""; scope.launch { drawerState.close() } },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = CardAlt, selectedIconColor = Lime, selectedTextColor = Lime,
                                    unselectedIconColor = Muted, unselectedTextColor = White)
                            )
                        }
                        HorizontalDivider(color = CardAlt, modifier = Modifier.padding(vertical = 8.dp))
                        NavigationDrawerItem(
                            label = { Text("Configuración") }, selected = extra == "settings",
                            icon = { Icon(Icons.Filled.Settings, null) },
                            onClick = { extra = "settings"; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Cerrar sesión", color = Orange) }, selected = false,
                            icon = { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Orange) },
                            onClick = { extra = "logout"; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        }
                    }
                }
            ) {
            Scaffold(containerColor = Color.Transparent, topBar = {
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp, max = 76.dp).background(Color(0xF20B151D)).padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, "Abrir opciones", tint = Lime)
                        }
                        TextButton(onClick = { extra = "more" },
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)) {
                            Text("Más", color = Lime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(Modifier.weight(1f)) { BrandHeader() }
                    IconButton(onClick = {
                        notificationsOpen = true
                        notificationsRead = true
                        prefs.edit().putBoolean("notifications_read", true).apply()
                    }) {
                        BadgedBox(badge = {
                            if (!notificationsRead) Badge(containerColor = Orange)
                        }) {
                            Icon(Icons.Filled.Notifications, "Notificaciones", tint = Lime)
                        }
                    }
                }
            }, floatingActionButton = {
                if (prefs.getBoolean("help_bubble_enabled", true)) {
                    FutbolHelpBubble(page = page, extra = extra)
                }
            }, bottomBar = {
                NavigationBar(containerColor = CardBg, contentColor = Lime) {
                    listOf(Triple("Inicio", Icons.Filled.Home, 0), Triple("Entreno", Icons.Filled.FitnessCenter, 1),
                        Triple("Progreso", Icons.AutoMirrored.Filled.TrendingUp, 2), Triple("Perfil", Icons.Filled.Person, 4)).forEach { item ->
                        NavigationBarItem(selected = page == item.third && extra.isEmpty(),
                            onClick = { page = item.third; extra = "" }, icon = { Icon(item.second, null) },
                            label = { Text(item.first, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Lime, selectedTextColor = Lime, indicatorColor = CardAlt,
                                unselectedIconColor = Muted, unselectedTextColor = Muted))
                    }
                }
            }) { padding ->
                if (notificationsOpen) AlertDialog(
                    onDismissRequest = { notificationsOpen = false },
                    containerColor = CardBg,
                    title = { Text("Centro de notificaciones", color = White, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(color = CardAlt, shape = RoundedCornerShape(14.dp)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (doneToday) Icons.Filled.CheckCircle else Icons.Filled.FitnessCenter, null, tint = Lime)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(if (doneToday) "Entrenamiento completado" else "Tu entrenamiento te espera", color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(if (doneToday) "¡Buen trabajo! Dedica tiempo a recuperarte." else "Entra en Entrenamiento para completar tu sesión de hoy.", color = Muted, fontSize = 11.sp)
                                    }
                                }
                            }
                            Surface(color = CardAlt, shape = RoundedCornerShape(14.dp)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.WaterDrop, null, tint = Blue)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("Hidratación", color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(if (water < 4) "Recuerda beber agua regularmente y registrar tus vasos." else "Sigue hidratándote durante el día.", color = Muted, fontSize = 11.sp)
                                    }
                                }
                            }
                            Text("Los recordatorios se actualizan con tu actividad en FUTBOL PRO.", color = Muted, fontSize = 10.sp)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { notificationsOpen = false; page = 1; extra = "" }) {
                            Text("Ver entrenamiento", color = Lime)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { notificationsOpen = false }) { Text("Cerrar", color = Muted) }
                    }
                )
                if (extra == "logout") {
                    LaunchedEffect(extra) { SupabaseRest.signOut(prefs); signedIn = false; extra = "" }
                }
                if (extra.isEmpty() && (page in 5..7 || page in 9..11)) {
                    val section = when (page) {
                        5 -> "Biblioteca"
                        6 -> "Retos"
                        7 -> "Partidos"
                        9 -> "Rendimiento"
                        10 -> "Nutrición"
                        else -> "Metas"
                    }
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        FeaturesHub(prefs, initialSection = section, onSessionRegistered = {
                            if (!doneToday) {
                                sessions += 1
                                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                val dates = prefs.getString("workout_dates", "")?.split(",")
                                    ?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
                                if (!dates.contains(today)) dates.add(today)
                                prefs.edit()
                                    .putString("last_training_day", today)
                                    .putString("workout_dates", dates.takeLast(180).joinToString(","))
                                    .apply()
                                doneToday = true
                            }
                        })
                    }
                } else if (extra.isEmpty() && page in 13..15) {
                    val tool = when (page) {
                        13 -> "GPS"
                        14 -> "Media"
                        else -> "Conexiones"
                    }
                    Box(Modifier.fillMaxSize().padding(padding)) { AdvancedHub(prefs, initialTab = tool, onSignOut = { scope.launch { SupabaseRest.signOut(prefs); signedIn = false } }) }
                } else if (extra.isEmpty() && page == 16) {
                    Box(Modifier.fillMaxSize().padding(padding)) { PlayerRoutinesPage(prefs) }
                } else {
                    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 10.dp)) {
                        when (extra) {
                            "more" -> MorePage(
                                onNavigate = { target -> page = target; extra = "" },
                                onSettings = { extra = "settings" },
                                onLogout = { extra = "logout" }
                            )
                            "habits" -> HabitsPage(prefs) { extra = "" }
                            "settings" -> SettingsPage(prefs, { extra = "" }, {
                                scope.launch { SupabaseRest.signOut(prefs); signedIn = false }
                            })
                            else -> when (page) {
                                0 -> HomePage(name, position, level, water, sessions, doneToday,
                                    { page = 1 }, { water++ }, { page = 10; extra = "" }, { extra = "habits" },
                                    { page = 2 }, { page = 3 }, { page = 4 }, { page = 5 }, { page = 6 })
                                1 -> TrainingPage(position, level, doneToday, prefs, {
                                    if (!doneToday) {
                                        sessions++
                                        val completedAt = Date()
                                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(completedAt)
                                        val goalDay = SimpleDateFormat("yyyyMMdd", Locale.US).format(completedAt)
                                        val goalWeekKey = SimpleDateFormat("yyyy-'W'ww", Locale.US).format(completedAt)
                                        val weeklyGoal = prefs.getInt("goal_weekly_sessions", 4).coerceIn(1, 7)
                                        val progress = WeeklySessionProgressPolicy.recordSession(
                                            currentCount = prefs.getInt("goal_sessions_done_$goalWeekKey", 0),
                                            weeklyGoal = weeklyGoal,
                                            previousRecordedDay = prefs.getString("goal_session_day", "").orEmpty(),
                                            currentDay = goalDay
                                        )
                                        val dates = prefs.getString("workout_dates", "")?.split(",")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
                                        if (!dates.contains(today)) dates.add(today)
                                        prefs.edit()
                                            .putString("last_training_day", today)
                                            .putString("workout_dates", dates.takeLast(180).joinToString(","))
                                            .putString("goal_session_day", progress.recordedDay)
                                            .putInt("goal_sessions_done_$goalWeekKey", progress.count)
                                            .apply()
                                    }
                                    doneToday = true
                                },
                                    onSaveRoutine = { answer, place, focus, duration ->
                                        val created = PlayerRoutineStore.save(prefs, answer, place, focus, duration)
                                        if (created.isEmpty()) {
                                            false
                                        } else {
                                            created.forEach { routine ->
                                                scope.launch {
                                                    val syncResult = runSuspendCatching {
                                                        val routineId = routine.optString("id")
                                                        val cloudId = SupabaseRest.savePlayerRoutine(prefs, routine)
                                                        if (cloudId.isBlank()) error("No se recibió confirmación de la nube.")
                                                        PlayerRoutineStore.attachCloudId(prefs, routineId, cloudId)
                                                        PlayerRoutineStore.read(prefs).firstOrNull { it.optString("id") == routineId }?.let {
                                                            SupabaseRest.updatePlayerRoutine(prefs, it)
                                                        }
                                                    }
                                                    if (syncResult.isFailure) {
                                                        android.widget.Toast.makeText(
                                                            context,
                                                            "La rutina quedó guardada en este teléfono, pero no se pudo sincronizar. Revisa tu conexión.",
                                                            android.widget.Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                }
                                            }
                                            true
                                        }
                                    },
                                    onOpenRoutines = { page = 16 }
                                )
                                2 -> ProgressPage(sessions, water, prefs)
                                3 -> CoachPage(name, position, level, goal, prefs)
                                4 -> ProfilePage(prefs, name, { name = it }, position, { position = it }, level, { level = it },
                                    goal, { goal = it }, water, { water = it }, { page = 10; extra = "" }, { extra = "habits" })
                                17 -> PlayerCvPage(prefs, name, position, level) {
                                    // Fuerza el respaldo al salir para no perder el último cambio si el debounce se cancela.
                                    scope.launch {
                                        val syncResult = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
                                        if (syncResult.isFailure) {
                                            android.widget.Toast.makeText(
                                                context,
                                                "El CV quedó guardado en este teléfono, pero no se pudo sincronizar. Revisa tu conexión.",
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                    page = 0
                                }
                                else -> HomePage(name, position, level, water, sessions, doneToday,
                                    { page = 1 }, { water++ }, { page = 10; extra = "" }, { extra = "habits" },
                                    { page = 2 }, { page = 3 }, { page = 4 }, { page = 5 }, { page = 6 })
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PitchArtwork() {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF071C19))
    ) {
        Box(
            Modifier.fillMaxWidth().height(258.dp).background(
                Brush.linearGradient(
                    listOf(Color(0xFF071C19), Color(0xFF123C30), Color(0xFF071923))
                )
            )
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val whiteLine = Color.White.copy(alpha = .34f)
                // Luces del estadio y resplandor superior.
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFB8FFE0).copy(alpha = .22f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(w * .78f, h * .08f),
                        radius = h * .72f
                    ),
                    radius = h * .72f,
                    center = androidx.compose.ui.geometry.Offset(w * .78f, h * .08f)
                )
                for (i in 0..5) {
                    drawCircle(
                        Color(0xFFD9FFF0).copy(alpha = .45f - i * .045f),
                        radius = (2.5f - i * .25f).dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(w * (.58f + i * .065f), h * .10f)
                    )
                }
                // Césped en perspectiva.
                val field = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * .40f, h * .47f)
                    lineTo(w * 1.04f, h * .35f)
                    lineTo(w * 1.04f, h * 1.08f)
                    lineTo(w * .25f, h * 1.08f)
                    close()
                }
                drawPath(field, Brush.linearGradient(listOf(Color(0xFF1B7554), Color(0xFF0C382D))))
                for (i in 0..4) {
                    val y = h * (.57f + i * .105f)
                    drawLine(
                        Color.White.copy(alpha = .045f),
                        androidx.compose.ui.geometry.Offset(w * (.36f - i * .035f), y),
                        androidx.compose.ui.geometry.Offset(w * 1.04f, y - h * .10f),
                        1.dp.toPx()
                    )
                }
                drawLine(whiteLine, androidx.compose.ui.geometry.Offset(w * .69f, h * .43f),
                    androidx.compose.ui.geometry.Offset(w * .69f, h * 1.03f), 1.4.dp.toPx())
                drawCircle(
                    whiteLine, radius = h * .17f,
                    center = androidx.compose.ui.geometry.Offset(w * .69f, h * .76f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
                )
                drawRoundRect(
                    whiteLine,
                    topLeft = androidx.compose.ui.geometry.Offset(w * .79f, h * .57f),
                    size = androidx.compose.ui.geometry.Size(w * .23f, h * .38f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
                )
                // Balón con volumen y sombra.
                drawCircle(Color.Black.copy(alpha = .25f), h * .075f,
                    androidx.compose.ui.geometry.Offset(w * .84f, h * .86f))
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White, Color(0xFFE0E8E5), Color(0xFF71827C)),
                        center = androidx.compose.ui.geometry.Offset(w * .82f, h * .81f),
                        radius = h * .12f
                    ),
                    h * .065f,
                    androidx.compose.ui.geometry.Offset(w * .82f, h * .81f)
                )
                drawCircle(Color(0xFF17251F), h * .018f,
                    androidx.compose.ui.geometry.Offset(w * .82f, h * .81f))
                drawLine(Color(0xFF17251F), androidx.compose.ui.geometry.Offset(w * .78f, h * .79f),
                    androidx.compose.ui.geometry.Offset(w * .86f, h * .83f), 1.dp.toPx())
                drawLine(Color(0xFF17251F), androidx.compose.ui.geometry.Offset(w * .80f, h * .86f),
                    androidx.compose.ui.geometry.Offset(w * .84f, h * .76f), 1.dp.toPx())
                // Jugador original de espaldas: cabeza, camiseta, brazos, shorts y piernas.
                val player = Color(0xFF07131A)
                val highlight = Color(0xFFB8F5D9)
                val px = w * .79f
                val head = androidx.compose.ui.geometry.Offset(px, h * .23f)
                drawOval(Color.Black.copy(alpha = .35f),
                    topLeft = androidx.compose.ui.geometry.Offset(px - 38.dp.toPx(), h * .89f),
                    size = androidx.compose.ui.geometry.Size(82.dp.toPx(), 12.dp.toPx()))
                drawCircle(Color(0xFFB9825E), 17.dp.toPx(), head)
                drawArc(player, 180f, 180f, false,
                    androidx.compose.ui.geometry.Offset(px - 18.dp.toPx(), h * .18f),
                    androidx.compose.ui.geometry.Size(36.dp.toPx(), 25.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Fill)
                val shirt = androidx.compose.ui.graphics.Path().apply {
                    moveTo(px - 31.dp.toPx(), h * .31f); lineTo(px - 48.dp.toPx(), h * .39f)
                    lineTo(px - 35.dp.toPx(), h * .61f); lineTo(px - 24.dp.toPx(), h * .58f)
                    lineTo(px - 21.dp.toPx(), h * .70f); lineTo(px + 23.dp.toPx(), h * .70f)
                    lineTo(px + 27.dp.toPx(), h * .58f); lineTo(px + 39.dp.toPx(), h * .61f)
                    lineTo(px + 49.dp.toPx(), h * .39f); lineTo(px + 29.dp.toPx(), h * .31f)
                    close()
                }
                drawPath(shirt, Brush.linearGradient(listOf(Color(0xFF0C2630), Color(0xFF164C3D), Color(0xFF071C24))))
                drawPath(shirt, highlight.copy(alpha=.65f), style=androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
                // Franjas luminosas de la camiseta para dar profundidad sin APIs de Canvas Android.
                drawLine(Color(0xFFB8F5D9).copy(alpha=.85f),
                    androidx.compose.ui.geometry.Offset(px - 13.dp.toPx(), h * .37f),
                    androidx.compose.ui.geometry.Offset(px - 13.dp.toPx(), h * .64f), 2.dp.toPx())
                drawLine(Color(0xFFB8F5D9).copy(alpha=.85f),
                    androidx.compose.ui.geometry.Offset(px + 13.dp.toPx(), h * .37f),
                    androidx.compose.ui.geometry.Offset(px + 13.dp.toPx(), h * .64f), 2.dp.toPx())
                drawLine(Color(0xFFB9825E), androidx.compose.ui.geometry.Offset(px - 39.dp.toPx(), h * .40f), androidx.compose.ui.geometry.Offset(px - 47.dp.toPx(), h * .66f), 10.dp.toPx())
                drawLine(Color(0xFFB9825E), androidx.compose.ui.geometry.Offset(px + 39.dp.toPx(), h * .40f), androidx.compose.ui.geometry.Offset(px + 48.dp.toPx(), h * .63f), 10.dp.toPx())
                drawRect(Color(0xFF08151D), androidx.compose.ui.geometry.Offset(px - 24.dp.toPx(), h * .69f), androidx.compose.ui.geometry.Size(48.dp.toPx(), 31.dp.toPx()))
                drawLine(Color(0xFFB9825E), androidx.compose.ui.geometry.Offset(px - 14.dp.toPx(), h * .80f), androidx.compose.ui.geometry.Offset(px - 22.dp.toPx(), h * .96f), 13.dp.toPx())
                drawLine(Color(0xFFB9825E), androidx.compose.ui.geometry.Offset(px + 14.dp.toPx(), h * .80f), androidx.compose.ui.geometry.Offset(px + 28.dp.toPx(), h * .95f), 13.dp.toPx())
                drawLine(Color(0xFF111820), androidx.compose.ui.geometry.Offset(px - 22.dp.toPx(), h * .96f), androidx.compose.ui.geometry.Offset(px - 37.dp.toPx(), h * .97f), 8.dp.toPx())
                drawLine(Color(0xFF111820), androidx.compose.ui.geometry.Offset(px + 28.dp.toPx(), h * .95f), androidx.compose.ui.geometry.Offset(px + 42.dp.toPx(), h * .96f), 8.dp.toPx())
            }
            Column(Modifier.align(Alignment.CenterStart).padding(start = 18.dp, top = 12.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF35D39A)))
                    Spacer(Modifier.width(6.dp))
                    Text("CENTRO DE ALTO RENDIMIENTO", color = Color(0xFF9FFFD1),
                        fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                }
                Spacer(Modifier.height(9.dp))
                Text("ENTRENA COMO\nUN PROFESIONAL", color = Color.White,
                    fontSize = 21.sp, fontWeight = FontWeight.Black, lineHeight = 24.sp)
                Spacer(Modifier.height(7.dp))
                Text("TÉCNICA  ·  VISIÓN  ·  POTENCIA", color = Color(0xFFB7D8CC),
                    fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
            }
            Box(
                Modifier.align(Alignment.BottomEnd).padding(12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0A211C).copy(alpha = .88f))
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text("FUTBOL PRO  /  TRAINING", color = Color(0xFF9FFFD1),
                    fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
            }
        }
    }
}

@Composable
private fun AuthPage(prefs: android.content.SharedPreferences, onSignedIn: () -> Unit) {
    val scope = rememberCoroutineScope()
    var register by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf(prefs.getString("sb_email", "") ?: "") }
    var password by remember { mutableStateOf("") }
    var playerName by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf(if (prefs.getBoolean("email_confirmed", false)) "¡Correo confirmado! Ahora inicia sesión con tu correo y contraseña." else "") }
    var error by remember { mutableStateOf(false) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = Color(0xFF72E5B2),
        unfocusedBorderColor = Color(0xFF668078),
        focusedLabelColor = Color(0xFF9AF2C6),
        unfocusedLabelColor = Color(0xFFB5C9C1),
        cursorColor = Color(0xFF9AF2C6)
    )
    Box(Modifier.fillMaxSize().background(Color(0xFF050B12))) {
        Image(
            painter = painterResource(id = R.drawable.art_brand_stadium),
            contentDescription = "Estadio FUTBOL PRO como fondo de inicio de sesión",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0x66030A12), Color(0x88030A12), Color(0xB0030A12)))
        ))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Image(
                painter = painterResource(id = R.drawable.logo_futbol_pro),
                contentDescription = "Escudo oficial FUTBOL PRO",
                modifier = Modifier.size(112.dp).clip(RoundedCornerShape(26.dp))
            )
            Spacer(Modifier.height(13.dp))
            Text("FUTBOL PRO", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            Text(if (register) "TU CARRERA EMPIEZA AQUÍ" else "VUELVE AL CAMPO", color = Color(0xFF8DE8B8),
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Spacer(Modifier.height(17.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10241F).copy(alpha = .96f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (register) "CREAR CUENTA" else "INICIAR SESIÓN", color = Color.White,
                        fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (register) "Guarda tu progreso y personaliza tus entrenamientos."
                        else "Entra y continúa tu plan de entrenamiento.",
                        color = Color(0xFFB5C9C1), fontSize = 11.sp)
                    Spacer(Modifier.height(15.dp))
                    if (register) OutlinedTextField(
                        value = playerName, onValueChange = { playerName = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Nombre del jugador") },
                        singleLine = true, shape = RoundedCornerShape(13.dp), colors = fieldColors
                    )
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Correo electrónico") },
                        singleLine = true, shape = RoundedCornerShape(13.dp), colors = fieldColors
                    )
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Contraseña (mínimo 8 caracteres)") },
                        singleLine = true, shape = RoundedCornerShape(13.dp),
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        colors = fieldColors
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        scope.launch {
                            busy = true; message = ""; error = false
                            try {
                                if (register) prefs.edit().putString("pending_registration_name", playerName).apply()
                                val result = SupabaseRest.authenticate(email, password, register, prefs)
                                message = result
                                if (register) {
                                    if (playerName.isNotBlank()) prefs.edit().putString("name", playerName).apply()
                                    if (!prefs.getString("sb_access_token_enc", null).isNullOrBlank()) onSignedIn()
                                } else {
                                    prefs.edit().putBoolean("email_confirmed", false).apply()
                                    onSignedIn()
                                }
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                message = e.message ?: "No se pudo completar la operación."
                                error = true
                            } finally {
                                busy = false
                            }
                        }
                    }, enabled = !busy && email.contains("@") && password.length >= 8 && (!register || playerName.isNotBlank()),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20C889), contentColor = Color(0xFF062018)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (busy) "Un momento..." else if (register) "Crear mi cuenta" else "Iniciar sesión",
                            fontWeight = FontWeight.ExtraBold)
                    }
                    TextButton(onClick = { register = !register; message = ""; error = false }) {
                        Text(if (register) "Ya tengo cuenta · Iniciar sesión" else "Soy nuevo · Crear una cuenta",
                            color = Color(0xFF9AF2C6), fontWeight = FontWeight.Bold)
                    }
                    if (message.isNotBlank()) {
                        Surface(color = if (error) Color(0xFF512C27) else Color(0xFF183D30),
                            shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(message, color = if (error) Color(0xFFFFB49E) else Color(0xFF9AF2C6),
                                fontSize = 11.sp, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Al registrarte recibirás un correo para confirmar tu dirección. Después vuelve aquí e inicia sesión.",
                color = Color(0xFFB5C9C1), fontSize = 10.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsPage(prefs: android.content.SharedPreferences, back: () -> Unit, signOut: () -> Unit) {
 val ctx=LocalContext.current
 var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode",true)) }
 var helpBubbleEnabled by remember { mutableStateOf(prefs.getBoolean("help_bubble_enabled",true)) }
 var restSoundEnabled by remember { mutableStateOf(prefs.getBoolean("rest_sound_enabled",true)) }
 var restVibrationEnabled by remember { mutableStateOf(prefs.getBoolean("rest_vibration_enabled",true)) }
 var reminderEnabled by remember { mutableStateOf(prefs.getBoolean("training_reminder_enabled",false)) }
 var reminderHour by remember { mutableStateOf(prefs.getInt("training_reminder_hour",18)) }
 var reminderMinute by remember { mutableStateOf(prefs.getInt("training_reminder_minute",0)) }
 fun scheduleReminderAtSelectedTime() {
  val now=java.util.Calendar.getInstance()
  val next=java.util.Calendar.getInstance().apply {
   set(java.util.Calendar.HOUR_OF_DAY,reminderHour)
   set(java.util.Calendar.MINUTE,reminderMinute)
   set(java.util.Calendar.SECOND,0)
   set(java.util.Calendar.MILLISECOND,0)
   if(timeInMillis<=now.timeInMillis) add(java.util.Calendar.DAY_OF_YEAR,1)
  }
  val delayMs=(next.timeInMillis-now.timeInMillis).coerceAtLeast(0L)
  val request=androidx.work.PeriodicWorkRequestBuilder<TrainingReminderWorker>(24,java.util.concurrent.TimeUnit.HOURS)
   .setInitialDelay(delayMs,java.util.concurrent.TimeUnit.MILLISECONDS).build()
  androidx.work.WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("futbolpro_daily_reminder",androidx.work.ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,request)
 }
 fun enableReminder() {
  scheduleReminderAtSelectedTime()
  reminderEnabled=true;prefs.edit().putBoolean("training_reminder_enabled",true).apply()
 }
 val permissionLauncher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)enableReminder() else {reminderEnabled=false;prefs.edit().putBoolean("training_reminder_enabled",false).apply()}}
 BackHeader("CONFIGURACIÓN",back)
 Text("Tu cuenta y tu aplicación.",color=White,fontSize=25.sp,fontWeight=FontWeight.ExtraBold)
 Spacer(Modifier.height(14.dp))
 Panel {
  Text("CUENTA",color=Lime,fontSize=10.sp,fontWeight=FontWeight.Bold)
  Text(prefs.getString("sb_email","Correo no disponible")?:"Correo no disponible",color=White,fontWeight=FontWeight.SemiBold)
  Text("Sesión protegida en este dispositivo.",color=Muted,fontSize=10.sp)
 }
 Panel {
  Text("APARIENCIA",color=Lime,fontSize=10.sp,fontWeight=FontWeight.Bold)
  Row(verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f)){Text(if(darkMode)"Modo oscuro" else "Modo claro",color=White,fontWeight=FontWeight.SemiBold);Text(if(darkMode)"Fondo oscuro, tarjetas profundas y acentos verdes." else "Fondo claro, tarjetas blancas y acentos verdes.",color=Muted,fontSize=11.sp)}
   Switch(checked=darkMode,onCheckedChange={darkMode=it;prefs.edit().putBoolean("dark_mode",it).apply();activePalette.value=if(it)darkPalette else lightPalette})
  }
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilterChip(selected=!darkMode,onClick={darkMode=false;prefs.edit().putBoolean("dark_mode",false).apply();activePalette.value=lightPalette},label={Text("☀ Claro")})
   FilterChip(selected=darkMode,onClick={darkMode=true;prefs.edit().putBoolean("dark_mode",true).apply();activePalette.value=darkPalette},label={Text("☾ Oscuro")})
  }
 }
 Panel {
  Text("AYUDA DENTRO DE LA APP",color=Lime,fontSize=10.sp,fontWeight=FontWeight.Bold)
  Row(verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f)) {
    Text("Consejos flotantes",color=White,fontWeight=FontWeight.SemiBold)
    Text("Muestra u oculta la burbuja de ayuda de FUTBOL PRO. No necesita permisos especiales.",color=Muted,fontSize=10.sp)
   }
   Switch(checked=helpBubbleEnabled,onCheckedChange={enabled->
    helpBubbleEnabled=enabled
    prefs.edit().putBoolean("help_bubble_enabled",enabled).apply()
   })
  }
 }
 Panel {
  Text("NOTIFICACIONES Y RECORDATORIOS",color=Lime,fontSize=10.sp,fontWeight=FontWeight.Bold)
  Text("Controla desde aquí el recordatorio diario de entrenamiento.",color=Muted,fontSize=11.sp)
  Row(verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("Recordatorio diario",color=White,fontWeight=FontWeight.SemiBold);Text("Te recuerda revisar tu plan y entrenar a tu ritmo.",color=Muted,fontSize=10.sp)}
   Switch(checked=reminderEnabled,onCheckedChange={enabled->
    if(!enabled){androidx.work.WorkManager.getInstance(ctx).cancelUniqueWork("futbolpro_daily_reminder");reminderEnabled=false;prefs.edit().putBoolean("training_reminder_enabled",false).apply()}
    else if(android.os.Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(ctx,android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    else enableReminder()
   })
  }
  Row(verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f)){Text("Hora aproximada",color=White,fontWeight=FontWeight.SemiBold);Text(String.format(java.util.Locale.getDefault(),"%02d:%02d",reminderHour,reminderMinute),color=Muted,fontSize=11.sp)}
   TextButton(onClick={
    android.app.TimePickerDialog(ctx,{_,hour,minute->
     reminderHour=hour;reminderMinute=minute
     prefs.edit().putInt("training_reminder_hour",hour).putInt("training_reminder_minute",minute).apply()
     if(reminderEnabled)scheduleReminderAtSelectedTime()
    },reminderHour,reminderMinute,true).show()
   }) { Text("Cambiar hora",color=Lime) }
  }
  Text("La hora es orientativa: Android puede retrasar el aviso para ahorrar batería. También puedes revisar los permisos desde los ajustes del teléfono.",color=Muted,fontSize=10.sp)
 }
 Panel {
  Text("TEMPORIZADOR DE DESCANSO",color=Lime,fontSize=10.sp,fontWeight=FontWeight.Bold)
  Text("Elige cómo quieres que te avise cuando termine el descanso.",color=Muted,fontSize=11.sp)
  Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Aviso con sonido",color=White,fontWeight=FontWeight.SemiBold);Text("Reproduce un pitido al terminar.",color=Muted,fontSize=10.sp)};Switch(checked=restSoundEnabled,onCheckedChange={restSoundEnabled=it;prefs.edit().putBoolean("rest_sound_enabled",it).apply()})}
  HorizontalDivider(color=CardAlt)
  Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Aviso con vibración",color=White,fontWeight=FontWeight.SemiBold);Text("Usa la respuesta háptica del teléfono.",color=Muted,fontSize=10.sp)};Switch(checked=restVibrationEnabled,onCheckedChange={restVibrationEnabled=it;prefs.edit().putBoolean("rest_vibration_enabled",it).apply()})}
 }
 Panel {
  Text("INFORMACIÓN LEGAL Y USO RESPONSABLE",color=Lime,fontSize=10.sp,fontWeight=FontWeight.Bold)
  Text("Aviso sobre entrenamiento y rendimiento",color=White,fontWeight=FontWeight.SemiBold)
  Text("FUTBOL PRO es una herramienta de apoyo para organizar entrenamientos y registrar actividad. Sus rutinas, métricas y estimaciones son orientativas: no garantizan resultados ni sustituyen la valoración de un entrenador cualificado o de un profesional sanitario. Ajusta el esfuerzo a tu condición física y detén la actividad si sientes dolor, mareo o malestar.",color=Muted,fontSize=11.sp)
  HorizontalDivider(color=CardAlt,modifier=Modifier.padding(vertical=10.dp))
  Text("Nutrición y hábitos",color=White,fontWeight=FontWeight.SemiBold)
  Text("El contenido de nutrición e hidratación es información general y no constituye diagnóstico, tratamiento ni un plan médico o nutricional individualizado.",color=Muted,fontSize=11.sp)
  HorizontalDivider(color=CardAlt,modifier=Modifier.padding(vertical=10.dp))
  Text("Inteligencia artificial y vídeos",color=White,fontWeight=FontWeight.SemiBold)
  Text("Las respuestas generadas por IA pueden contener errores y deben verificarse antes de aplicarlas. Guardar o subir un vídeo no significa que haya sido analizado automáticamente. No utilices estas funciones como sustituto de una evaluación profesional.",color=Muted,fontSize=11.sp)
  HorizontalDivider(color=CardAlt,modifier=Modifier.padding(vertical=10.dp))
  Text("Datos y sincronización",color=White,fontWeight=FontWeight.SemiBold)
  Text("Parte de la información se guarda en este dispositivo. Cuando utilizas una cuenta y hay conexión, determinados datos del perfil y las rutinas se sincronizan con Supabase; los vídeos seleccionados pueden subirse a su almacenamiento. Cerrar sesión no equivale a borrar los datos locales ni los datos almacenados en el servidor.",color=Muted,fontSize=11.sp)
  Text("Esta información es un aviso de uso responsable, no una Política de Privacidad completa ni unos Términos de Servicio. Antes de distribuir la app públicamente, deben completarse esos documentos con los datos verificados del responsable, proveedores, conservación, derechos y procedimientos de eliminación.",color=Orange,fontSize=10.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=10.dp))
 }
 Button(onClick=signOut,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFFFE9D6),contentColor=Orange)){Icon(Icons.AutoMirrored.Filled.Logout,null);Spacer(Modifier.width(8.dp));Text("Cerrar sesión")}
}

@Composable
private fun PlayerCvPage(prefs:android.content.SharedPreferences,name:String,position:String,level:String,onBack:()->Unit) {
 val context = androidx.compose.ui.platform.LocalContext.current
 var fullName by remember{mutableStateOf(prefs.getString("cv_full_name",name)?:name)}
 var age by remember{mutableStateOf(prefs.getString("cv_age","")?:"")}
 var height by remember{mutableStateOf(prefs.getString("cv_height","")?:"")}
 var foot by remember{mutableStateOf(prefs.getString("cv_foot","")?:"")}
 var club by remember{mutableStateOf(prefs.getString("cv_club","")?:"")}
 var experience by remember{mutableStateOf(prefs.getString("cv_experience","")?:"")}
 var achievements by remember{mutableStateOf(prefs.getString("cv_achievements","")?:"")}
 var contact by remember{mutableStateOf(prefs.getString("cv_contact","")?:"")}
 var email by remember{mutableStateOf(prefs.getString("cv_email",prefs.getString("sb_email","")?:"")?:"")}
 fun save(){prefs.edit().putString("cv_full_name",fullName).putString("cv_age",age).putString("cv_height",height).putString("cv_foot",foot).putString("cv_club",club).putString("cv_experience",experience).putString("cv_achievements",achievements).putString("cv_contact",contact).putString("cv_email",email).apply()}
 var cvChanged by remember { mutableStateOf(false) }
 LaunchedEffect(cvChanged,fullName,age,height,foot,club,experience,achievements,contact,email) {
  if(cvChanged) {
   delay(900)
   val syncResult = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
   if (syncResult.isFailure) {
    android.widget.Toast.makeText(
     context,
     "El CV quedó guardado en este teléfono, pero no se pudo sincronizar. Revisa tu conexión.",
     android.widget.Toast.LENGTH_LONG
    ).show()
   }
  }
 }
 fun cvText()=buildString{
  appendLine("CURRÍCULUM DE FUTBOLISTA");appendLine(fullName.ifBlank{"Nombre del jugador"});appendLine("POSICIÓN: $position");appendLine("NIVEL: $level")
  if(age.isNotBlank())appendLine("EDAD: $age");if(height.isNotBlank())appendLine("ALTURA: $height");if(foot.isNotBlank())appendLine("PIE DOMINANTE: $foot");if(club.isNotBlank())appendLine("CLUB / EQUIPO: $club")
  if(experience.isNotBlank()){appendLine();appendLine("EXPERIENCIA");appendLine(experience)}
  if(achievements.isNotBlank()){appendLine();appendLine("LOGROS Y ESTADÍSTICAS");appendLine(achievements)}
  val matches=prefs.getInt("match_count",0);val goals=prefs.getInt("match_goals",0);val assists=prefs.getInt("match_assists",0)
  if(matches>0){appendLine();appendLine("ESTADÍSTICAS REGISTRADAS");appendLine("Partidos: $matches");appendLine("Goles: $goals");appendLine("Asistencias: $assists");appendLine("Participaciones de gol: ${goals+assists}")}
  if(contact.isNotBlank()||email.isNotBlank()){appendLine();appendLine("CONTACTO");if(contact.isNotBlank())appendLine("Teléfono: $contact");if(email.isNotBlank())appendLine("Correo: $email")}
 }
 val ctx=LocalContext.current
 var sharePdfAfterSave by remember { mutableStateOf(false) }
 val pdfLauncher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){ uri ->
  if(uri!=null){
   val result=runCatching{writePlayerCvPdf(ctx,uri,cvText())}
   if(result.isSuccess && sharePdfAfterSave){
    runCatching {
     val send=Intent(Intent.ACTION_SEND).apply {
      type="application/pdf"
      putExtra(Intent.EXTRA_STREAM,uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      clipData=android.content.ClipData.newUri(ctx.contentResolver,"CV futbolístico",uri)
     }
     ctx.startActivity(Intent.createChooser(send,"Compartir CV en PDF"))
    }.onFailure {
     android.widget.Toast.makeText(ctx,"El PDF se guardó, pero no se pudo abrir el menú para compartir.",android.widget.Toast.LENGTH_LONG).show()
    }
   } else {
    android.widget.Toast.makeText(ctx,if(result.isSuccess)"CV guardado como PDF." else "No se pudo crear el PDF. Inténtalo de nuevo.",android.widget.Toast.LENGTH_LONG).show()
   }
  }
  sharePdfAfterSave=false
 }
 BackHeader("CV FUTBOLÍSTICO",onBack)
 Text("Crea tu perfil deportivo y compártelo con clubes, entrenadores o representantes.",color=Muted,fontSize=11.sp)
 Spacer(Modifier.height(12.dp))
 Panel {
  Text("DATOS DEL JUGADOR",color=Lime,fontWeight=FontWeight.Bold,fontSize=10.sp)
  OutlinedTextField(fullName,{fullName=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Nombre completo")})
  OutlinedTextField(age,{age=it.filter(Char::isDigit).take(2);save();cvChanged=true},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Edad")})
  OutlinedTextField(height,{height=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Altura (opcional)")})
  OutlinedTextField(foot,{foot=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Pie dominante")})
  OutlinedTextField(club,{club=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Club o equipo actual/anterior")})
  OutlinedTextField(experience,{experience=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),minLines=3,label={Text("Experiencia futbolística")})
  OutlinedTextField(achievements,{achievements=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),minLines=3,label={Text("Logros, torneos y estadísticas")})
  OutlinedTextField(contact,{contact=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Teléfono de contacto (opcional)")})
  OutlinedTextField(email,{email=it;save();cvChanged=true},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Correo de contacto")})
  Button(onClick={save();sharePdfAfterSave=false;pdfLauncher.launch("CV_Futbolistico_${fullName.trim().ifBlank{"Jugador"}.replace(Regex("[^A-Za-z0-9_-]"),"_").take(40)}.pdf")},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Color(0xFF07120D))){Icon(Icons.Filled.PictureAsPdf,null);Spacer(Modifier.width(8.dp));Text("Exportar CV en PDF")}
  Spacer(Modifier.height(7.dp))
  OutlinedButton(onClick={save();sharePdfAfterSave=true;pdfLauncher.launch("CV_Futbolistico_${fullName.trim().ifBlank{"Jugador"}.replace(Regex("[^A-Za-z0-9_-]"),"_").take(40)}.pdf")},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Share,null);Spacer(Modifier.width(8.dp));Text("Compartir CV en PDF",color=Lime)}
  Spacer(Modifier.height(7.dp))
  OutlinedButton(onClick={
   save()
   val share=Intent(Intent.ACTION_SEND).apply{
    type="text/plain"
    putExtra(Intent.EXTRA_SUBJECT,"CV futbolístico · $fullName")
    putExtra(Intent.EXTRA_TEXT,cvText())
   }
   runCatching{ctx.startActivity(Intent.createChooser(share,"Compartir CV futbolístico"))}
    .onFailure {
     android.widget.Toast.makeText(ctx,"No se pudo abrir la opción para compartir el CV.",android.widget.Toast.LENGTH_LONG).show()
    }
  },modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Share,null);Spacer(Modifier.width(8.dp));Text("Compartir CV en texto",color=Lime)}
 }
 Panel {Text("VISTA PREVIA",color=Lime,fontWeight=FontWeight.Bold,fontSize=10.sp);Text(cvText(),color=White,fontSize=11.sp,lineHeight=17.sp)}
}


private fun writePlayerCvPdf(context:android.content.Context,uri:android.net.Uri,content:String){
 val document=android.graphics.pdf.PdfDocument()
 try{
  val width=595
  val height=842
  val bodyPaint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(35,48,57);textSize=11f;typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL)}
  val boldPaint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(20,92,66);textSize=12f;typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD)}
  val titlePaint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.WHITE;textSize=22f;typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD)}
  val subPaint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(205,238,222);textSize=9f}
  val wrapped=mutableListOf<String>()
  content.lines().forEach{line->
   if(line.isBlank()){wrapped.add("");return@forEach}
   val paint=if(line==line.uppercase()&&line.length<42)boldPaint else bodyPaint
   var current=""
   line.split(Regex("\\s+")).forEach{word->
    val candidate=if(current.isEmpty())word else "$current $word"
    if(paint.measureText(candidate)>485f&&current.isNotEmpty()){wrapped.add(current);current=word}else current=candidate
   }
   if(current.isNotEmpty())wrapped.add(current)
  }
  wrapped.chunked(35).forEachIndexed{index,lines->
   val page=document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(width,height,index+1).create())
   val canvas=page.canvas
   if(index==0){
    val header=android.graphics.Paint().apply{color=android.graphics.Color.rgb(8,45,35)}
    canvas.drawRect(0f,0f,width.toFloat(),116f,header)
    canvas.drawText("FOOTBALL PLAYER",36f,39f,titlePaint)
    canvas.drawText("PERFIL DEPORTIVO · CURRÍCULUM DE FUTBOLISTA",37f,61f,subPaint)
    val accent=android.graphics.Paint().apply{color=android.graphics.Color.rgb(40,220,125)}
    canvas.drawRect(36f,82f,110f,86f,accent)
   }else{
    val header=android.graphics.Paint().apply{color=android.graphics.Color.rgb(8,45,35)}
    canvas.drawRect(0f,0f,width.toFloat(),48f,header)
    canvas.drawText("FOOTBALL PLAYER · CV FUTBOLÍSTICO",36f,30f,subPaint)
   }
   var y=if(index==0)145f else 78f
   lines.forEach{line->
    if(line.isBlank()){y+=9f}
    else{
     val paint=if(line==line.uppercase()&&line.length<42)boldPaint else bodyPaint
     canvas.drawText(line,42f,y,paint)
     y+=18f
    }
   }
   val footer=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.GRAY;textSize=8f}
   canvas.drawText("Documento generado desde FOOTBALL PLAYER",36f,815f,footer)
   canvas.drawText("Página ${index+1}",510f,815f,footer)
   document.finishPage(page)
  }
  val output=context.contentResolver.openOutputStream(uri)?:error("No se pudo abrir el archivo PDF")
  output.use{document.writeTo(it)}
 }finally{document.close()}
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher),
            contentDescription = "Logo FUTBOL PRO",
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
        )
        Spacer(Modifier.width(7.dp))
        Column(Modifier.widthIn(max = 158.dp)) {
            Text("FOOTBALL PLAYER", color = White, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp, maxLines = 1)
            Text("YOUR GAME. YOUR EVOLUTION.", color = Muted, fontSize = 7.sp, letterSpacing = .5.sp, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(CircleShape).background(CardAlt).padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Lime))
            Spacer(Modifier.width(5.dp)); Text("PRO MODE", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PremiumTrainingArtwork() {
    Image(
        painter = painterResource(id = R.drawable.art_home),
        contentDescription = "FUTBOL PRO: entrenamiento en el estadio",
        modifier = Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(25.dp)),
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun HomePage(name: String, position: String, level: String, water: Int, sessions: Int,
    done: Boolean, train: () -> Unit, addWater: () -> Unit, nutrition: () -> Unit, habits: () -> Unit,
    progress: () -> Unit, coach: () -> Unit, profile: () -> Unit, library: () -> Unit, pro: () -> Unit) {
    Eyebrow("TU CENTRO DE RENDIMIENTO")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text("¡Hola, " + name.ifBlank { "Jugador" } + "!", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
            Text("$position  ·  Nivel $level", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("¿Listo para dar el siguiente paso?", color = Muted, fontSize = 10.sp)
        }
        Surface(color = CardAlt, shape = CircleShape) {
            Icon(Icons.Filled.EmojiEvents, null, tint = Orange, modifier = Modifier.padding(10.dp).size(21.dp))
        }
    }
    Spacer(Modifier.height(15.dp))
    Card(shape = RoundedCornerShape(25.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF071C19))) {
        Box {
            PremiumTrainingArtwork()
            Column(Modifier.fillMaxWidth().height(250.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xC9081119)))).padding(17.dp)) {
                Surface(color = Color(0x3335D39A), shape = RoundedCornerShape(30.dp)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bolt, null, tint = Color(0xFF8EF0C7), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("TU CAMINO AL SIGUIENTE NIVEL", color = Color(0xFFB9FFE2), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(if (done) "MISIÓN COMPLETADA" else "HOY SE ENTRENA", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (done) "Buen trabajo. Dale prioridad a la recuperación." else "Cada sesión cuenta. Trabaja con intención.", color = Color(0xFFD2E4DF), fontSize = 10.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TÉCNICA", "VELOCIDAD", "CONTROL").forEach { tag ->
                        Surface(color = Color(0x3326D995), shape = RoundedCornerShape(30.dp)) {
                            Text(tag, color = Color(0xFFB9FFE2), fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = CardBg)) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("MISIÓN DE HOY", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(if (done) "¡Objetivo cumplido!" else "Tu siguiente nivel empieza hoy", color = White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (done) "Ya registraste tu sesión. Recupera energía." else "Completa tu sesión y suma progreso.", color = Muted, fontSize = 10.sp)
                }
                Icon(Icons.Filled.EmojiEvents, null, tint = Orange, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = train, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color(0xFF06251B))) {
                Icon(Icons.Filled.SportsSoccer, null)
                Spacer(Modifier.width(8.dp))
                Text(if (done) "Revisar entrenamiento" else "Comenzar entrenamiento", fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Section("TU RENDIMIENTO", "Un vistazo rápido a tu actividad")
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Metric("SESIONES", sessions.toString(), "entrenamientos", Icons.Filled.EmojiEvents, Modifier.weight(1f))
        Metric("AGUA", water.toString(), "vasos registrados", Icons.Filled.WaterDrop, Modifier.weight(1f))
    }
    Spacer(Modifier.height(15.dp))
    Section("ACCESO RÁPIDO", "Todo lo que necesitas para mejorar")
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Quick("Mi progreso", "Gráficas y estadísticas", Icons.AutoMirrored.Filled.TrendingUp, Blue, progress, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Quick("Biblioteca", "Ejercicios y recursos", Icons.Filled.Explore, Orange, library, Modifier.weight(1f))
        Quick("Retos", "Desafíos y objetivos", Icons.Filled.EmojiEvents, Lime, pro, Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF102B27))) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Color(0x3335D39A), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.TrackChanges, null, tint = Color(0xFF8EF0C7), modifier = Modifier.padding(11.dp).size(24.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("ENFOQUE PARA TU POSICIÓN", color = Color(0xFF8EF0C7), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                Text(focus(position), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(drill(position), color = Color(0xFFD0E6DE), fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Section("CUIDA TU RENDIMIENTO", "Los buenos hábitos también se entrenan")
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Blue.copy(alpha = .13f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.WaterDrop, null, tint = Blue, modifier = Modifier.padding(10.dp).size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("HIDRATACIÓN", color = Lime, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                Text("$water vasos registrados hoy", color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Bebe agua regularmente durante el día.", color = Muted, fontSize = 9.sp)
            }
            FilledTonalButton(onClick = addWater, colors = ButtonDefaults.filledTonalButtonColors(containerColor = CardAlt, contentColor = Blue)) {
                Icon(Icons.Filled.Add, null); Text("Añadir")
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Quick("Nutrición", "Ideas para tus comidas", Icons.Filled.Restaurant, Blue, nutrition, Modifier.weight(1f))
        Quick("Hábitos", "Agua y recuperación", Icons.Filled.Favorite, Lime, habits, Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Card(Modifier.fillMaxWidth().clickable(onClick = profile), shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Person, null, tint = Lime)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("MI PERFIL DE JUGADOR", color = White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Actualiza tu posición, nivel y objetivos.", color = Muted, fontSize = 9.sp)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = Muted)
        }
    }
    Spacer(Modifier.height(8.dp))
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Favorite, null, tint = Orange)
            Spacer(Modifier.width(8.dp))
            Text("RECUERDA", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(5.dp))
        Text("Calienta antes de entrenar, escucha a tu cuerpo y respeta el descanso. La constancia se construye paso a paso.", color = White, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun TrainingPage(position: String, level: String, done: Boolean, prefs: android.content.SharedPreferences, complete: () -> Unit, onSaveRoutine: (String, String, Set<String>, String) -> Boolean, onOpenRoutines: () -> Unit) {
    val goal = prefs.getString("primary_goal", prefs.getString("goal", "Mejorar mi fútbol") ?: "Mejorar mi fútbol") ?: "Mejorar mi fútbol"
    Image(
        painter = painterResource(id = R.drawable.art_training),
        contentDescription = "Entrenamiento de fútbol FUTBOL PRO",
        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(20.dp)),
        contentScale = ContentScale.Crop
    )
    Spacer(Modifier.height(12.dp))
    var sessionDay by remember { mutableStateOf(todayKey()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            sessionDay = todayKey()
        }
    }
    var sessionNote by remember(sessionDay) { mutableStateOf(prefs.getString("session_note_$sessionDay", "") ?: "") }
    var sessionEffort by remember(sessionDay) { mutableFloatStateOf(prefs.getFloat("session_effort_$sessionDay", 5f)) }
    var noteSaved by remember(sessionDay) { mutableStateOf(false) }
    var recoveryMarked by remember(sessionDay) { mutableStateOf(prefs.getBoolean("recovery_marked_$sessionDay", false)) }
    var deleteDiaryDate by remember { mutableStateOf<String?>(null) }
    var editingDiaryDate by remember { mutableStateOf<String?>(null) }
    var historyRefresh by remember { mutableIntStateOf(0) }
    val weeklyScope = rememberCoroutineScope()
    val shareContext = LocalContext.current
    val savedRestDuration = prefs.getInt("rest_duration_seconds", 60).coerceIn(15, 300)
    var restSecondsLeft by remember { mutableIntStateOf(savedRestDuration) }
    var restDuration by remember { mutableIntStateOf(savedRestDuration) }
    var restRunning by remember { mutableStateOf(false) }
    val restTone = remember { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }
    val restHaptics = LocalHapticFeedback.current
    DisposableEffect(Unit) {
        onDispose { restTone.release() }
    }
    LaunchedEffect(restRunning, restSecondsLeft) {
        if (restRunning && restSecondsLeft > 0) {
            delay(1000)
            restSecondsLeft -= 1
        } else if (restSecondsLeft == 0) {
            restRunning = false
            if (prefs.getBoolean("rest_sound_enabled", true)) {
                restTone.startTone(ToneGenerator.TONE_PROP_BEEP, 700)
            }
            if (prefs.getBoolean("rest_vibration_enabled", true)) {
                restHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
    var trainingPlace by remember { mutableStateOf(prefs.getString("training_builder_place", "") ?: "") }
    var otherPlace by remember { mutableStateOf(prefs.getString("training_builder_other_place", "") ?: "") }
    var selectedFocus by remember { mutableStateOf(prefs.getString("training_builder_focus", "")?.split("|")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()) }
    var routineDuration by remember { mutableStateOf(prefs.getString("training_builder_duration", "45 minutos") ?: "45 minutos") }
    var routineBusy by remember { mutableStateOf(false) }
    var routineError by remember { mutableStateOf("") }
    val trainingPlaces = listOf("En el campo", "En el gimnasio", "En casa", "Otro lugar")
    val trainingFocus = listOf("Resistencia", "Potencia", "Velocidad", "Técnica y control de balón", "Definición y remates", "Pases y visión de juego", "Regate", "Defensa", "Agilidad y coordinación", "Fuerza y musculación", "Recuperación y movilidad")
    val actualPlace = if (trainingPlace == "Otro lugar") otherPlace.trim() else trainingPlace
    Eyebrow("CREA TU ENTRENAMIENTO")
    Text("¿Dónde entrenaremos hoy?", color = White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
    Text("Elige el lugar y después selecciona todos los objetivos que quieras trabajar.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
    Spacer(Modifier.height(10.dp))
    Panel {
        trainingPlaces.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { place ->
                    FilterChip(
                        selected = trainingPlace == place,
                        onClick = { trainingPlace = place; prefs.edit().putString("training_builder_place", place).apply() },
                        label = { Text(place, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        leadingIcon = {
                            Icon(when (place) {
                                "En el campo" -> Icons.Filled.SportsSoccer
                                "En el gimnasio" -> Icons.Filled.FitnessCenter
                                "En casa" -> Icons.Filled.Home
                                else -> Icons.Filled.AddLocationAlt
                            }, null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lime, selectedLabelColor = Bg, selectedLeadingIconColor = Bg)
                    )
                }
            }
        }
        if (trainingPlace == "Otro lugar") {
            OutlinedTextField(otherPlace, { otherPlace = it; prefs.edit().putString("training_builder_other_place", it).apply() },
                modifier = Modifier.fillMaxWidth(), label = { Text("¿Dónde entrenarás?") },
                placeholder = { Text("Ej.: parque, pista, playa...") }, singleLine = true)
        }
    }
    Spacer(Modifier.height(10.dp))
    if (trainingPlace.isNotBlank()) {
    Panel {
        Text("¿QUÉ QUIERES ENTRENAR HOY?", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("Puedes escoger varias opciones.", color = Muted, fontSize = 10.sp)
        Spacer(Modifier.height(8.dp))
        trainingFocus.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { focus ->
                    FilterChip(
                        selected = focus in selectedFocus,
                        onClick = {
                            val nextFocus = if (focus in selectedFocus) selectedFocus - focus else selectedFocus + focus
                            selectedFocus = nextFocus
                            prefs.edit().putString("training_builder_focus", nextFocus.joinToString("|")).apply()
                        },
                        label = { Text(focus, fontSize = 9.sp) }, modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lime, selectedLabelColor = Bg)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("¿Cuánto tiempo tienes?", color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("30 minutos", "45 minutos", "60 minutos").forEach { duration ->
                FilterChip(selected = routineDuration == duration,
                    onClick = { routineDuration = duration; prefs.edit().putString("training_builder_duration", duration).apply() },
                    label = { Text(duration, fontSize = 9.sp) }, modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lime, selectedLabelColor = Bg))
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            weeklyScope.launch {
                routineBusy = true
                routineError = ""
                try {
                    val equipment = prefs.getString("equipment", prefs.getString("training_equipment", "material disponible no especificado")) ?: "material disponible no especificado"
                    val prompt = """
                        Crea UNA rutina de fútbol personalizada para hoy; no uses rutinas aleatorias ni genéricas.
                        Lugar elegido: $actualPlace.
                        Objetivos elegidos: ${selectedFocus.joinToString(", ")}.
                        Duración: $routineDuration.
                        Posición: $position. Nivel: $level. Objetivo principal: $goal.
                        Material disponible: $equipment.
                        Adapta los ejercicios al lugar y al material; en casa o sin material, usa ejercicios seguros sin equipamiento.
                        Incluye calentamiento, ejercicios concretos con series/repeticiones o tiempo, descansos y vuelta a la calma.
                        Ajusta la carga al nivel, evita sobreentrenamiento e incluye alternativa si falta espacio.
                        Devuelve un título y una lista clara de ejercicios, cada ejercicio en una línea iniciada por "- ".
                    """.trimIndent()
                    val result = SupabaseRest.askCoach(prefs, prompt)
                    if (!onSaveRoutine(result.answer, actualPlace, selectedFocus, routineDuration)) {
                        throw IllegalStateException("La IA respondió, pero no pude identificar ejercicios para guardar. Inténtalo otra vez.")
                    }
                    onOpenRoutines()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    routineError = e.message ?: "No se pudo crear la rutina. Comprueba tu conexión."
                } finally { routineBusy = false }
            }
        }, enabled = !routineBusy && trainingPlace.isNotBlank() &&
            (trainingPlace != "Otro lugar" || otherPlace.isNotBlank()) && selectedFocus.isNotEmpty() &&
            !prefs.getString("sb_access_token_enc", null).isNullOrBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg)) {
            if (routineBusy) CircularProgressIndicator(Modifier.size(18.dp), color = Bg, strokeWidth = 2.dp)
            else Icon(Icons.Filled.AutoAwesome, null)
            Spacer(Modifier.width(7.dp))
            Text(if (routineBusy) "Creando tu rutina..." else "Crear mi rutina personalizada", fontWeight = FontWeight.Bold)
        }
        if (routineError.isNotBlank()) Text(routineError, color = Orange, fontSize = 10.sp)
        if (prefs.getString("sb_access_token_enc", null).isNullOrBlank()) Text("Inicia sesión para crear tu rutina personalizada con IA.", color = Orange, fontSize = 10.sp)
        Text("La rutina se genera según el lugar y los objetivos que selecciones.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
    }
    }

    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TEMPORIZADOR DE DESCANSO", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("Recupérate entre series", color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Filled.Timer, null, tint = Lime, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { restSecondsLeft.toFloat() / restDuration.toFloat() },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 7.dp,
                    color = Lime,
                    trackColor = CardAlt
                )
                Text("%02d:%02d".format(restSecondsLeft / 60, restSecondsLeft % 60),
                    color = White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(30, 60, 90, 120).forEach { seconds ->
                FilterChip(
                    selected = restDuration == seconds,
                    onClick = {
                        restDuration = seconds
                        restSecondsLeft = seconds
                        restRunning = false
                        prefs.edit().putInt("rest_duration_seconds", seconds).apply()
                    },
                    label = { Text("${seconds}s", fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lime, selectedLabelColor = Bg)
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    restDuration = (restDuration - 15).coerceAtLeast(15)
                    restSecondsLeft = restDuration
                    restRunning = false
                    prefs.edit().putInt("rest_duration_seconds", restDuration).apply()
                },
                enabled = restDuration > 15
            ) { Icon(Icons.Filled.Remove, null); Spacer(Modifier.width(4.dp)); Text("15 s") }
            Spacer(Modifier.width(12.dp))
            Text("Ajuste personalizado: ${restDuration}s", color = Muted, fontSize = 10.sp)
            Spacer(Modifier.width(12.dp))
            OutlinedButton(
                onClick = {
                    restDuration = (restDuration + 15).coerceAtMost(300)
                    restSecondsLeft = restDuration
                    restRunning = false
                    prefs.edit().putInt("rest_duration_seconds", restDuration).apply()
                },
                enabled = restDuration < 300
            ) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text("15 s") }
        }
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (restSecondsLeft <= 0) restSecondsLeft = restDuration
                restRunning = !restRunning
            }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg)) {
                Icon(if (restRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, null)
                Spacer(Modifier.width(5.dp))
                Text(if (restRunning) "Pausar" else if (restSecondsLeft == 0) "Repetir" else "Iniciar")
            }
            OutlinedButton(onClick = {
                restRunning = false
                restSecondsLeft = restDuration
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Refresh, null)
                Spacer(Modifier.width(5.dp))
                Text("Reiniciar")
            }
        }
        Text("Elige 30, 60, 90 o 120 segundos. Ajusta el descanso según el ejercicio y cómo te sientas.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        if (restSecondsLeft == 0) Text("¡Descanso terminado! Continúa cuando estés listo.", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
    // Las rutinas se crean desde el selector de lugar y objetivos de esta pantalla.
    Spacer(Modifier.height(12.dp))

    Panel {
        Text(if (editingDiaryDate != null) "EDITANDO REGISTRO: $editingDiaryDate" else "DIARIO DE ENTRENAMIENTO", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Text("Anota qué te salió bien, qué quieres mejorar y cómo te sentiste hoy.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = sessionNote,
            onValueChange = { sessionNote = it; noteSaved = false },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5,
            label = { Text("Notas de esta sesión") },
            placeholder = { Text("Ej.: Mejoré los pases con la izquierda...") }
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ESFUERZO PERCIBIDO", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${sessionEffort.toInt()} / 10", color = Lime, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
        Slider(value = sessionEffort, onValueChange = { sessionEffort = it; noteSaved = false },
            valueRange = 1f..10f, steps = 8,
            colors = SliderDefaults.colors(thumbColor = Lime, activeTrackColor = Lime))
        Text("1 = muy suave · 10 = esfuerzo máximo. Si notas dolor o mareo, detente; no intentes alcanzar una puntuación alta.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        Button(onClick = {
            val targetDate = editingDiaryDate ?: sessionDay
            prefs.edit()
                .putString("session_note_$targetDate", sessionNote.trim())
                .putFloat("session_effort_$targetDate", sessionEffort)
                .apply()
            editingDiaryDate = null
            if (targetDate == sessionDay) {
                noteSaved = true
            } else {
                sessionNote = prefs.getString("session_note_$sessionDay", "").orEmpty()
                sessionEffort = prefs.getFloat("session_effort_$sessionDay", 5f)
                noteSaved = false
            }
            historyRefresh++
            weeklyScope.launch {
                val sync = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
                if (sync.isFailure) android.widget.Toast.makeText(
                    shareContext,
                    "El diario quedó guardado en este teléfono, pero no se pudo sincronizar.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg)) {
            Icon(Icons.Filled.Save, null); Spacer(Modifier.width(6.dp)); Text(if (editingDiaryDate != null) "Guardar cambios" else "Guardar mi diario")
        }
        if (editingDiaryDate != null) {
            TextButton(onClick = {
                editingDiaryDate = null
                sessionNote = prefs.getString("session_note_${sessionDay}", "").orEmpty()
                sessionEffort = prefs.getFloat("session_effort_${sessionDay}", 5f)
                noteSaved = false
            }) { Text("Cancelar edición", color = Muted) }
        }
        if (noteSaved) Text("Diario guardado en este teléfono.", color = Lime, fontSize = 10.sp)
    }
    val diaryDays = remember(sessionNote, sessionEffort, noteSaved, historyRefresh) {
        prefs.all.keys
            .filter { it.startsWith("session_note_") }
            .map { it.removePrefix("session_note_") }
            .filter { prefs.getString("session_note_$it", "").orEmpty().isNotBlank() || prefs.contains("session_effort_$it") }
            .distinct()
            .sortedDescending()
            .take(7)
    }
    Panel {
        Text("HISTORIAL DE ENTRENAMIENTOS", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Text("Tus últimas sesiones guardadas aparecen aquí.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        if (diaryDays.isEmpty()) {
            Text("Todavía no tienes sesiones guardadas. Escribe tu primera nota y pulsa Guardar mi diario.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        } else {
            val effortValues = diaryDays.map { prefs.getFloat("session_effort_$it", 5f) }
            val averageEffort = effortValues.average().toFloat()
            val effortAdvice = when {
                averageEffort >= 8f -> "Tu esfuerzo reciente ha sido alto. Prioriza recuperación, sueño y una sesión suave antes de volver a exigir mucho al cuerpo."
                averageEffort >= 6f -> "Has tenido un esfuerzo moderado-alto. Alterna sesiones exigentes con días suaves y escucha cómo te sientes."
                else -> "Tu esfuerzo registrado ha sido suave o moderado. Aumenta la carga poco a poco, sin entrenar con dolor ni buscar agotarte."
            }
            Surface(color = CardAlt, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("PROMEDIO DE ESFUERZO", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.US, "%.1f / 10", averageEffort), color = Lime, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("${diaryDays.size} registros", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(7.dp))
                    diaryDays.forEach { date ->
                        val effort = prefs.getFloat("session_effort_$date", 5f)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(date.takeLast(5), color = Muted, fontSize = 9.sp, modifier = Modifier.width(42.dp))
                            LinearProgressIndicator(progress = { effort / 10f }, modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                                color = if (effort >= 8f) Orange else Lime, trackColor = Bg)
                            Text("${effort.toInt()}/10", color = White, fontSize = 9.sp, modifier = Modifier.width(35.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                        Spacer(Modifier.height(5.dp))
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(effortAdvice, color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
                }
            }
            OutlinedButton(
                onClick = {
                    val report = buildString {
                        appendLine("FUTBOL PRO · RESUMEN DE ENTRENAMIENTOS")
                        appendLine("Registros incluidos: ${diaryDays.size}")
                        appendLine("Esfuerzo promedio: ${String.format(Locale.US, "%.1f", averageEffort)}/10")
                        appendLine()
                        diaryDays.forEach { date ->
                            appendLine(date + " · Esfuerzo " + prefs.getFloat("session_effort_$date", 5f).toInt() + "/10")
                            val note = prefs.getString("session_note_$date", "").orEmpty()
                            appendLine(if (note.isBlank()) "Sin notas." else note)
                            appendLine()
                        }
                        appendLine("Resumen creado desde FUTBOL PRO.")
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Mi progreso en FUTBOL PRO")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    shareContext.startActivity(Intent.createChooser(sendIntent, "Compartir resumen"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Share, null, tint = Lime)
                Spacer(Modifier.width(7.dp))
                Text("Compartir resumen de entrenamientos", color = Lime)
            }
            if (averageEffort >= 8f) {
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SelfImprovement, null, tint = Orange, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text("RECUPERACIÓN PRIORITARIA", color = Orange, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            Text("Tus registros muestran esfuerzo alto. Considera una jornada suave o descanso, hidrátate y duerme bien.", color = White, fontSize = 11.sp, lineHeight = 16.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            recoveryMarked = !recoveryMarked
                            prefs.edit().putBoolean("recovery_marked_${sessionDay}", recoveryMarked).apply()
                            weeklyScope.launch {
                                val sync = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
                                if (sync.isFailure) android.widget.Toast.makeText(
                                    shareContext,
                                    "El día de recuperación quedó guardado en este teléfono, pero no se pudo sincronizar.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(if (recoveryMarked) Icons.Filled.CheckCircle else Icons.Filled.EventAvailable, null, tint = Lime)
                        Spacer(Modifier.width(6.dp))
                        Text(if (recoveryMarked) "Recuperación de hoy registrada" else "Registrar hoy como día de recuperación", color = Lime)
                    }
                }
            }
            diaryDays.forEach { date ->
                Surface(color = CardAlt, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp)) {
                    Column(Modifier.padding(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(date, color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Text("Esfuerzo ${prefs.getFloat("session_effort_$date", 5f).toInt()}/10", color = White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = {
                                editingDiaryDate = date
                                sessionNote = prefs.getString("session_note_$date", "").orEmpty()
                                sessionEffort = prefs.getFloat("session_effort_$date", 5f)
                                noteSaved = false
                            }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.Edit, "Editar registro", tint = Lime, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteDiaryDate = date }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.DeleteOutline, "Eliminar registro", tint = Orange, modifier = Modifier.size(18.dp))
                            }
                        }
                        val savedNote = prefs.getString("session_note_$date", "").orEmpty()
                        if (savedNote.isNotBlank()) {
                            Spacer(Modifier.height(5.dp))
                            Text(savedNote, color = White, fontSize = 11.sp, lineHeight = 16.sp)
                        } else {
                            Text("Sin notas escritas.", color = Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
    if (deleteDiaryDate != null) {
        AlertDialog(
            onDismissRequest = { deleteDiaryDate = null },
            containerColor = CardBg,
            title = { Text("Eliminar registro", color = White, fontWeight = FontWeight.Bold) },
            text = { Text("¿Quieres borrar la nota y el esfuerzo guardados de este día? Esta acción no se puede deshacer.", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    val date = deleteDiaryDate
                    if (date != null) {
                        prefs.edit().remove("session_note_$date").remove("session_effort_$date").apply()
                        weeklyScope.launch {
                            val sync = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
                            if (sync.isFailure) android.widget.Toast.makeText(
                                shareContext,
                                "El cambio quedó guardado en este teléfono, pero no se pudo sincronizar.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                        if (date == todayKey()) {
                            sessionNote = ""
                            sessionEffort = 5f
                            noteSaved = false
                        }
                        historyRefresh++
                    }
                    deleteDiaryDate = null
                }) { Text("Eliminar", color = Orange) }
            },
            dismissButton = {
                TextButton(onClick = { deleteDiaryDate = null }) { Text("Cancelar", color = Lime) }
            }
        )
    }
    Panel {
        Text("ENTRENA CON SEGURIDAD", color = Orange, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Text("Ten agua cerca, usa un espacio seguro y adapta las repeticiones a tu nivel. No entrenes con dolor; detente si aparece mareo o malestar.", color = White, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun ProgressPage(sessions: Int, water: Int, prefs: android.content.SharedPreferences) {
    val weeklyScope = rememberCoroutineScope()
    val context = LocalContext.current
    var todayDateKey by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            todayDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }
    val recordedDates = remember(prefs.getString("workout_dates", "")) {
        prefs.getString("workout_dates", "")?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }
    val week = remember(recordedDates, todayDateKey) {
        (6 downTo 0).map { offset ->
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -offset)
            val key = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
            val label = SimpleDateFormat("EE", Locale("es")).format(calendar.time).take(1).uppercase(Locale("es"))
            Triple(key, label, if (recordedDates.contains(key)) 1 else 0)
        }
    }
    val weekCount = week.sumOf { it.third }
    var goal by remember { mutableIntStateOf(prefs.getInt("goal_weekly_sessions", prefs.getInt("weekly_training_goal", 4)).coerceIn(1, 7)) }
    val completion = (weekCount.toFloat() / goal).coerceIn(0f, 1f)
    val streak = remember(recordedDates, todayDateKey) {
        var count = 0
        val calendar = Calendar.getInstance()
        // Si hoy aún no se ha entrenado, conserva la racha iniciada ayer.
        if (!recordedDates.contains(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time))) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (count < 365) {
            val key = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
            if (recordedDates.contains(key)) count++ else break
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        count
    }

    Eyebrow("TU EVOLUCIÓN")
    Text("Progreso", color = White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
    Text("Datos registrados de tus entrenamientos.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(14.dp))
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF10382F))) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF174C3D), Color(0xFF101E2B)))).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("TU OBJETIVO DE ESTA SEMANA", color = Color(0xFF9DECCB), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("$weekCount de $goal días", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (weekCount >= goal) "¡Meta semanal conseguida!" else "Sigue avanzando a tu propio ritmo.", color = Color(0xFFD0E8DF), fontSize = 10.sp)
                }
                Box(Modifier.size(70.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(Color.White.copy(alpha = .18f), -90f, 360f, false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 7.dp.toPx()))
                        drawArc(Color(0xFF55E6AD), -90f, 360f * completion, false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 7.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                    Text("${(completion * 100).toInt()}%", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF12372F))) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TU CONSTANCIA", color = Color(0xFF9DECCB), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text(if (streak == 1) "¡Un día activo!" else "$streak días activos", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (streak == 0) "Completa una sesión para iniciar tu racha." else "Sigue sumando buenos entrenamientos.", color = Color(0xFFD0E8DF), fontSize = 10.sp)
            }
            Surface(color = Color(0xFF1D5948), shape = CircleShape) {
                Icon(Icons.Filled.LocalFireDepartment, null, tint = Color(0xFFFFC16B), modifier = Modifier.padding(13.dp).size(31.dp))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Metric("DÍAS ENTRENADOS", sessions.toString(), "registrados en este teléfono", Icons.Filled.EmojiEvents, Modifier.weight(1f))
        Metric("VASOS HOY", water.toString(), "registro actual", Icons.Filled.WaterDrop, Modifier.weight(1f))
    }
    Spacer(Modifier.height(18.dp))
    Section("TU ACTIVIDAD SEMANAL", "$weekCount de $goal días objetivo")
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("OBJETIVO SEMANAL", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("Ajusta tu meta", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = {
                val next = (goal - 1).coerceAtLeast(1)
                goal = next
                prefs.edit().putInt("goal_weekly_sessions", next).putInt("weekly_training_goal", next).apply()
                weeklyScope.launch {
                    val sync = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
                    if (sync.isFailure) android.widget.Toast.makeText(
                        context,
                        "La meta semanal quedó guardada en este teléfono, pero no se pudo sincronizar. Revisa tu conexión.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }, enabled = goal > 1) { Icon(Icons.Filled.RemoveCircleOutline, null, tint = Muted) }
            Text("$goal", color = Lime, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            IconButton(onClick = {
                val next = (goal + 1).coerceAtMost(7)
                goal = next
                prefs.edit().putInt("goal_weekly_sessions", next).putInt("weekly_training_goal", next).apply()
                weeklyScope.launch {
                    val sync = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
                    if (sync.isFailure) android.widget.Toast.makeText(
                        context,
                        "La meta semanal quedó guardada en este teléfono, pero no se pudo sincronizar. Revisa tu conexión.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }, enabled = goal < 7) { Icon(Icons.Filled.AddCircle, null, tint = Lime) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("OBJETIVO", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${(completion * 100).toInt()}%", color = Lime, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { completion }, modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape), color = Lime, trackColor = CardAlt)
        Spacer(Modifier.height(12.dp))
        Canvas(Modifier.fillMaxWidth().height(126.dp)) {
            val slot = size.width / 7f
            val maxHeight = size.height * .78f
            // Líneas guía suaves para que el gráfico sea más fácil de leer.
            for (line in 1..3) {
                val y = size.height - (size.height * .20f * line)
                drawLine(color = Muted.copy(alpha = .18f), start = androidx.compose.ui.geometry.Offset(0f, y), end = androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            week.forEachIndexed { index, item ->
                val barWidth = slot * .44f
                val barHeight = if (item.third > 0) maxHeight else 8.dp.toPx()
                val left = slot * index + (slot - barWidth) / 2f
                val top = size.height - barHeight
                drawRoundRect(
                    color = if (item.third > 0) Lime else CardAlt,
                    topLeft = androidx.compose.ui.geometry.Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
                )
                if (item.third > 0) {
                    drawCircle(color = Lime.copy(alpha = .22f), radius = barWidth * .9f,
                        center = androidx.compose.ui.geometry.Offset(left + barWidth / 2f, top))
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
            Surface(color=Lime,shape=CircleShape,modifier=Modifier.size(7.dp)) {}
            Spacer(Modifier.width(5.dp))
            Text("Día entrenado",color=Muted,fontSize=9.sp)
            Spacer(Modifier.width(14.dp))
            Surface(color=CardAlt,shape=CircleShape,modifier=Modifier.size(7.dp)) {}
            Spacer(Modifier.width(5.dp))
            Text("Día sin sesión",color=Muted,fontSize=9.sp)
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            week.forEach { item ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(23.dp).clip(CircleShape)
                        .background(if (item.third > 0) Lime.copy(alpha = .16f) else CardAlt),
                        contentAlignment = Alignment.Center) {
                        if (item.third > 0) Icon(Icons.Filled.Check, null, tint = Lime, modifier = Modifier.size(13.dp))
                        else Text("·", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(item.second, color = if (item.third > 0) Lime else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(modifier = Modifier.weight(1f), color = Color(0xFF12372F), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text("DÍAS ACTIVOS", color = Color(0xFF9DECCB), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("$weekCount", color = White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Surface(modifier = Modifier.weight(1f), color = CardAlt, shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text("DÍAS POR COMPLETAR", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("${(goal - weekCount).coerceAtLeast(0)}", color = Lime, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(if (weekCount == 0) "Aún no hay sesiones registradas esta semana. Completa un entrenamiento para comenzar tu gráfico." else "Cada marca verde representa un día en el que completaste una sesión. ¡La constancia cuenta!", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
    }
    Section("TUS INSIGNIAS", "Reconoce cada paso que das")
    val achievements = listOf(
        Triple("Primer entrenamiento", "Completa tu primer día de entrenamiento.", sessions >= 1),
        Triple("Constancia", "Entrena 3 días seguidos.", streak >= 3),
        Triple("Semana PRO", "Alcanza tu objetivo semanal.", weekCount >= goal),
        Triple("Jugador disciplinado", "Entrena 5 días en una semana.", weekCount >= 5)
    )
    achievements.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            pair.forEach { achievement ->
                Card(Modifier.weight(1f), shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = if (achievement.third) Color(0xFF12372F) else CardBg)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            when (achievement.first) {
                                "Constancia" -> Icons.Filled.LocalFireDepartment
                                "Semana PRO" -> Icons.Filled.Flag
                                "Jugador disciplinado" -> Icons.Filled.MilitaryTech
                                else -> Icons.Filled.EmojiEvents
                            },
                            null, tint = if (achievement.third) Lime else Muted, modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(7.dp))
                        Text(achievement.first, color = if (achievement.third) Lime else White,
                            fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(achievement.second, color = Muted, fontSize = 9.sp, lineHeight = 13.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(if (achievement.third) "DESBLOQUEADA" else "POR CONSEGUIR",
                            color = if (achievement.third) Lime else Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Section("ÁREAS PARA SEGUIR MEJORANDO", "Construye una base equilibrada")
    listOf("Técnica" to "Control, pase y primer toque", "Físico" to "Velocidad, fuerza y resistencia", "Recuperación" to "Sueño, descanso e hidratación").forEachIndexed { i, pair ->
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("0" + (i + 1), color = Lime, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(12.dp))
                Column { Text(pair.first, color = White, fontWeight = FontWeight.Bold); Text(pair.second, color = Muted, fontSize = 11.sp) }
            }
        }
    }
    Text("Nota: las sesiones anteriores a esta actualización cuentan en el total, pero no aparecen en el gráfico porque no tenían fecha guardada.", color = Muted, fontSize = 9.sp, lineHeight = 14.sp)
}
@Composable
internal fun CoachRobotAvatar(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val glow = Color(0xFF35D39A)
        drawCircle(glow.copy(alpha=.13f), size.minDimension*.49f, androidx.compose.ui.geometry.Offset(cx,cy))
        drawLine(glow, androidx.compose.ui.geometry.Offset(cx,cy-size.height*.36f),
            androidx.compose.ui.geometry.Offset(cx,cy-size.height*.44f), size.minDimension*.035f)
        drawCircle(Color(0xFFB8F5D9), size.minDimension*.045f,
            androidx.compose.ui.geometry.Offset(cx,cy-size.height*.45f))
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFFDAF8EF),Color(0xFF6D9D91),Color(0xFF203D3C))),
            androidx.compose.ui.geometry.Offset(cx-size.width*.34f,cy-size.height*.27f),
            androidx.compose.ui.geometry.Size(size.width*.68f,size.height*.49f),
            androidx.compose.ui.geometry.CornerRadius(size.minDimension*.18f))
        drawRoundRect(Color(0xFF071923),
            androidx.compose.ui.geometry.Offset(cx-size.width*.27f,cy-size.height*.17f),
            androidx.compose.ui.geometry.Size(size.width*.54f,size.height*.29f),
            androidx.compose.ui.geometry.CornerRadius(size.minDimension*.12f))
        drawCircle(glow,size.minDimension*.045f,androidx.compose.ui.geometry.Offset(cx-size.width*.12f,cy-size.height*.03f))
        drawCircle(glow,size.minDimension*.045f,androidx.compose.ui.geometry.Offset(cx+size.width*.12f,cy-size.height*.03f))
        drawRoundRect(Color(0xFF9FEFD0),androidx.compose.ui.geometry.Offset(cx-size.width*.13f,cy+size.height*.10f),
            androidx.compose.ui.geometry.Size(size.width*.26f,size.height*.025f),androidx.compose.ui.geometry.CornerRadius(8f))
        drawRoundRect(Color(0xFF6E9C91),androidx.compose.ui.geometry.Offset(cx-size.width*.25f,cy+size.height*.25f),
            androidx.compose.ui.geometry.Size(size.width*.50f,size.height*.20f),androidx.compose.ui.geometry.CornerRadius(size.minDimension*.10f))
    }
}

@Composable
private fun CoachPage(name: String, position: String, level: String, goal: String, prefs: android.content.SharedPreferences) {
    val userKey = prefs.getString("sb_user_id", "local") ?: "local"
    var question by remember(userKey) { mutableStateOf("") }
    var error by remember(userKey) { mutableStateOf("") }
    var aiBusy by remember(userKey) { mutableStateOf(false) }
    var aiRemaining by remember(userKey) { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var weeklyPlan by remember(userKey) { mutableStateOf(prefs.getString("weekly_ai_plan_$userKey", "") ?: "") }
    var weeklyBusy by remember(userKey) { mutableStateOf(false) }
    var weeklyError by remember(userKey) { mutableStateOf("") }
    val chat = remember(userKey) {
        mutableStateListOf<Pair<String, String>>().apply {
            try {
                val saved = JSONArray(prefs.getString("coach_chat_$userKey", "[]") ?: "[]")
                for (i in 0 until saved.length()) {
                    val item = saved.optJSONObject(i) ?: continue
                    val role = item.optString("role")
                    val content = item.optString("content")
                    if ((role == "user" || role == "assistant") && content.isNotBlank()) add(role to content)
                }
            } catch (_: Exception) { }
        }
    }
    LaunchedEffect(userKey) {
        aiRemaining = runSuspendCatching { SupabaseRest.getPlayerAiQuota(prefs) }.getOrDefault(-1)
    }
    fun saveChat() {
        val saved = JSONArray()
        chat.takeLast(40).forEach { (role, content) ->
            saved.put(JSONObject().put("role", role).put("content", content))
        }
        prefs.edit().putString("coach_chat_$userKey", saved.toString()).apply()
    }

    Eyebrow("TU ASISTENTE DE FÚTBOL")
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF102A27))
    ) {
        Box(
            Modifier.fillMaxWidth().background(
                Brush.linearGradient(listOf(Color(0xFF174C3D), Color(0xFF10212D), Color(0xFF101820)))
            ).padding(17.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Surface(color = Color(0xFF1B5948), shape = RoundedCornerShape(30.dp)) {
                        Text("● ASISTENTE DE FÚTBOL", color = Color(0xFFB9FFE2), fontSize = 9.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Text("IA DEL JUGADOR", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Tu compañero para mejorar dentro y fuera del campo.", color = Color(0xFFD1E5E1),
                        fontSize = 11.sp, lineHeight = 16.sp)
                    Text("La IA estará disponible cuando el endpoint seguro y un proveedor autorizado estén configurados en Supabase.", color = Color(0xFFB8D2CA),
                        fontSize = 9.sp, lineHeight = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Wifi, null, tint = Color(0xFF8EF0C7), modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Necesita conexión a internet", color = Color(0xFFB8D2CA), fontSize = 9.sp)
                    }
                }
                Spacer(Modifier.width(5.dp))
                CoachRobotAvatar(Modifier.size(108.dp))
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = CardBg)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Person, null, tint = Lime, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text("TU PERFIL DE JUGADOR", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(name, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Surface(color = CardAlt, shape = RoundedCornerShape(30.dp)) {
                    Text(position, color = White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
                Surface(color = CardAlt, shape = RoundedCornerShape(30.dp)) {
                    Text(level, color = White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            Text("Objetivo: $goal", color = Muted, fontSize = 11.sp)
        }
    }

    Spacer(Modifier.height(10.dp))
    Card(shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = CardAlt)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Bolt, null, tint = Lime, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("TUS PREGUNTAS DE HOY", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Se renuevan cada día", color = Muted, fontSize = 10.sp)
            }
            Text(if (aiRemaining >= 0) "$aiRemaining / 10" else "— / 10",
                color = if (aiRemaining >= 0) Lime else Muted, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }

    Panel {
        Text("PLAN SEMANAL PERSONALIZADO", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Text("Diseña una semana de fútbol adaptada a tu posición, nivel y objetivo. Tu plan quedará guardado para consultarlo aquí.", color = Muted, fontSize = 11.sp)
        if (weeklyPlan.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(weeklyPlan, color = White, fontSize = 12.sp, lineHeight = 18.sp)
        }
        if (weeklyError.isNotBlank()) Text(weeklyError, color = Orange, fontSize = 10.sp)
        Button(
            onClick = {
                scope.launch {
                    weeklyBusy = true
                    weeklyError = ""
                    try {
                        val result = SupabaseRest.askCoach(
                            prefs,
                            "Diseña un plan semanal de fútbol realista y progresivo para mi posición y nivel. Incluye días, objetivo, ejercicios, duración, descanso y adaptación a mi objetivo principal. Evita cargas excesivas y explica cómo ajustar si siento dolor o fatiga."
                        )
                        weeklyPlan = result.answer
                        aiRemaining = result.remaining
                        prefs.edit().putString("weekly_ai_plan_$userKey", result.answer).apply()
                        val syncFailed = try {
                            SupabaseRest.savePlayerProfile(prefs)
                            false
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            true
                        }
                        if (syncFailed) android.widget.Toast.makeText(
                            context,
                            "El plan semanal quedó guardado en este teléfono, pero no se pudo sincronizar.",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        weeklyError = e.message ?: "No se pudo generar el plan. Comprueba tu conexión."
                    } finally {
                        weeklyBusy = false
                    }
                }
            },
            enabled = !weeklyBusy && !aiBusy && aiRemaining != 0 &&
                !prefs.getString("sb_access_token_enc", null).isNullOrBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg)
        ) {
            Icon(Icons.Filled.AutoAwesome, null)
            Spacer(Modifier.width(7.dp))
            Text(if (weeklyBusy) "Creando tu semana..." else if (weeklyPlan.isBlank()) "Crear mi plan semanal" else "Actualizar mi plan semanal")
        }
        if (aiRemaining == 0) {
            Text("Has utilizado tus 10 preguntas de hoy. Vuelve mañana para crear otro plan.", color = Orange, fontSize = 10.sp)
        } else if (prefs.getString("sb_access_token_enc", null).isNullOrBlank()) {
            Text("Inicia sesión para generar el plan semanal.", color = Orange, fontSize = 10.sp)
        }
    }

    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Pregúntale a tu IA", color = White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Text("Escribe tu duda y recibirás una guía personalizada.", color = Muted, fontSize = 11.sp)
        }
        TextButton(onClick = {
            chat.clear()
            saveChat()
            error = ""
        }, enabled = chat.isNotEmpty() && !aiBusy) {
            Text("Borrar chat", color = Orange, fontSize = 10.sp)
        }
    }

    Spacer(Modifier.height(9.dp))
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = CardBg)) {
        Column(Modifier.fillMaxWidth().padding(13.dp)) {
            if (chat.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoachRobotAvatar(Modifier.size(46.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("¡Hola, $name!", color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("¿En qué quieres mejorar hoy?", color = Muted, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Puedo ayudarte con técnica, táctica, velocidad, fuerza, resistencia, nutrición, recuperación y planes de entrenamiento.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
            } else {
                chat.forEach { (role, message) ->
                    val isUser = role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom) {
                        if (!isUser) {
                            CoachRobotAvatar(Modifier.size(34.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Surface(
                            color = if (isUser) Color(0xFF176B55) else CardAlt,
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp,
                                bottomEnd = if (isUser) 4.dp else 16.dp, bottomStart = if (isUser) 16.dp else 4.dp),
                            modifier = Modifier.fillMaxWidth(.86f)
                        ) {
                            Column(Modifier.padding(11.dp)) {
                                Text(if (isUser) "TÚ" else "IA DEL JUGADOR",
                                    color = if (isUser) Color(0xFFC5F5E4) else Lime,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 9.sp)
                                Spacer(Modifier.height(5.dp))
                                Text(message, color = White, fontSize = 12.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                }
            }
            val latestAnswer = chat.lastOrNull()?.takeIf { it.first == "assistant" }?.second
            // La creación y el guardado de rutinas se realizan únicamente en Entrenamiento.
            if (aiBusy) {
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    CoachRobotAvatar(Modifier.size(34.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("La IA está preparando tu respuesta…", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Normalmente tarda unos segundos.", color = Muted, fontSize = 10.sp)
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth(), color = Lime, trackColor = CardAlt)
                    }
                }
            }
            if (error.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(color = Color(0xFF3B2B20), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ErrorOutline, null, tint = Orange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(error, color = Color(0xFFFFD7B0), fontSize = 10.sp, lineHeight = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                label = { Text("Escribe tu pregunta") },
                placeholder = { Text("Ej.: ¿Cómo mejoro mi velocidad con balón?") },
                enabled = !aiBusy && aiRemaining != 0
            )
            Spacer(Modifier.height(8.dp))
            Button(
                enabled = question.isNotBlank() && !aiBusy && aiRemaining != 0 &&
                    !prefs.getString("sb_access_token_enc", null).isNullOrBlank(),
                onClick = {
                    val prompt = question.trim()
                    val previous = chat.toList()
                    chat.add("user" to prompt)
                    question = ""
                    error = ""
                    saveChat()
                    scope.launch {
                        aiBusy = true
                        try {
                            val response = SupabaseRest.askCoach(prefs, prompt, previous)
                            aiRemaining = response.remaining
                            chat.add("assistant" to response.answer)
                            saveChat()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            if (chat.lastOrNull() == ("user" to prompt)) chat.removeAt(chat.lastIndex)
                            saveChat()
                            error = e.message ?: "No se pudo conectar con la IA. Inténtalo de nuevo."
                        } finally {
                            aiBusy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color(0xFF07140D))
            ) {
                if (aiBusy) CircularProgressIndicator(Modifier.size(18.dp), color = Color(0xFF07140D), strokeWidth = 2.dp)
                else Icon(Icons.AutoMirrored.Filled.Send, null)
                Spacer(Modifier.width(8.dp))
                Text(if (aiBusy) "Esperando respuesta…" else "Enviar pregunta", fontWeight = FontWeight.Bold)
            }
            if (aiRemaining == 0) {
                Spacer(Modifier.height(6.dp))
                Text("Has utilizado tus 10 preguntas de hoy. Vuelve mañana para seguir conversando.", color = Orange, fontSize = 10.sp)
            }
        }
    }

    Spacer(Modifier.height(17.dp))
    Text("¿NO SABES QUÉ PREGUNTAR?", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
    Text("Elige un tema para empezar", color = White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    Spacer(Modifier.height(8.dp))
    val suggestions = listOf(
        Triple("Entrenamiento", "Crea una sesión para mi posición", Icons.Filled.FitnessCenter),
        Triple("Técnica individual", "Ayúdame a mejorar mi primer toque", Icons.Filled.SportsSoccer),
        Triple("Velocidad y resistencia", "Hazme un plan para ser más rápido", Icons.Filled.Bolt),
        Triple("Nutrición deportiva", "Qué comer antes y después de entrenar", Icons.Filled.Restaurant),
        Triple("Recuperación", "Cómo recuperarme después de un partido", Icons.Filled.Favorite),
        Triple("Táctica individual", "Cómo moverme mejor como $position", Icons.Filled.TrackChanges)
    )
    suggestions.forEach { item ->
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp).clickable(enabled = !aiBusy) { question = item.second },
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = CardAlt, shape = RoundedCornerShape(11.dp)) {
                    Icon(item.third, null, tint = Lime, modifier = Modifier.padding(9.dp).size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.first, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(item.second, color = Muted, fontSize = 10.sp)
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Lime, modifier = Modifier.size(17.dp))
            }
        }
    }

    Spacer(Modifier.height(7.dp))
    Panel {
        Text("USO RESPONSABLE", color = Orange, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Text("La IA ofrece orientación deportiva general. No diagnostica lesiones ni sustituye a un profesional. Si sientes dolor, detén el ejercicio y busca ayuda adecuada.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun ProfilePage(
    prefs: android.content.SharedPreferences,
    name: String, setName: (String) -> Unit, position: String, setPosition: (String) -> Unit,
    level: String, setLevel: (String) -> Unit, goal: String, setGoal: (String) -> Unit,
    water: Int, setWater: (Int) -> Unit, nutrition: () -> Unit, habits: () -> Unit
) {
    Eyebrow("CONFIGURACIÓN PERSONAL")
    Text("Mi perfil", color = White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
    Text("Ajusta tus datos para orientar el plan.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(15.dp))
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF10382F))) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF174C3D), Color(0xFF101E2B)))).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text("FICHA DEL JUGADOR", color = Color(0xFF9DECCB), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(if (name.isBlank()) "Tu camino empieza aquí" else name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("$position  ·  $level", color = Color(0xFFD0E8DF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Surface(color = Color.White.copy(alpha = .12f), shape = RoundedCornerShape(30.dp)) {
                        Text("OBJETIVO: $goal", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
            }
            Spacer(Modifier.height(11.dp))
            Text("ENFOQUE DE TU POSICIÓN", color = Color(0xFF9DECCB), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(focus(position), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
    Spacer(Modifier.height(10.dp))
    Panel {
        FieldLabel("NOMBRE")
        OutlinedTextField(name, setName, modifier = Modifier.fillMaxWidth(), singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White,
                focusedBorderColor = Lime, unfocusedBorderColor = Color(0xFFCAD8DF), cursorColor = Lime))
        Spacer(Modifier.height(10.dp))
        Choice("POSICIÓN", position, listOf("Portero", "Defensa", "Mediocampista", "Delantero"), setPosition)
        Spacer(Modifier.height(9.dp))
        Choice("NIVEL", level, listOf("Principiante", "Intermedio", "Avanzado"), setLevel)
        Spacer(Modifier.height(9.dp))
        Choice("OBJETIVO", goal, listOf("Mejorar rendimiento", "Ganar técnica", "Aumentar resistencia", "Mejorar velocidad"), setGoal)
    }
    val savedPlayerData = remember {
        runCatching {
            JSONObject(prefs.getString("onboarding_data", "{}") ?: "{}")
        }.getOrDefault(JSONObject())
    }
    val playerEquipment = remember(savedPlayerData) {
        val items = savedPlayerData.optJSONArray("equipment") ?: JSONArray()
        (0 until items.length()).mapNotNull { items.optString(it).takeIf { value -> value.isNotBlank() } }
    }
    val profileDetails = listOf(
        "EDAD" to savedPlayerData.optString("age_group", "No registrado"),
        "PIE DOMINANTE" to savedPlayerData.optString("preferred_foot", "No registrado"),
        "EXPERIENCIA" to savedPlayerData.optString("experience", "No registrada"),
        "DÍAS DE ENTRENAMIENTO" to savedPlayerData.optString("training_days_per_week", "No registrados"),
        "TIEMPO POR SESIÓN" to savedPlayerData.optString("session_duration", "No registrado"),
        "LUGAR PRINCIPAL" to savedPlayerData.optString("training_location", "No registrado"),
        "ENTORNO" to savedPlayerData.optString("training_environment", "No registrado"),
        "SITUACIÓN DE EQUIPO" to savedPlayerData.optString("team_status", "No registrada"),
        "ESTILO DE PLAN" to savedPlayerData.optString("coach_style", "No registrado")
    )
    Section("DATOS DEPORTIVOS", "Información para adaptar mejor tus entrenamientos")
    Panel {
        profileDetails.forEach { (label, value) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                Text(value, color = White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(color = CardAlt.copy(alpha = .7f))
        }
        Spacer(Modifier.height(5.dp))
        Text("MATERIAL DISPONIBLE", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            playerEquipment.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: "No registrado",
            color = White, fontSize = 11.sp, lineHeight = 16.sp
        )
    }
    Section("MÁS HERRAMIENTAS", "Tu preparación fuera del campo")
    Quick("Nutrición deportiva", "Ideas de comidas y recuperación", Icons.Filled.Restaurant, Blue, nutrition, Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    Quick("Hábitos diarios", "Agua, descanso y constancia", Icons.Filled.Favorite, Lime, habits, Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    Panel {
        Text("REGISTRO DE AGUA", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$water vasos", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { setWater((water - 1).coerceAtLeast(0)) }) { Icon(Icons.Filled.Remove, null) }
            Spacer(Modifier.width(5.dp)); OutlinedButton(onClick = { setWater(water + 1) }) { Icon(Icons.Filled.Add, null) }
        }
    }
}

@Composable
private fun HabitsPage(prefs: android.content.SharedPreferences, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var day by remember { mutableStateOf(todayKey()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            day = todayKey()
        }
    }
    val items = listOf(
        "Preparar el agua" to "Ten una botella disponible y bebe regularmente.",
        "Hacer calentamiento" to "Prepara el cuerpo antes de la parte intensa.",
        "Comer suficiente" to "No te saltes comidas para intentar rendir más.",
        "Dormir y descansar" to "Mantén una rutina de sueño y respeta la recuperación.",
        "Escuchar al cuerpo" to "Detente si aparece dolor, mareo o malestar."
    )
    val checked = remember(day) {
        mutableStateListOf<Boolean>().apply {
            addAll(items.indices.map { prefs.getBoolean("habit_${day}_$it", false) })
        }
    }
    val weekDates = (0..6).map { offset ->
        val calendar = java.util.Calendar.getInstance()
        calendar.add(java.util.Calendar.DAY_OF_YEAR, -offset)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }
    val weekCounts = weekDates.map { date ->
        items.indices.count { index -> prefs.getBoolean("habit_${date}_${index}", false) }
    }
    val weekTotal = weekCounts.sum()
    val bestDay = weekCounts.maxOrNull() ?: 0
    BackHeader("RUTINA DIARIA", back)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Image(
            painter = painterResource(id = R.drawable.art_hydration),
            contentDescription = "Hidratación del futbolista",
            modifier = Modifier.weight(1f).height(126.dp).clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop
        )
        Image(
            painter = painterResource(id = R.drawable.art_recovery),
            contentDescription = "Recuperación del futbolista",
            modifier = Modifier.weight(1f).height(126.dp).clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop
        )
    }
    Spacer(Modifier.height(12.dp))
    Text("Hábitos de campeón.", color = White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
    Text("Pequeñas acciones para cuidar tu rendimiento.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(15.dp))
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(checked.count { it }.toString() + " de " + items.size + " hábitos marcados", color = Lime, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("HOY", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { checked.count { it }.toFloat() / items.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = Lime, trackColor = CardAlt)
    }
    Panel {
        Text("RESUMEN DE LOS ÚLTIMOS 7 DÍAS", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("$weekTotal / 35", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("hábitos completados", color = Muted, fontSize = 10.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$bestDay / ${items.size}", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("mejor día", color = Muted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            weekCounts.reversed().forEachIndexed { index, count ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                        .background(if (count == items.size) Lime else if (count > 0) Blue else CardAlt))
                    Spacer(Modifier.height(4.dp))
                    Text(if (index == 6) "HOY" else "-${6 - index}", color = Muted, fontSize = 8.sp)
                }
            }
        }
    }
    items.forEachIndexed { i, item ->
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked[i], onCheckedChange = { yes ->
                    checked[i] = yes
                    prefs.edit().putBoolean("habit_${day}_$i", yes).apply()
                    scope.launch {
                        val sync = runSuspendCatching { SupabaseRest.savePlayerProfile(prefs) }
                        if (sync.isFailure) {
                            android.widget.Toast.makeText(
                                context,
                                "El hábito quedó guardado en este teléfono, pero no se pudo sincronizar. Revisa tu conexión.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }, colors = CheckboxDefaults.colors(checkedColor = Lime, checkmarkColor = Bg, uncheckedColor = Muted))
                Spacer(Modifier.width(5.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.first, color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(item.second, color = Muted, fontSize = 10.sp)
                }
                if (checked[i]) Icon(Icons.Filled.CheckCircle, null, tint = Lime, modifier = Modifier.size(18.dp))
            }
        }
    }
    Text("Tus marcas se guardan en este teléfono y, con tu sesión iniciada y conexión a internet, también se respaldan en tu cuenta. Cada día comienza un nuevo registro.", color = Muted, fontSize = 10.sp)
}

@Composable
private fun MorePage(
    onNavigate: (Int) -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val options = listOf(
        listOf(Triple("Entrenamiento", "Rutinas y sesiones personales", Icons.Filled.FitnessCenter) to 1,
            Triple("Progreso y estadísticas", "Revisa tu evolución", Icons.AutoMirrored.Filled.TrendingUp) to 2),
        listOf(Triple("Mi perfil", "Datos y objetivos personales", Icons.Filled.Person) to 4,
            Triple("CV futbolístico", "Crea y comparte tu perfil deportivo", Icons.Filled.Badge) to 17),
        listOf(Triple("Biblioteca", "Ejercicios para mejorar", Icons.Filled.Explore) to 5,
            Triple("Retos", "Desafíos y objetivos", Icons.Filled.EmojiEvents) to 6),
        listOf(Triple("Partidos", "Registra tus actuaciones", Icons.Filled.SportsSoccer) to 7,
            Triple("Rendimiento", "Evalúa tus habilidades", Icons.Filled.Insights) to 9),
        listOf(Triple("Nutrición", "Alimentación deportiva", Icons.Filled.Restaurant) to 10,
            Triple("Metas", "Objetivos semanales", Icons.Filled.Flag) to 11),
        listOf(Triple("GPS y actividad", "Actividad y recorridos", Icons.Filled.MyLocation) to 13,
            Triple("Mis videos", "Tus videos personales", Icons.Filled.VideoLibrary) to 14),
        listOf(Triple("Conexiones", "Servicios conectados", Icons.Filled.CloudSync) to 15,
            Triple("Mis rutinas", "Rutinas guardadas", Icons.AutoMirrored.Filled.Assignment) to 16)
    )
    Eyebrow("CENTRO DE OPCIONES")
    Text("Más herramientas", color = White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
    Text("Todo tu entrenamiento en un solo lugar.", color = Muted, fontSize = 11.sp)
    Spacer(Modifier.height(16.dp))
    options.forEach { group ->
        group.forEach { entry ->
            val item = entry.first
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onNavigate(entry.second) },
                shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.third, null, tint = Lime, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.first, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(item.second, color = Muted, fontSize = 10.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = Muted)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    Spacer(Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSettings),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Settings, null, tint = Blue)
            Spacer(Modifier.width(10.dp))
            Text("Configuración", color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Filled.ChevronRight, null, tint = Muted)
        }
    }
    Spacer(Modifier.height(9.dp))
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onLogout),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Orange)
            Spacer(Modifier.width(10.dp))
            Text("Cerrar sesión", color = Orange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Choice(label: String, value: String, options: List<String>, change: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    FieldLabel(label)
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text(value, color = White); Spacer(Modifier.weight(1f)); Icon(Icons.Filled.ExpandMore, null, tint = Lime)
        }
        DropdownMenu(expanded, { expanded = false }) {
            options.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { change(option); expanded = false }) }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, note: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardBg)) {
        Column(Modifier.padding(13.dp)) {
            Icon(icon, null, tint = Lime, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(7.dp)); Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(note, color = Muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun Quick(title: String, subtitle: String, icon: ImageVector, tint: Color, action: () -> Unit, modifier: Modifier = Modifier) {
    val artwork = when (title.lowercase()) {
        "entrenador ia" -> R.drawable.feature_coach
        "mi progreso" -> R.drawable.feature_stats
        "biblioteca" -> R.drawable.feature_home
        "retos" -> R.drawable.feature_challenges
        "nutrición", "nutrición deportiva" -> R.drawable.feature_nutrition
        "hábitos", "hábitos diarios" -> R.drawable.feature_hydration
        else -> 0
    }
    Card(modifier.clickable(onClick = action), shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = CardBg)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            if (artwork != 0) {
                Image(
                    painter = painterResource(id = artwork),
                    contentDescription = title,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(color = tint.copy(alpha = .14f), shape = RoundedCornerShape(13.dp)) {
                    Icon(icon, null, tint = tint, modifier = Modifier.padding(10.dp).size(22.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(subtitle, color = Muted, fontSize = 9.sp)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun InfoBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(13.dp)).background(CardBg).padding(12.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Lime, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(bottom = 9.dp), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun Section(title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(20.dp).clip(CircleShape).background(Lime))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, color = White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
    Spacer(Modifier.height(11.dp))
}

@Composable
private fun Eyebrow(text: String) {
    Text(text, color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
    Spacer(Modifier.height(5.dp))
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
    Spacer(Modifier.height(5.dp))
}

@Composable
private fun BackHeader(title: String, back: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Lime) }
        Text(title, color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
    }
}

private fun focus(position: String): String = when (position) {
    "Portero" -> "Reflejos y desplazamiento"
    "Defensa" -> "Anticipación y pase"
    "Mediocampista" -> "Control y visión"
    else -> "Definición y desmarque"
}

private fun drill(position: String): String = when (position) {
    "Portero" -> "Desplazamientos laterales, posición básica y blocajes suaves con un compañero."
    "Defensa" -> "Perfil corporal, pase seguro y cambios de dirección para defender espacios."
    "Mediocampista" -> "Control orientado, pase a dos toques y escaneo antes de recibir."
    else -> "Control orientado, conducción y finalización técnica sin forzar."
}


private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())