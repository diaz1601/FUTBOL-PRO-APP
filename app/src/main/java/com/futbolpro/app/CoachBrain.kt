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
        val days = profile.optString("training_days_per_week", "3 días")
        val duration = profile.optString("session_duration", "45–60 minutos")
        val equipment = profile.optJSONArray("equipment")?.let { array ->
            (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }.joinToString(", ")
        }?.takeIf { it.isNotBlank() } ?: "balón y espacio disponible"
        val sessions = prefs.getInt("sessions", 0)
        val firstName = name.trim().substringBefore(" ").ifBlank { "jugador" }
        val personal = "Para ti, $firstName ($position, nivel $level), con el objetivo de $goal."
        val context = "Tu perfil indica $days de entrenamiento por semana y sesiones de $duration. Material registrado: $equipment."
        val recent = history.lastOrNull { it.first == "user" }?.second.orEmpty().lowercase(Locale.ROOT)

        if (q.contains("hola") || q.contains("buenas") || q.contains("quien eres") || q.contains("quién eres")) {
            return "¡Hola, $firstName! ⚽ Soy el entrenador gratuito de FUTBOL PRO. Ya tengo en cuenta que juegas de $position, tu nivel es $level y quieres $goal. Puedes preguntarme por entrenamientos, técnica, táctica, velocidad, recuperación o alimentación. ¿Qué quieres mejorar hoy?"
        }
        if (listOf("lesion", "lesión", "me duele", "dolor", "torcedura", "esguince").any { q.contains(it) }) {
            return "Si tienes dolor o sospechas una lesión, no intentes entrenar encima del dolor. Detén el ejercicio, avisa a tu entrenador y a un adulto responsable si eres menor, y solicita valoración de un profesional sanitario. Si el dolor es intenso, hay deformidad, no puedes apoyar o aparece mucha hinchazón, busca atención médica cuanto antes. No puedo diagnosticar lesiones."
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
        if (listOf("fuerza", "musculo", "músculo", "potencia", "gimnasio").any { q.contains(it) }) {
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
            return "$personal\n$context\n\n**Propuesta semanal equilibrada:**\n• Día 1: técnica con balón + control orientado (30–45 min).\n• Día 2: fuerza general y estabilidad (25–35 min).\n• Día 3: descanso o movilidad suave.\n• Día 4: velocidad y cambios de dirección (25–35 min).\n• Día 5: táctica de tu posición + pases o definición (30–45 min).\n• Otros días: partido, recuperación o descanso según tu carga.\n\nSi solo entrenas 2–3 días, combina técnica con una parte física y deja recuperación entre sesiones exigentes. Ajusta todo a tu duración disponible ($duration) y no hagas sesiones intensas con dolor."
        }
        if (q.contains("gracias")) return "¡De nada, $firstName! ⚽ La constancia y la buena técnica valen más que entrenar sin descanso. Cuando quieras, seguimos trabajando en tu objetivo: $goal."
        if (recent.isNotBlank() && (q.contains("eso") || q.contains("más") || q.contains("mas") || q.contains("explica"))) {
            return "Claro, $firstName. Sobre lo que estábamos hablando: $recent\n\nMi consejo es que lo trabajes por partes, primero despacio y con buena técnica, después aumenta la velocidad o dificultad. Dime qué parte quieres que te explique con más detalle: técnica, series, descansos o cómo medir tu progreso."
        }
        return "Buena pregunta, $firstName. $personal\n\nPuedo orientarte en técnica individual, control y pase, regate, definición, velocidad, resistencia, fuerza general, táctica por posición, recuperación, hidratación y alimentación deportiva general.\n\nPara ayudarte mejor, convierte tu duda en algo concreto: ¿qué situación te pasa durante un entrenamiento o partido y qué te gustaría conseguir? Así te propongo un ejercicio paso a paso."
    }
}
