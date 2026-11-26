package com.datalink.savemorre.data.api

import com.datalink.savemorre.BuildConfig
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ── Groq request/response models ─────────────────────────────────────────────
@Serializable data class GroqMessage(val role: String, val content: String)
@Serializable data class GroqRequest(
    // llama-3.3-70b-versatile was decommissioned by Groq. Migrated to openai/gpt-oss-120b,
    // which Groq lists as a production model (qwen/qwen3.6-27b, the other migration target
    // Groq suggests, is marked preview-only and not recommended for production use).
    val model: String = "openai/gpt-oss-120b",
    val messages: List<GroqMessage>,
    @SerialName("max_tokens") val maxTokens: Int = 512,
    val temperature: Double = 0.7,
    // gpt-oss supports variable reasoning effort (low/medium/high). "low" keeps responses
    // fast for a chat-style feature — the project's own requirements call for AI replies
    // within 5 seconds, and higher effort trades latency for depth this app doesn't need.
    @SerialName("reasoning_effort") val reasoningEffort: String = "low"
)
@Serializable data class GroqChoice(val message: GroqMessage)
@Serializable data class GroqResponse(val choices: List<GroqChoice> = emptyList())

// Groq's error responses look like {"error": {"message": "...", "type": "...", "code": "..."}}
// and have no "choices" field at all — this model captures that shape so we can read it
// instead of crashing trying to decode it as GroqResponse.
@Serializable data class GroqErrorBody(val error: GroqErrorDetail? = null)
@Serializable data class GroqErrorDetail(
    val message: String? = null,
    val type: String? = null,
    val code: String? = null
)

/** Thrown for any Groq call that didn't come back with a usable answer. Message is safe to show to the user. */
class GroqApiException(message: String) : Exception(message)

// ── Groq HTTP Client ──────────────────────────────────────────────────────────
object GroqClient {
    // encodeDefaults = true is required here: GroqRequest.model has a default value,
    // and kotlinx.serialization drops default-valued properties from the *outgoing*
    // JSON unless this is set — which was silently sending requests with no "model"
    // field at all.
    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

    private val httpClient = HttpClient(Android) {
        install(ContentNegotiation) {
            json(jsonParser)
        }
        install(Logging) { level = LogLevel.NONE }
    }

    suspend fun chat(
        systemPrompt: String,
        messages: List<GroqMessage>,
        maxTokens: Int = 512
    ): String {
        val allMessages = mutableListOf(GroqMessage("system", systemPrompt))
        allMessages.addAll(messages)

        val httpResponse = try {
            httpClient.post("https://api.groq.com/openai/v1/chat/completions") {
                headers { append(HttpHeaders.Authorization, "Bearer ${BuildConfig.GROQ_API_KEY}") }
                contentType(ContentType.Application.Json)
                setBody(GroqRequest(messages = allMessages, maxTokens = maxTokens))
            }
        } catch (e: Exception) {
            // Network failure (no internet, DNS, timeout, etc.)
            throw GroqApiException("Couldn't reach the AI service. Check your connection and try again.")
        }

        val bodyText = httpResponse.bodyAsText()

        if (!httpResponse.status.isSuccess()) {
            // Groq sent back an error payload (bad key, rate limit, invalid model, etc.)
            // — this is the shape that used to crash the app, so parse it safely instead.
            val friendlyMessage = try {
                val errorBody = jsonParser.decodeFromString<GroqErrorBody>(bodyText)
                errorBody.error?.message ?: "AI service error (${httpResponse.status.value})."
            } catch (e: Exception) {
                "AI service error (${httpResponse.status.value})."
            }
            throw GroqApiException(friendlyMessage)
        }

        val response = try {
            jsonParser.decodeFromString<GroqResponse>(bodyText)
        } catch (e: Exception) {
            throw GroqApiException("Got an unexpected response from the AI service. Please try again.")
        }

        return response.choices.firstOrNull()?.message?.content
            ?: "Sorry, I could not get a response."
    }

    suspend fun parseExpense(text: String, categories: List<String>): Triple<Double?, String?, String?> {
        val prompt = """Parse this expense description. Return ONLY valid JSON:
{"amount": number_or_null, "description": "string", "category": "string_or_null"}

Available categories: ${categories.joinToString(", ")}
User typed: "$text"

Examples:
"Spent 60 cedis on fuel" → {"amount":60,"description":"Fuel","category":"Transport"}
"bought rice for 45" → {"amount":45,"description":"Rice","category":"Food"}"""

        return try {
            val raw = chat("You are an expense parser. Return only JSON.", listOf(GroqMessage("user", prompt)), 150)
            val cleaned = raw.replace("```json", "").replace("```", "").trim()
            val parsed  = jsonParser.decodeFromString<ParsedExpense>(cleaned)
            Triple(parsed.amount, parsed.description, parsed.category)
        } catch (e: Exception) {
            Triple(null, null, null)
        }
    }
}

@Serializable
private data class ParsedExpense(
    val amount: Double? = null,
    val description: String? = null,
    val category: String? = null
)