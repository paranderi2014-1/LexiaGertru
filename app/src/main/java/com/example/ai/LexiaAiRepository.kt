package com.example.ai

import android.util.Log
import com.example.data.local.RagSearchResult
import com.example.data.remote.ChatMessage
import com.example.legal.ParaguayLegalCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class LegalAiMode(val label: String, val modelId: String, val badge: String) {
    STANDARD_SEARCH("Rápido + Web PY", "gemini-4-hydrogen", "Search Grounding"),
    DEEP_REASONING("Análisis Profundo", "gemini-4-carbon", "Thinking High"),
    VOICE_LIVE("Voz Live PY", "gemini-3.8-live", "Live Conversacional")
}

data class ParsedVoiceIntent(
    val actionType: String, // "CREATE_TASK" | "LEGAL_QUERY"
    val titulo: String,
    val detalle: String,
    val categoria: String,
    val fuero: String,
    val daysOffset: Int
)

data class AiStreamChunk(
    val accumulatedText: String,
    val modelUsed: String,
    val extractedCitations: List<String>,
    val isComplete: Boolean
)

class LexiaAiRepository {

    companion object {
        private const val TAG = "LexiaAiRepo"
        private const val TIMEOUT_MS = 60_000L

        private val PARAGUAY_SYSTEM_INSTRUCTION = """
            Eres LexIAParaguay (www.lexiapy.com), asistente jurídico de élite especializado exclusivamente en el ordenamiento jurídico vigente de la República del Paraguay.
            Reglas obligatorias de precisión jurídica:
            1. Responde siempre en castellano jurídico paraguayo claro, técnico y estructurado.
            2. Cita expresamente los artículos, números de ley, códigos (Constitución Nacional 1992, Código Civil Ley 1183/85, CPC Ley 1337/88, CP Ley 1160/97, CPP Ley 1286/98, Código del Trabajo Ley 213/93, Código de la Niñez Ley 1680/01, Ley 1376/88, Acordadas CSJ) y distingue entre derecho vigente y doctrina/jurisprudencia.
            3. Referencia siempre las fuentes oficiales verificables de Paraguay cuando corresponda:
               - https://www.bacn.gov.py/leyes-paraguayas (BACN)
               - https://www.pj.gov.py/ (Poder Judicial)
               - https://www.csj.gov.py/portal y https://www.csj.gov.py/legislacion/
               - https://www.csj.gov.py/jurisprudencia/ y https://www.csj.gov.py/gestion/
            4. Si un dato procesal requiere verificación de acordadas recientes o estado de causa, indícalo explícitamente y no inventes números de ley ni sentencias.
            5. Mantén coherencia absoluta con el contexto histórico resumido y los documentos RAG provistos.
        """.trimIndent()
    }

