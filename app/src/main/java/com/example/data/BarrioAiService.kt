package com.example.data

import android.util.Log
import com.example.model.AiAssistantIntent
import com.example.model.CityId
import com.example.model.ServiceCategory
import com.example.model.ServiceModality
import com.example.model.VehicleType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "BarrioAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class BarrioAiService {

    private val intentSchema = Schema.obj(
        properties = mapOf(
            "category" to Schema.enumeration(
                values = ServiceCategory.entries.map { it.name } + "NONE",
                description = "Matched service category enum or NONE if unclear"
            ),
            "modality" to Schema.enumeration(
                values = ServiceModality.entries.map { it.name } + "NONE",
                description = "Matched service modality enum or NONE"
            ),
            "originNeighborhood" to Schema.string(
                description = "Origin or service neighborhood name from the active city, or empty string if unspecified"
            ),
            "destinationNeighborhood" to Schema.string(
                description = "Destination neighborhood for point-to-point flete/porte, or empty string if not applicable"
            ),
            "vehicleType" to Schema.enumeration(
                values = VehicleType.entries.map { it.name } + "NONE",
                description = "Recommended vehicle type for fletes or NONE"
            ),
            "urgentMode" to Schema.boolean(
                description = "True if user requests immediate, urgent, or today 24h dispatch"
            ),
            "helpersCount" to Schema.integer(
                description = "Recommended loading helpers between 0 and 4"
            ),
            "assistantReply" to Schema.string(
                description = "Warm, concise response in natural Spanish (Rioplatense voseo for Buenos Aires, Castellano for Madrid) summarizing the parsed request and next step."
            ),
            "confidenceNote" to Schema.string(
                description = "Short 3-6 word chip label summarizing what was detected (e.g., 'Flete · Utilitario · Urgente')"
            )
        )
    )

    private fun buildSystemInstruction() = content {
        text(
            """
            Sos el asistente inteligente de Vuelta Manzana, una plataforma de comercios locales, ofertas del día, fletes y oficios de barrio en Buenos Aires y Madrid.
            Analizá el pedido en lenguaje natural del usuario y devolvé exclusivamente el JSON estructurado según el esquema.
            - Si la ciudad activa es Buenos Aires, redactá assistantReply con español rioplatense natural y cercano (voseo: "te filtré", "podés pedir").
            - Si la ciudad activa es Madrid, redactá assistantReply con español peninsular natural y cercano ("te he filtrado", "puedes pedir").
            - Mapeá sinónimos locales: "pan", "medialunas", "facturas", "café", "croissant", "obrador" -> PANADERIA; "fruta", "verdura", "bolsón", "orgánico", "huerta" -> VERDULERIA; "dietética", "queso", "almacén", "frutos secos", "ultramarinos", "despensa" -> ALMACEN; "llaves", "tornillos", "herramienta", "lámpara LED", "repuesto" -> FERRETERIA; "porte", "mudanza", "llevar sillón", "traslado" -> FLETE; "fontanero", "caño", "pérdida", "termotanque" -> PLOMERIA; "cortocircuito", "térmica", "disyuntor" -> ELECTRICIDAD; "cerradura", "puerta trabada" -> CERRAJERIA; "split", "gas aire" -> AIRE_ACONDICIONADO.
            - Si menciona llevar heladera/sillón/mudanza 2 ambientes, sugerí FURGON y helpersCount >= 1. Si son cajas chicas o trámite, MOTO_CARGO o UTILITARIO.
            - Usá únicamente barrios válidos de la lista provista en el prompt cuando coincidan; si no menciona barrio, dejá el campo vacío "".
            """.trimIndent()
        )
    }

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = intentSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = buildSystemInstruction()
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction()
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun parseServiceIntent(
        query: String,
        cityId: CityId
    ): AiAssistantIntent {
        val neighborhoodsList = CityDatasets.neighborhoodsFor(cityId).joinToString(", ") { it.name }
        val prompt = """
            Ciudad activa: ${cityId.displayName} (${cityId.countryLabel}, moneda ${cityId.currencyCode})
            Barrios disponibles: $neighborhoodsList
            Pedido del usuario: "$query"
        """.trimIndent()

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("El asistente devolvió una respuesta vacía.")
        }

        val json = JSONObject(rawJson)
        val catRaw = json.optString("category", "NONE")
        val modRaw = json.optString("modality", "NONE")
        val vehRaw = json.optString("vehicleType", "NONE")
        val originRaw = json.optString("originNeighborhood", "").trim()
        val destRaw = json.optString("destinationNeighborhood", "").trim()

        val matchedOrigin = CityDatasets.findNeighborhood(cityId, originRaw)?.name
        val matchedDest = CityDatasets.findNeighborhood(cityId, destRaw)?.name

        return AiAssistantIntent(
            rawQuery = query,
            category = if (catRaw == "NONE") null else ServiceCategory.fromRaw(catRaw),
            modality = if (modRaw == "NONE") null else ServiceModality.fromRaw(modRaw),
            originNeighborhood = matchedOrigin,
            destinationNeighborhood = matchedDest,
            vehicleType = if (vehRaw == "NONE") null else VehicleType.fromRaw(vehRaw),
            urgentMode = json.optBoolean("urgentMode", false),
            helpersCount = json.optInt("helpersCount", 0).coerceIn(0, 4),
            assistantReply = json.optString(
                "assistantReply",
                "Listo, filtramos los profesionales más cercanos para tu pedido."
            ),
            confidenceNote = json.optString("confidenceNote", "Búsqueda interpretada por IA")
        )
    }
}
