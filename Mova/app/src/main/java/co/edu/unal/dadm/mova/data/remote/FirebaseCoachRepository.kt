package co.edu.unal.dadm.mova.data.remote

import android.util.Log
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachErrorKind
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import co.edu.unal.dadm.mova.domain.model.MessageRole
import co.edu.unal.dadm.mova.domain.repository.CoachRepository
import co.edu.unal.dadm.mova.domain.repository.PlacesRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.IOException

/**
 * Coach real: Gemini por Firebase AI Logic (Gemini Developer API), con streaming y la herramienta
 * de gimnasios (§6.1). Requiere activar AI Logic en la consola de Firebase (§6.4).
 */
class FirebaseCoachRepository(
    private val placesRepository: PlacesRepository,
    private val model: GenerativeModel = defaultModel()
) : CoachRepository {

    override fun stream(context: String, history: List<ChatMessage>, userText: String): Flow<CoachEvent> = flow {
        val chat = model.startChat(history.map { it.toContent() })
        val prompt = content(role = "user") {
            if (context.isNotBlank()) text(context)
            text(userText)
        }

        val calls = mutableListOf<FunctionCallPart>()
        var emittedText = false
        chat.sendMessageStream(prompt).collect { response ->
            response.text?.takeIf { it.isNotEmpty() }?.let {
                emittedText = true
                emit(CoachEvent.TextDelta(it))
            }
            calls += response.functionCalls
        }

        val call = calls.firstOrNull { it.name == CoachConfig.FIND_GYMS }
        if (call != null) {
            val limit = call.args["limite"]?.jsonPrimitive?.intOrNull?.coerceIn(1, 5) ?: CoachConfig.DEFAULT_GYMS
            val gyms = placesRepository.observeGyms().first().take(limit)
            emit(CoachEvent.GymSuggestion(gyms))
            val payload = buildJsonObject {
                put("gimnasios", buildJsonArray {
                    gyms.forEach { gym ->
                        add(buildJsonObject {
                            put("nombre", gym.name)
                            put("direccion", gym.address)
                        })
                    }
                })
            }
            // La Gemini API solo acepta los roles user y model; la respuesta de la herramienta va como user.
            val functionResponse = content(role = "user") { part(FunctionResponsePart(CoachConfig.FIND_GYMS, payload)) }
            var separated = !emittedText
            chat.sendMessageStream(functionResponse).collect { response ->
                response.text?.takeIf { it.isNotEmpty() }?.let {
                    if (!separated) {
                        emit(CoachEvent.TextDelta("\n\n"))
                        separated = true
                    }
                    emit(CoachEvent.TextDelta(it))
                }
            }
        }
        emit(CoachEvent.Done)
    }.catch { e ->
        Log.w("FirebaseCoach", "Gemini request failed", e)
        emit(CoachEvent.Error(e.toErrorKind()))
    }

    private fun ChatMessage.toContent(): Content =
        content(role = if (role == MessageRole.USER) "user" else "model") { text(text) }

    private companion object {
        /**
         * La herramienta lleva un parámetro opcional `limite` porque la API rechaza declaraciones de
         * tipo OBJECT con `properties` vacío. Sin él se devuelven [CoachConfig.DEFAULT_GYMS] gimnasios.
         */
        val findGyms = FunctionDeclaration(
            name = CoachConfig.FIND_GYMS,
            description = "Devuelve los gimnasios cercanos al usuario, con nombre y dirección.",
            parameters = mapOf("limite" to Schema.integer("Cuántos gimnasios devolver, de 1 a 5")),
            optionalParameters = listOf("limite")
        )

        fun defaultModel(): GenerativeModel =
            // AI Logic solo acepta tokens de App Check de uso limitado.
            Firebase.ai(backend = GenerativeBackend.googleAI(), useLimitedUseAppCheckTokens = true).generativeModel(
                modelName = CoachConfig.MODEL,
                systemInstruction = content { text(CoachConfig.SYSTEM_PROMPT) },
                tools = listOf(Tool.functionDeclarations(listOf(findGyms)))
            )
    }
}

internal fun Throwable.toErrorKind(): CoachErrorKind = when {
    this is PromptBlockedException || this is ResponseStoppedException -> CoachErrorKind.BLOCKED
    this is QuotaExceededException -> CoachErrorKind.QUOTA
    this is RequestTimeoutException || generateSequence(this) { it.cause }.any { it is IOException } -> CoachErrorKind.NETWORK
    else -> CoachErrorKind.UNKNOWN
}