    // 1. Modelo general con Google Search Grounding (gemini-4-hydrogen)
    private val searchGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content { text(PARAGUAY_SYSTEM_INSTRUCTION) }
        )
    }

    // 2. Modelo de razonamiento jurídico profundo (gemini-4-carbon + ThinkingLevel.HIGH)
    private val deepReasoningModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = content { text(PARAGUAY_SYSTEM_INSTRUCTION) }
        )
    }

    // 3. Modelo con Google Maps Grounding para Sedes Judiciales (gemini-4-hydrogen)
    private val mapsGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleMaps()),
            systemInstruction = content {
                text("Eres el localizador oficial de sedes judiciales, juzgados y tribunales de la República del Paraguay para LexIAParaguay. Responde siempre en castellano con direcciones, circunscripciones y recomendaciones de acceso verificables.")
            }
        )
    }

    // 4. Modelo rápido para expansión predictiva y resumen de contexto largo (gemini-3.1-flash-lite)
    private val fastLiteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite",
            systemInstruction = content {
                text("Eres un motor rápido de síntesis jurídica paraguaya y clasificación de comandos de voz.")
            }
        )
    }

    // 5. Modelo estructurado JSON para comandos de voz (gemini-3.1-flash-lite + Schema.obj)
    private val voiceTaskParserModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "actionType" to Schema.enumeration(
                    values = listOf("CREATE_TASK", "LEGAL_QUERY"),
                    description = "CREATE_TASK si el usuario dicta una tarea, plazo, audiencia o recordatorio; LEGAL_QUERY si hace una pregunta jurídica."
                ),
                "titulo" to Schema.string(description = "Título breve de la tarea o consulta en castellano"),
                "detalle" to Schema.string(description = "Detalle jurídico adicional o expediente mencionado"),
                "categoria" to Schema.enumeration(
                    values = listOf("TAREA", "PLAZO", "AUDIENCIA", "ALERTA_CSJ"),
                    description = "Categoría procesal"
                ),
                "fuero" to Schema.enumeration(
                    values = listOf("CONSTITUCIONAL", "CIVIL", "PENAL", "LABORAL", "NINEZ", "ADMINISTRATIVO", "GENERAL"),
                    description = "Fuero aplicable"
                ),
                "daysOffset" to Schema.integer(description = "Días desde hoy para el vencimiento (0 para hoy, 1 para mañana, etc.)")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 6. Modelo Live API conversacional por voz (gemini-3.8-live / fallback conversacional)
    private val liveVoiceConversationalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content {
                text("$PARAGUAY_SYSTEM_INSTRUCTION\nModo Voz Live Activo: responde en máximo 3 a 4 oraciones claras, directas y naturales para ser escuchadas en voz alta sin formato markdown.")
            }
        )
    }

    fun streamLegalChat(
        userPrompt: String,
        mode: LegalAiMode,
        legalScope: String,
        rollingSummary: String?,
        recentHistory: List<ChatMessage>,
        ragContext: List<RagSearchResult>
    ): Flow<AiStreamChunk> = flow {
        val model = when (mode) {
            LegalAiMode.STANDARD_SEARCH -> searchGroundedModel
            LegalAiMode.DEEP_REASONING -> deepReasoningModel
            LegalAiMode.VOICE_LIVE -> liveVoiceConversationalModel
        }

        val historyContents = buildList<Content> {
            if (!rollingSummary.isNullOrBlank()) {
                add(content("user") {
                    text("CONTEXTO ACUMULADO DE CONVERSACIÓN LARGA (Dossier previo):\n$rollingSummary")
                })
                add(content("model") {
                    text("Comprendido. Mantendré plena continuidad jurídica con los hechos, normas y conclusiones previas.")
                })
            }
            recentHistory.takeLast(10).forEach { msg ->
                val role = if (msg.sender == "MODEL") "model" else "user"
                add(content(role) { text(msg.text) })
            }
        }

        val ragBlock = if (ragContext.isNotEmpty()) {
            val joined = ragContext.take(4).joinToString("\n\n") { res ->
                "[${res.chunk.lawNumber} · ${res.chunk.article} · Fuero ${res.chunk.fuero}] ${res.chunk.title}: ${res.chunk.text} (Fuente: ${res.chunk.officialUrl})"
            }
            "FRAGMENTOS NORMATIVOS RECUPERADOS (RAG LOCAL VERIFICADO):\n$joined\n\n"
        } else ""

        val enrichedPrompt = """
            ÁMBITO NORMATIVO SELECCIONADO: $legalScope
            $ragBlock
            CONSULTA ACTUAL DEL USUARIO:
            $userPrompt
        """.trimIndent()

        val chat = model.startChat(history = historyContents)
        val buffer = StringBuilder()
        val foundSources = linkedSetOf<String>()

        try {
            withTimeout(TIMEOUT_MS) {
                chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        buffer.append(chunkText)
                    }
                    // Extraer referencias de grounding web si están presentes
                    chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks?.forEach { gChunk ->
                        val webTitle = gChunk.web?.title
                        val webUri = gChunk.web?.uri
                        if (!webTitle.isNullOrBlank() && !webUri.isNullOrBlank()) {
                            foundSources.add("$webTitle ($webUri)")
                        }
                    }
                    emit(
                        AiStreamChunk(
                            accumulatedText = buffer.toString(),
                            modelUsed = mode.modelId,
                            extractedCitations = extractLegalCitations(buffer.toString(), foundSources, ragContext),
                            isComplete = false
                        )
                    )
                }
            }
            val finalText = buffer.toString().ifBlank {
                "No se obtuvo respuesta del modelo en este momento. Verificá tu conexión o reintentá."
            }
            emit(
                AiStreamChunk(
                    accumulatedText = finalText,
                    modelUsed = mode.modelId,
                    extractedCitations = extractLegalCitations(finalText, foundSources, ragContext),
                    isComplete = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timeout en streamLegalChat", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error en streamLegalChat", e)
            throw e
        }
    }

    suspend fun summarizeConversationContext(
        previousSummary: String?,
        messages: List<ChatMessage>
    ): String? {
        if (messages.size < 6) return previousSummary
        return try {
            val transcript = messages.takeLast(12).joinToString("\n") {
                "${it.sender}: ${it.text.take(400)}"
            }
            val prompt = """
                Actualizá el dossier jurídico compacto (máximo 180 palabras) para preservar contexto largo sin perder precisión legal.
                Resumen previo: ${previousSummary ?: "Ninguno"}
                Últimos intercambios:
                $transcript
                Incluí únicamente: Hechos/Caso, Normativa paraguaya citada (artículos y leyes), y Puntos jurídicos pendientes.
            """.trimIndent()
            val response = withTimeout(30_000L) {
                fastLiteModel.generateContent(prompt)
            }
            response.text?.trim()?.take(3800) ?: previousSummary
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo comprimir contexto largo", e)
            previousSummary
        }
    }

    suspend fun parseVoiceCommandToTask(spokenText: String): Result<ParsedVoiceIntent> {
        return try {
            val response = withTimeout(30_000L) {
                voiceTaskParserModel.generateContent(
                    "Analizá este comando de voz en castellano de un abogado o estudiante en Paraguay y clasificalo:\n\"$spokenText\""
                )
            }
            val raw = response.text ?: throw IllegalStateException("Respuesta vacía del analizador de voz.")
            val json = JSONObject(raw)
            Result.success(
                ParsedVoiceIntent(
                    actionType = json.optString("actionType", "LEGAL_QUERY"),
                    titulo = json.optString("titulo", spokenText.take(80)),
                    detalle = json.optString("detalle", spokenText),
                    categoria = json.optString("categoria", "TAREA"),
                    fuero = json.optString("fuero", "GENERAL"),
                    daysOffset = json.optInt("daysOffset", 0).coerceIn(0, 365)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error clasificando comando de voz", e)
            Result.failure(e)
        }
    }

    suspend fun expandPredictiveQuery(partialQuery: String): List<String> {
        if (partialQuery.trim().length < 4) return emptyList()
        return try {
            val response = withTimeout(15_000L) {
                fastLiteModel.generateContent(
                    "Dame exactamente 3 consultas jurídicas breves de autocompletado en derecho paraguayo para: \"$partialQuery\". Una por línea, sin numeración."
                )
            }
            response.text.orEmpty()
                .lines()
                .map { it.trim().removePrefix("-").removePrefix("•").trim() }
                .filter { it.length in 6..90 }
                .take(3)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun queryCourtsWithMapsGrounding(query: String): Result<String> {
        return try {
            val response = withTimeout(45_000L) {
                mapsGroundedModel.generateContent(
                    "Consulta sobre sedes judiciales, juzgados o tribunales en Paraguay: $query. Indicá dirección exacta, circunscripción judicial y recomendaciones prácticas."
                )
            }
            val text = response.text
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("Sin respuesta de Maps Grounding."))
            } else {
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error en queryCourtsWithMapsGrounding", e)
            Result.failure(e)
        }
    }

    private fun extractLegalCitations(
        text: String,
        groundingSources: Set<String>,
        ragContext: List<RagSearchResult>
    ): List<String> {
        val citations = linkedSetOf<String>()
        citations.addAll(groundingSources)

        val regex = Regex("""(Ley\s*N?°?\s*\d+(?:/\d+)?|Art\.?\s*\d+[\w°\-]*|Acordada\s*N?°?\s*\d+(?:/\d+)?|Constitución\s+Nacional)""", RegexOption.IGNORE_CASE)
        regex.findAll(text).take(6).forEach { match ->
            citations.add("Ref: ${match.value.trim()}")
        }

        ragContext.take(3).forEach { res ->
            if (text.contains(res.chunk.lawNumber.take(6), ignoreCase = true) ||
                text.contains(res.chunk.article.take(6), ignoreCase = true)
            ) {
                citations.add("${res.chunk.lawNumber} · ${res.chunk.article} (${res.chunk.officialUrl})")
            }
        }

        // Si menciona portales oficiales del catálogo, agregarlos como verificación
        ParaguayLegalCatalog.officialPortals.forEach { portal ->
            if (text.contains("bacn", ignoreCase = true) && portal.id == "bacn") {
                citations.add("${portal.title} -> ${portal.url}")
            } else if (text.contains("csj", ignoreCase = true) && portal.id == "csj_portal") {
                citations.add("${portal.title} -> ${portal.url}")
            }
        }

        return citations.take(12)
    }
}
