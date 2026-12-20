package com.futbolpro.app

import android.content.SharedPreferences
import org.json.JSONObject
import java.util.Locale

/**
 * Entrenador local de FUTBOL PRO.
 * Genera orientación determinista en el dispositivo: no usa red, API keys ni créditos.
 */
internal object CoachBrain {
    fun reply(
        question: String,
        history: List<Pair<String, String>>,
        name: String,
        position: String,
        level: String,
        goal: String,
        prefs: SharedPreferences
    ): String {
        val q = question.lowercase(Locale.ROOT)
        val profile = try {
            JSONObject(prefs.getString("onboarding_data", "{}") ?: "{}")
        } catch (_: Exception) { JSONObject() }
        val ageGroup = profile.optString("age_group", "No especificado")
        val preferredFoot = profile.optString("preferred_foot", "No especificado")
        val experience = profile.optString("experience", "No especificada")
        val days = profile.optString("training_days_per_week", "3 días")
        val duration = profile.optString("session_duration", "45–60 minutos")
        val trainingEnvironment = profile.optString("training_environment",
            profile.optString("training_location", "espacio disponible"))
        val equipment = profile.optJSONArray("equipment")?.let { array ->
            (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }.joinToString(", ")
        }?.takeIf { it.isNotBlank() } ?: "balón y espacio disponible"
        val sessions = prefs.getInt("sessions", 0)
        val firstName = name.trim().substringBefore(" ").ifBlank { "jugador" }
        val personal = "Para ti, $firstName ($position, nivel $level), con el objetivo de $goal. Tu pie dominante es $preferredFoot y tu experiencia es $experience."
        val context = "Tu perfil indica edad $ageGroup, $days de entrenamiento por semana, sesiones de $duration y entorno $trainingEnvironment. Material registrado: $equipment. Adapta la propuesta a estos datos y prioriza técnica segura y recuperación."
        val recent = history.lastOrNull { it.first == "user" }?.second.orEmpty().lowercase(Locale.ROOT)

        if (q.contains("hola") || q.contains("buenas") || q.contains("quien eres") || q.contains("quién eres")) {
            return "¡Hola, $firstName! ⚽ Soy el entrenador gratuito de FUTBOL PRO. Ya tengo en cuenta que juegas de $position, tu nivel es $level y quieres $goal. Puedes preguntarme por entrenamientos, técnica, táctica, velocidad, recuperación o alimentación. ¿Qué quieres mejorar hoy?"
        }
        if (listOf("lesion", "lesión", "me duele", "dolor", "torcedura", "esguince").any { q.contains(it) }) {
            return "Si tienes dolor o sospechas una lesión, no intentes entrenar encima del dolor. Detén el ejercicio, avisa a tu entrenador y a un adulto responsable si eres menor, y solicita valoración de un profesional sanitario. Si el dolor es intenso, hay deformidad, no puedes apoyar o aparece mucha hinchazón, busca atención médica cuanto antes. No puedo diagnosticar lesiones."
        }
        // Detecta preguntas con varios objetivos a la vez (por ejemplo, gimnasio + tren superior + remates).
        val gymContext = listOf("gimnasio", "gym", "pesas", "máquinas", "maquinas", "mancuernas").any { q.contains(it) }
        val upperBody = listOf("tren superior", "parte superior", "pecho", "espalda", "hombros", "brazos", "bíceps", "biceps", "tríceps", "triceps").any { q.contains(it) }
        val finishing = listOf("remate", "remates", "tiro", "tiros", "disparo", "disparos", "definición", "definicion", "al arco", "a portería", "a porteria").any { q.contains(it) }
        if (gymContext && upperBody && finishing) {
            return """¡Sí! Puedes combinar tren superior en el gimnasio con remates al arco. Para fútbol conviene trabajar fuerza útil, estabilidad y control, sin dejar los hombros agotados antes de golpear.
                
$personal

**Sesión combinada (aprox. 60–75 min)**

**1. Calentamiento — 8–10 min**
- 4 min de bicicleta o caminata rápida.
- Movilidad suave de hombros, brazos y espalda.
- 2 series ligeras de 10 repeticiones de remo con banda o máquina.

**2. Gimnasio: tren superior — 25–30 min**
Haz 2–3 series de cada ejercicio, dejando 2–3 repeticiones posibles antes del fallo:
- Press de pecho en máquina o flexiones: 8–12 repeticiones.
- Remo sentado en máquina o polea: 10–12.
- Jalón al pecho: 10–12.
- Press de hombros ligero: 8–10, solo si dominas la técnica y no hay molestias.
- Plancha: 20–30 segundos.

Descansa 60–90 segundos. Usa una carga que puedas controlar; no intentes levantar el máximo. Si eres menor, pide supervisión al entrenador y prioriza técnica y cargas ligeras.

**3. Remates al arco — 15–20 min**
Después de recuperar 3–5 min y beber agua:
- 2 × 5 remates colocados con interior, alternando perfiles.
- 2 × 4 controles orientados y remate con dos toques.
- 2 × 4 remates después de conducir el balón.
Descansa 45–60 segundos. Apunta primero a las esquinas y prioriza precisión sobre potencia. Si notas los brazos u hombros muy fatigados, reduce el volumen de remates.

**4. Vuelta a la calma — 5 min**
Camina suave y haz movilidad cómoda, sin forzar estiramientos.

**Importante:** deja al menos un día de recuperación antes de repetir una sesión exigente del mismo grupo muscular. Si hoy también tienes entrenamiento de equipo o partido, reduce el gimnasio o deja los remates técnicos suaves. Detente si aparece dolor.

Material de tu perfil: $equipment. Ajusta la sesión a tu experiencia y al tiempo disponible ($duration)."""
        }
        if (gymContext && upperBody) {
            return """¡Vamos a trabajar el tren superior de forma útil para el fútbol!
                
$personal

**Rutina de gimnasio — 30–40 min**
1. Calentamiento: 5–8 min de bicicleta suave y movilidad de hombros.
2. Press de pecho en máquina o flexiones: 2–3 × 8–12.
3. Remo sentado: 2–3 × 10–12.
4. Jalón al pecho: 2–3 × 10–12.
5. Press de hombros ligero: 2 × 8–10, si no causa molestias.
6. Plancha: 2–3 × 20–30 segundos.

Descansa 60–90 segundos. Elige cargas que puedas mover con técnica limpia y deja 2–3 repeticiones en reserva; no entrenes hasta el fallo. Si eres menor, hazlo con supervisión y prioriza técnica y cargas ligeras.

Para un futbolista, equilibra empujes y tirones, y no descuides piernas, core, movilidad ni trabajo con balón. Si después quieres rematar al arco, descansa 3–5 minutos y haz 10–15 minutos de remates técnicos, sin buscar potencia máxima si estás fatigado. Material disponible: $equipment."""
        }
        if (listOf("dieta", "comer", "aliment", "nutric", "desayun", "almuerzo", "cena", "proteína", "proteina").any { q.contains(it) }) {
            return "¡Vamos a cuidar tu energía! $personal\n\n• Desayuno: avena o pan integral, yogur/leche y una fruta.\n• Comida: arroz, pasta o patata + pollo, huevo, pescado o legumbres + verduras.\n• Antes de entrenar: plátano, tostada o yogur, según tolerancia.\n• Después: una comida normal con carbohidratos y proteína.\n• Durante el día: bebe agua regularmente y lleva una botella al campo.\n\nNo necesitas suplementos para empezar. Las cantidades dependen de tu edad, crecimiento, actividad y necesidades; evita dietas restrictivas y consulta a un nutricionista si necesitas un plan individual."
        }
        if (listOf("agua", "hidrat", "beber").any { q.contains(it) }) {
            val water = prefs.getInt("water", 0)
            return "La hidratación ayuda a rendir y recuperarte. Ahora tienes registrados $water vasos en FUTBOL PRO. Bebe agua durante el día, antes de tener mucha sed y en pausas del entrenamiento; aumenta la atención al calor y al sudor. No hace falta forzarte a beber cantidades excesivas. Puedes registrar tus vasos desde Mi perfil."
        }
        if (listOf("descanso", "dormir", "recuper", "cansado", "fatiga").any { q.contains(it) }) {
            return "La mejora también ocurre cuando recuperas.\n\n1. Deja tiempo entre sesiones intensas de piernas.\n2. Prioriza un horario de sueño regular y suficiente para tu edad.\n3. Después de entrenar, camina suave unos minutos, hidrátate y come normalmente.\n4. Si estás muy cansado, reduce la carga o descansa; no intentes compensarlo entrenando más.\n\n$personal Has completado $sessions sesiones registradas en la app."
        }
        if (listOf("velocidad", "rápido", "rapido", "sprint", "aceler").any { q.contains(it) } || goal.contains("velocidad", true)) {
            return "$personal\n\n**Sesión de velocidad (aprox. $duration):**\n1. Calienta 8–10 min: trote suave, movilidad dinámica y carrera progresiva.\n2. Aceleraciones: 5 × 10–15 m al 85–90%, descansando caminando 60–90 s.\n3. Salidas: 4 × 5 m desde distintas posiciones, con recuperación completa.\n4. Técnica: 3 × 20 m cuidando postura, braceo y pasos potentes.\n5. Vuelta a la calma 5 min.\n\nHazlo en superficie segura, con espacio libre y sin dolor. Si eres principiante, empieza con menos repeticiones. No hagas sprints máximos todos los días."
        }
        if (listOf("tiro", "disparo", "definición", "definicion", "remate", "gol").any { q.contains(it) } || position.contains("delanter", true)) {
            return "$personal\n\n**Trabajo de definición:**\n1. 5 min de movilidad y pases suaves.\n2. 3 × 6 remates con interior, buscando precisión a las esquinas.\n3. 3 × 5 controles orientados y remate con dos toques.\n4. 3 × 4 remates después de conducir el balón.\n5. Termina con 10 pases a un objetivo pequeño.\n\nDescansa 45–60 s entre series. Prioriza colocar el balón antes que golpear fuerte. Si juegas en otra posición, adapta los remates a tu función."
        }
        if (listOf("control", "primer toque", "regate", "regatear", "conduc", "drib", "balón", "balon", "pase").any { q.contains(it) }) {
            return "$personal\n\n**Rutina técnica de 20–25 min:**\n1. Toques cortos con ambos pies: 3 × 45 s.\n2. Conducción entre 4–6 marcas: 4 recorridos con cambios de dirección.\n3. Control orientado: 3 × 8 por lado, recibiendo y saliendo hacia un espacio.\n4. Pases contra una pared: 3 × 20 alternando pies.\n5. Finaliza con 3 min de conducción libre levantando la cabeza.\n\nEmpieza despacio y aumenta la velocidad cuando mantengas el control. Usa el material que tengas: $equipment."
        }
        if (listOf("fuerza", "musculo", "músculo", "potencia", "gimnasio", "gym", "pesas", "tren superior", "parte superior", "pecho", "espalda", "hombros", "brazos", "bíceps", "biceps", "tríceps", "triceps").any { q.contains(it) }) {
            return "$personal\n\n**Fuerza básica y controlada (2–3 rondas):**\n• Sentadillas: 8–12 repeticiones.\n• Puente de glúteos: 10–12.\n• Zancadas controladas: 6–8 por pierna.\n• Elevaciones de pantorrilla: 12–15.\n• Plancha: 15–30 segundos.\n\nDescansa 60–90 s entre rondas, mantén una técnica limpia y no entrenes hasta el fallo. Ajusta la dificultad a tu edad y experiencia; si eres menor, prioriza la técnica y la supervisión."
        }
        if (listOf("resistencia", "aguante", "fondo", "correr").any { q.contains(it) }) {
            return "$personal\n\n**Sesión aeróbica:** calienta 8 min; luego alterna 6 veces 2 min de carrera cómoda con 1 min caminando; termina con 5 min suaves. Debes poder hablar en frases cortas durante la parte cómoda. Si ya tienes buena base, puedes hacer cambios de ritmo con balón. Aumenta el volumen poco a poco, no todo en una semana."
        }
        if (listOf("táctica", "tactica", "posición", "posicion", "marcaje", "presión", "presion", "formación", "formacion", "jugar mejor").any { q.contains(it) }) {
            val advice = when {
                position.contains("portero", true) -> "Practica colocación respecto al balón, comunicación con la defensa y decisiones de blocaje o despeje."
                position.contains("defen", true) || position.contains("lateral", true) -> "Observa balón y rival, orienta el cuerpo para proteger profundidad y comunica coberturas."
                position.contains("medio", true) -> "Escanea antes de recibir, perfílate para jugar hacia delante y ofrece siempre una línea de pase."
                position.contains("extremo", true) -> "Alterna amplitud y desmarques al espacio; decide si encarar, combinar o atacar el segundo palo."
                else -> "Alterna apoyos para recibir al pie con desmarques a la espalda; mira al portero antes de definir y presiona orientando la salida rival."
            }
            return "$personal\n\n**Clave táctica para tu posición:** $advice\n\nEn el próximo partido, elige solo dos objetivos para observar. Después apunta qué decisión te salió bien y cuál repetirías de otra manera."
        }
        if (listOf("plan semanal", "semana", "rutina", "entrenar hoy", "qué entreno", "que entreno", "entrenamiento").any { q.contains(it) }) {
            val dayMatch = Regex("(\\d+)").find(days)
            val sessionsPerWeek = (dayMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 3).coerceIn(1, 6)
            val minutesMatch = Regex("(\\d+)").find(duration)
            val sessionMinutes = (minutesMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 45).coerceIn(15, 120)
            val sessionTime = when {
                sessionMinutes <= 25 -> "15–25 min"
                sessionMinutes <= 40 -> "25–40 min"
                sessionMinutes <= 60 -> "40–60 min"
                else -> "60–75 min"
            }
            val hasGym = equipment.contains("gimnasio", true) || equipment.contains("mancuerna", true) || equipment.contains("pesas", true)
            val technical = if (equipment.contains("balón", true) || equipment.contains("balon", true)) {
                "Técnica con balón: conducción, control orientado y pases con ambos pies"
            } else {
                "Técnica individual: coordinación, movilidad y control corporal; usa balón solo si tienes uno"
            }
            val strength = if (hasGym) {
                "Fuerza general supervisada: empujes, tirones, estabilidad del core y piernas con cargas controladas"
            } else {
                "Fuerza con peso corporal: sentadillas controladas, puente de glúteos, elevaciones de pantorrilla y plancha"
            }
            val speed = "Velocidad y coordinación: calentamiento completo, salidas cortas y cambios de dirección con recuperación amplia"
            val positionWork = when {
                position.contains("portero", true) -> "Trabajo específico de portero: colocación, desplazamientos y técnica básica de manos"
                position.contains("defen", true) || position.contains("lateral", true) -> "Trabajo defensivo: perfil corporal, desplazamientos laterales y pase seguro"
                position.contains("medio", true) -> "Trabajo de mediocampo: escaneo, perfil corporal, control orientado y pase"
                position.contains("extremo", true) -> "Trabajo de extremo: conducción, cambios de ritmo y centros o pases finales"
                else -> "Trabajo de delantero: desmarques, control orientado y definición con precisión"
            }
            val sessions = listOf(technical, strength, speed, positionWork, "Resistencia suave: carrera cómoda o intervalos fáciles, sin llegar al agotamiento", "Técnica ligera y movilidad para consolidar lo aprendido")
            val plan = sessions.take(sessionsPerWeek).mapIndexed { index, activity ->
                "• Sesión \${index + 1}: $activity ($sessionTime)"
            }.joinToString("\n")
            val restDays = 7 - sessionsPerWeek
            val recovery = if (restDays > 0) "\n• Recuperación: reserva $restDays día(s) para descanso, paseo o movilidad suave. Evita juntar dos sesiones intensas de piernas." else ""
            val safety = if (ageGroup.contains("menor", true) || ageGroup.contains("juvenil", true) || ageGroup.contains("14", true) || ageGroup.contains("15", true) || ageGroup.contains("16", true) || ageGroup.contains("17", true)) {
                "Como estás en etapa juvenil, prioriza técnica, cargas ligeras y supervisión de tu entrenador o adulto responsable."
            } else {
                "Aumenta la carga poco a poco y deja recuperación entre sesiones exigentes."
            }
            return "$personal\n$context\n\n**Tu plan semanal adaptado ($sessionsPerWeek sesiones):**\n$plan$recovery\n\nDuración ajustada a tu disponibilidad: $sessionTime. $safety Si tienes partido o entrenamiento de equipo, cuenta esa carga y sustituye una sesión intensa por recuperación."
        }
        if (q.contains("gracias")) return "¡De nada, $firstName! ⚽ La constancia y la buena técnica valen más que entrenar sin descanso. Cuando quieras, seguimos trabajando en tu objetivo: $goal."
        if (recent.isNotBlank() && (q.contains("eso") || q.contains("más") || q.contains("mas") || q.contains("explica"))) {
            return "Claro, $firstName. Sobre lo que estábamos hablando: $recent\n\nMi consejo es que lo trabajes por partes, primero despacio y con buena técnica, después aumenta la velocidad o dificultad. Dime qué parte quieres que te explique con más detalle: técnica, series, descansos o cómo medir tu progreso."
        }
        return "Buena pregunta, $firstName. $personal\n\nPuedo orientarte en técnica individual, control y pase, regate, definición, velocidad, resistencia, fuerza general, táctica por posición, recuperación, hidratación y alimentación deportiva general.\n\nPara ayudarte mejor, convierte tu duda en algo concreto: ¿qué situación te pasa durante un entrenamiento o partido y qué te gustaría conseguir? Así te propongo un ejercicio paso a paso."
    }
}
