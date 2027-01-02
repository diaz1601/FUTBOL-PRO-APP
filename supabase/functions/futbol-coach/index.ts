import "jsr:@supabase/functions-js/edge-runtime.d.ts"

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
}
const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } })

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors })
  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405)

  const apiKey = Deno.env.get("OPENAI_API_KEY")
  try {
    const body = await req.json()
    const action = String(body.action ?? "chat")
    const authorization = req.headers.get("authorization") ?? ""
    const supabaseUrl = Deno.env.get("SUPABASE_URL")
    const publishableKey = req.headers.get("apikey") ?? Deno.env.get("SUPABASE_ANON_KEY") ?? ""
    if (!supabaseUrl || !authorization.startsWith("Bearer ") || !publishableKey) {
      return json({ error: "Sesión no válida. Inicia sesión e inténtalo de nuevo." }, 401)
    }

    if (action === "analyze_video") {
      if (!apiKey) return json({ error: "El análisis de vídeo necesita configurar OPENAI_API_KEY." }, 503)
      const storagePath = String(body.storage_path ?? "").trim()
      if (!storagePath || storagePath.length > 500) return json({ error: "No se indicó el vídeo que se analizará." }, 400)

      const authResponse = await fetch(supabaseUrl + "/auth/v1/user", {
        headers: { apikey: publishableKey, Authorization: authorization },
      })
      if (!authResponse.ok) return json({ error: "No se pudo verificar tu sesión." }, 401)
      const user = await authResponse.json()
      if (!storagePath.startsWith(user.id + "/") || storagePath.includes("..")) {
        return json({ error: "No tienes permiso para analizar este vídeo." }, 403)
      }

      // Claim the user's own uploaded row before contacting OpenAI. This prevents
      // parallel requests from charging twice for the same stored video.
      const rowFilter = "?user_id=eq." + encodeURIComponent(user.id) +
        "&storage_path=eq." + encodeURIComponent(storagePath)
      const claimResponse = await fetch(supabaseUrl + "/rest/v1/video_analyses" + rowFilter + "&status=eq.uploaded&select=id", {
        method: "PATCH",
        headers: { apikey: publishableKey, Authorization: authorization, "Content-Type": "application/json", Prefer: "return=representation" },
        body: JSON.stringify({ status: "processing", updated_at: new Date().toISOString() }),
      })
      if (!claimResponse.ok) return json({ error: "No se pudo reservar este vídeo para el análisis. Inténtalo de nuevo." }, 502)
      const claimedRows = await claimResponse.json()
      if (!Array.isArray(claimedRows) || claimedRows.length === 0) {
        return json({ error: "Este vídeo ya se está analizando o ya fue analizado. Evitamos repetir el envío para no generar otro coste." }, 409)
      }

      let openAiFileId = ""
      let completed = false
      try {
        const encodedPath = storagePath.split("/").map(encodeURIComponent).join("/")
        const videoResponse = await fetch(supabaseUrl + "/storage/v1/object/football-videos/" + encodedPath, {
          headers: { apikey: publishableKey, Authorization: authorization },
        })
        if (!videoResponse.ok) throw new Error("No se pudo recuperar el vídeo guardado. Comprueba tu conexión e inténtalo otra vez.")
        const videoBlob = await videoResponse.blob()
        if (videoBlob.size === 0) throw new Error("El vídeo guardado está vacío.")
        if (videoBlob.size > 100 * 1024 * 1024) throw new Error("El vídeo supera el límite de 100 MB.")

        const upload = new FormData()
        upload.append("purpose", "user_data")
        upload.append("file", videoBlob, storagePath.split("/").pop() || "training.mp4")
        const fileResponse = await fetch("https://api.openai.com/v1/files", {
          method: "POST",
          headers: { Authorization: "Bearer " + apiKey },
          body: upload,
        })
        const fileData = await fileResponse.json()
        if (!fileResponse.ok) throw new Error(fileData.error?.message ?? "No se pudo preparar el vídeo para analizarlo.")
        openAiFileId = String(fileData.id ?? "")
        if (!openAiFileId) throw new Error("El servicio no devolvió el identificador del vídeo.")

        const player = body.player ?? {}
        const prompt = "Analiza este vídeo de entrenamiento de fútbol. Responde en español con un informe claro y práctico. Evalúa solo lo que realmente se ve: control y conducción, técnica de golpeo/pase si aparece, postura y equilibrio, coordinación, velocidad de ejecución, toma de decisiones y aspectos tácticos visibles. Divide la respuesta en: 1) Resumen, 2) Puntos fuertes, 3) Tres mejoras prioritarias, 4) Ejercicios concretos para mejorar, 5) Plan de práctica para la próxima semana. Usa el contexto del jugador si está disponible: " + JSON.stringify(player) + ". No inventes datos de velocidad, distancia, fuerza ni ángulos corporales que no puedas medir. Indica cuando el vídeo o el ángulo de cámara no permita evaluar algo. No diagnostiques lesiones."
        const analysisResponse = await fetch("https://api.openai.com/v1/responses", {
          method: "POST",
          headers: { Authorization: "Bearer " + apiKey, "Content-Type": "application/json" },
          body: JSON.stringify({
            model: "gpt-6.3-astra",
            tools: [{ type: "video_read", execution: "server" }],
            input: [{
              role: "user",
              content: [
                { type: "input_video_reference", execution: "server", file_id: openAiFileId },
                { type: "input_text", text: prompt },
              ],
            }],
            max_output_tokens: 1800,
          }),
        })
        const analysisData = await analysisResponse.json()
        if (!analysisResponse.ok) throw new Error(analysisData.error?.message ?? "El análisis de vídeo no pudo completarse.")
        let answer = analysisData.output_text ?? ""
        if (!answer && Array.isArray(analysisData.output)) {
          answer = analysisData.output.flatMap((item: any) => item.content ?? [])
            .filter((part: any) => part.type === "output_text")
            .map((part: any) => part.text).join("\n")
        }
        if (!answer) throw new Error("La IA no devolvió un informe de análisis.")

        const saveResponse = await fetch(supabaseUrl + "/rest/v1/video_analyses" + rowFilter + "&status=eq.processing&select=id", {
          method: "PATCH",
          headers: { apikey: publishableKey, Authorization: authorization, "Content-Type": "application/json", Prefer: "return=representation" },
          body: JSON.stringify({ status: "completed", analysis: { report: answer, model: "gpt-6.3-astra" }, updated_at: new Date().toISOString() }),
        })
        if (!saveResponse.ok) throw new Error("El análisis se completó, pero no se pudo guardar en tu historial.")
        const savedRows = await saveResponse.json()
        if (!Array.isArray(savedRows) || savedRows.length === 0) throw new Error("No se encontró el registro reservado para guardar el análisis.")
        completed = true
        return json({ answer, status: "completed" })
      } catch (error) {
        const message = error instanceof Error ? error.message : "No se pudo completar el análisis."
        return json({ error: message }, 502)
      } finally {
        if (openAiFileId) {
          await fetch("https://api.openai.com/v1/files/" + encodeURIComponent(openAiFileId), {
            method: "DELETE", headers: { Authorization: "Bearer " + apiKey },
          }).catch(() => {})
        }
        if (!completed) {
          // Restore the uploaded state so the player can retry after a transient error.
          await fetch(supabaseUrl + "/rest/v1/video_analyses" + rowFilter + "&status=eq.processing", {
            method: "PATCH",
            headers: { apikey: publishableKey, Authorization: authorization, "Content-Type": "application/json", Prefer: "return=minimal" },
            body: JSON.stringify({ status: "uploaded", updated_at: new Date().toISOString() }),
          }).catch(() => {})
        }
      }
    }

    const geminiKey = Deno.env.get("GEMINI_API_KEY")
    if (!geminiKey) return json({ error: "Falta configurar GEMINI_API_KEY en Supabase para activar el entrenador IA gratuito." }, 503)
    const message = String(body.message ?? "").trim()
    const player = body.player ?? {}
    if (!message) return json({ error: "Escribe una pregunta." }, 400)
    if (message.length > 5000) return json({ error: "El mensaje es demasiado largo." }, 413)

    // Verificar al usuario y reservar una de las 10 consultas diarias de forma atómica.
    const chatAuthResponse = await fetch(supabaseUrl + "/auth/v1/user", {
      headers: { apikey: publishableKey, Authorization: authorization },
    })
    if (!chatAuthResponse.ok) return json({ error: "No se pudo verificar tu sesión." }, 401)
    const chatUser = await chatAuthResponse.json()
    const quotaResponse = await fetch(supabaseUrl + "/rest/v1/rpc/reserve_player_ai_question", {
      method: "POST",
      headers: { apikey: publishableKey, Authorization: authorization, "Content-Type": "application/json" },
      body: "{}",
    })
    if (!quotaResponse.ok) {
      const detail = await quotaResponse.text()
      console.error("FUTBOL PLAYER quota error:", quotaResponse.status, detail)
      return json({ error: "No se pudo comprobar tu límite diario. Inténtalo de nuevo." }, 503)
    }
    const quota = await quotaResponse.json()
    if (!quota.allowed) {
      return json({
        error: "Ya utilizaste tus 10 preguntas de hoy. Tus preguntas se renuevan mañana.",
        quota: { used: quota.used, remaining: 0, daily_limit: 10 },
      }, 429)
    }
    let quotaReleased = false
    const releaseQuota = async () => {
      if (quotaReleased) return
      quotaReleased = true
      const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")
      if (!serviceKey) return
      await fetch(supabaseUrl + "/rest/v1/rpc/release_player_ai_question", {
        method: "POST",
        headers: { apikey: serviceKey, Authorization: "Bearer " + serviceKey, "Content-Type": "application/json" },
        body: JSON.stringify({ p_user_id: chatUser.id }),
      }).catch(() => {})
    }

    const instructions = "Eres IA DEL JUGADOR, la inteligencia deportiva personal de FOOTBALL PLAYER. Tu especialidad es ayudar a futbolistas de cualquier edad, posición y nivel. Responde siempre en español claro, natural, útil y específico. Analiza cada pregunta con atención antes de responder; identifica el objetivo, el contexto y los datos que faltan. No des respuestas genéricas si puedes personalizarlas. Dominas: (1) entrenamientos y ejercicios individuales; (2) nutrición e hidratación deportiva general; (3) recuperación, descanso, movilidad y prevención; (4) preparación física y fuerza; (5) velocidad, aceleración, agilidad y resistencia; (6) técnica individual: control, pase, conducción, regate, golpeo, remate y primer toque; (7) táctica individual: desmarques, perfil corporal, lectura del juego, presión, coberturas, posicionamiento y decisiones según el puesto; (8) análisis de rendimiento y métricas; (9) planes personalizados por posición, nivel, edad, objetivo, disponibilidad y material; (10) entrenamientos en casa, gimnasio, cancha o espacios pequeños; y cualquier otra consulta relacionada con el desarrollo del futbolista. Para planes, pregunta solo lo imprescindible; si falta información, declara tus supuestos y ofrece una opción segura adaptable. En ejercicios incluye objetivo, espacio/material, calentamiento, series, repeticiones o duración, descansos, frecuencia, progresión y errores comunes cuando corresponda. En casa ofrece alternativas sin equipamiento; en gimnasio explica técnica y progresión segura, sin recomendar cargas máximas sin supervisión. Adapta el contenido a la posición y nivel del perfil; no asumas que todos juegan igual. Si pregunta por un análisis de rendimiento, separa datos observados de estimaciones y explica qué información necesitarías para mayor precisión. Nutrición: ofrece orientación general equilibrada, nunca dietas clínicas ni promesas. No diagnostiques lesiones ni enfermedades; ante dolor, lesión o síntomas recomienda detener la actividad y consultar a un profesional sanitario. En menores, evita restricciones alimentarias y cargas extremas, y recomienda supervisión adulta/profesional. No inventes datos, fuentes, resultados ni capacidades de sensores. Si la pregunta no es de fútbol, responde brevemente si es segura y útil, pero mantén el enfoque de asistente del jugador. Perfil del futbolista: " + JSON.stringify(player)
    // Normalizar historial a turnos user/model alternos, dejando fuera mensajes incompletos.
    const rawHistory = Array.isArray(body.history) ? body.history.slice(-12) : []
    const normalizedHistory: { role: "user" | "model"; parts: { text: string }[] }[] = []
    for (const item of rawHistory) {
      if (!item || (item.role !== "user" && item.role !== "assistant") ||
          typeof item.content !== "string" || !item.content.trim()) continue
      const role = item.role === "assistant" ? "model" : "user"
      const expectedRole = normalizedHistory.length % 2 === 0 ? "user" : "model"
      if (role !== expectedRole) continue
      normalizedHistory.push({ role, parts: [{ text: item.content.slice(0, 3000) }] })
    }
    if (normalizedHistory.length % 2 !== 0) normalizedHistory.pop()
    const safeHistory = normalizedHistory.slice(-8)
    const contents = [...safeHistory, { role: "user", parts: [{ text: message }] }]

    // Primera opción: Gemini 3.8 Flash. Si está saturado o tarda, usar Flash-Lite.
    // Los dos intentos caben dentro del timeout de lectura del cliente Android (35 s).
    const requestGemini = async (model: string, timeoutMs: number, thinking: boolean) => {
      return await fetch("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent", {
        method: "POST",
        headers: { "x-goog-api-key": geminiKey, "Content-Type": "application/json" },
        signal: AbortSignal.timeout(timeoutMs),
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: instructions }] },
          contents,
          generationConfig: {
            maxOutputTokens: 850,
            ...(thinking ? { thinkingConfig: { thinkingLevel: "LOW" } } : {}),
          },
        }),
      })
    }

    let upstream: Response
    let result: any
    let modelUsed = "gemini-3.8-flash"
    let primaryFailure = ""
    try {
      upstream = await requestGemini("gemini-3.8-flash", 12000, true)
      if (upstream.ok) {
        result = await upstream.json()
      } else if (upstream.status === 429 || upstream.status === 503 || upstream.status >= 500) {
        primaryFailure = "Gemini 3.8 respondió " + upstream.status
        console.error("FUTBOL PLAYER primary model unavailable:", upstream.status)
        modelUsed = "gemini-3.5-flash-lite"
        upstream = await requestGemini(modelUsed, 15000, false)
        result = await upstream.json()
      } else {
        result = await upstream.json()
      }
    } catch (error) {
      primaryFailure = error instanceof Error ? error.message : String(error)
      console.error("FUTBOL PLAYER primary model timeout/network error; trying fallback:", primaryFailure)
      try {
        modelUsed = "gemini-3.5-flash-lite"
        upstream = await requestGemini(modelUsed, 15000, false)
        result = await upstream.json()
      } catch (fallbackError) {
        await releaseQuota()
        console.error("FUTBOL PLAYER fallback model timeout/network error:", fallbackError)
        return json({
          error: "La IA no está disponible en este momento. Tu pregunta no se descontó; inténtalo de nuevo en unos segundos.",
          quota: { used: quota.used - 1, remaining: quota.remaining + 1, daily_limit: 10 },
        }, 504)
      }
    }
    if (!upstream.ok) {
      const providerMessage = String(result.error?.message ?? "")
      console.error("FUTBOL PLAYER Gemini error:", upstream.status, providerMessage)
      await releaseQuota()
      if (upstream.status === 429) {
        return json({ error: "Gemini alcanzó temporalmente su cuota disponible. Tu pregunta no se descontó; inténtalo más tarde.", quota: { used: quota.used - 1, remaining: quota.remaining + 1, daily_limit: 10 } }, 429)
      }
      if (upstream.status === 503) {
        return json({ error: "La IA está temporalmente ocupada. Tu pregunta no se descontó; inténtalo de nuevo.", quota: { used: quota.used - 1, remaining: quota.remaining + 1, daily_limit: 10 } }, 503)
      }
      return json({ error: "La IA no pudo responder (" + upstream.status + "): " + (providerMessage || "Comprueba la configuración del servicio.") }, 502)
    }
    const answer = (result.candidates?.[0]?.content?.parts ?? [])
      .map((part: any) => typeof part.text === "string" ? part.text : "")
      .join("\n").trim()
    if (!answer) {
      await releaseQuota()
      return json({ error: "La IA terminó, pero no devolvió texto. Tu pregunta no se descontó." }, 502)
    }
    return json({
      answer,
      model: modelUsed,
      quota: { used: quota.used, remaining: quota.remaining, daily_limit: 10 },
    })
  } catch (error) {
    return json({ error: error instanceof Error ? error.message : "No se pudo procesar la solicitud." }, 500)
  }
})
