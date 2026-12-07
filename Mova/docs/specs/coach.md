# Spec — Módulo Coach de IA (Uplift)

**App:** Mova · **Curso:** DADM 2026-II, grupo 6 · **Estado:** borrador para revisión (2026-12-06)

## 1. Resumen

Uplift es un coach de fitness y nutrición conversacional. El usuario escribe o dicta una pregunta y recibe una respuesta en streaming, generada por Gemini a través de **Firebase AI Logic** (Gemini Developer API, plan Spark sin facturación). El coach conoce el perfil del usuario y lo que comió e hizo hoy, así que sus respuestas se basan en el día real del usuario y no son genéricas.

Las conversaciones se guardan solo en Room (dispositivo). El historial permite archivar, restaurar y eliminar chats.

El esqueleto del repositorio ya reserva las clases del módulo (pantallas, ViewModels, entidades, DAO, repositorios y casos de uso) con un `// TODO`. Este spec define qué va dentro de cada una.

## 2. Funcionalidades

| # | Funcionalidad | Qué hace el usuario | Pantalla / clase | Mockup |
|---|---|---|---|---|
| C1 | Intro del coach | Ve la presentación de Uplift y pulsa «Empezar» (solo la primera vez) | `CoachIntroScreen` | iPhone 13 mini 24/25 |
| C2 | Chat con streaming | Escribe un mensaje y ve la respuesta aparecer mientras se genera | `ChatScreen` | Screen 3 |
| C3 | Contexto del día | Recibe respuestas que usan su perfil, su ingesta y su actividad de hoy | `BuildCoachContextUseCase` | — |
| C4 | Chips de sugerencias | Toca una pregunta rápida en un chat vacío | `ChatScreen` | Screen 3 |
| C5 | Voz a texto | Dicta el mensaje con el micrófono; el texto queda en el campo para revisar | `VoiceInputButton` | Screen 3 |
| C6 | Sugerencia de gimnasios | Pregunta dónde entrenar y ve una tarjeta con gimnasios cercanos que abre la ruta | `GymSuggestionCard` | Screen 3 |
| C7 | Historial | Ve sus chats en pestañas IA / Archivados / Eliminados; reabre, archiva, restaura o elimina | `ChatHistoryScreen` | CFA 18 |

## 3. Reglas de negocio

- **Título del chat.** Es el primer mensaje del usuario truncado a 40 caracteres (con «…» si se corta).
- **Historial enviado al modelo.** Solo los últimos 20 mensajes del chat, para acotar costo y latencia.
- **Contexto.** Se toma una foto (`first()`) al enviar cada mensaje; no se observa continuamente.
- **Guardado de la respuesta.** La respuesta del asistente se guarda en Room **una sola vez**, al terminar el stream. Los fragmentos intermedios solo viven en el `UiState`.
- **Respuesta cancelada.** Si el usuario sale de la pantalla a mitad del stream, la respuesta parcial se descarta.
- **Fallo.** Si el modelo falla, el mensaje del usuario queda con estado `FAILED` y se puede reintentar; reintentar reenvía el mismo texto y pasa el mensaje a `SENT`.
- **Eliminar.** Es un soft delete (`ChatState.DELETED`). Desde la pestaña Eliminados se puede borrar definitivamente (borra el chat y sus mensajes).
- **Intro.** Se muestra solo hasta que el usuario pulsa «Empezar»; el flag `coachIntroSeen` se guarda en DataStore.
- **Seguridad.** El coach no da diagnósticos médicos; ante síntomas, recomienda consultar a un profesional. La intro muestra el aviso «Uplift no reemplaza el consejo médico».

## 4. Datos

### 4.1 Modelos de dominio (`domain/model`, Kotlin puro)

```kotlin
enum class MessageRole { USER, ASSISTANT }
enum class ChatState { ACTIVE, ARCHIVED, DELETED }
enum class MessageStatus { SENT, FAILED }

data class Chat(
    val id: String,            // UUID
    val title: String,
    val state: ChatState,
    val createdAt: Instant,
    val updatedAt: Instant,    // fecha del último mensaje
    val lastMessagePreview: String = ""
)

data class ChatMessage(
    val id: String,            // UUID
    val chatId: String,
    val role: MessageRole,
    val text: String,
    val status: MessageStatus = MessageStatus.SENT,
    val gymIds: List<String> = emptyList(),
    val createdAt: Instant
)

sealed interface CoachEvent {
    data class TextDelta(val text: String) : CoachEvent
    data class GymSuggestion(val gyms: List<Gym>) : CoachEvent
    data object Done : CoachEvent
    data class Error(val kind: CoachErrorKind) : CoachEvent
}
enum class CoachErrorKind { NETWORK, BLOCKED, QUOTA, UNKNOWN }
```

### 4.2 Base de datos `coach.db` (Room, versión 2)

**`chats`**: `id` (PK), `title`, `state` (texto del enum), `createdAt`, `updatedAt` (epoch millis), `lastMessagePreview`, `userId` (dueño, con índice). Los chats son de cada cuenta: `ChatRepositoryImpl` recibe el usuario con sesión y solo muestra y crea chats suyos. La migración 1→2 agrega `userId` vacío a los chats existentes, y la primera cuenta que abre el historial o crea un chat los reclama (`claimOrphans`).

**`chat_messages`**: `id` (PK), `chatId` (FK → `chats.id`, `ON DELETE CASCADE`, índice), `role`, `text`, `status`, `gymIds` (lista separada por comas; vacía si no hay), `createdAt`.

DAOs:

- `ChatDao`: `observeByState(userId, state): Flow<List<ChatEntity>>`, `claimOrphans(userId)`, ordenado por `updatedAt DESC`, `observe(id)`, `upsert`, `updateState(id, state)`, `delete(id)`.
- `ChatMessageDao`: `observeByChat(chatId): Flow<List<ChatMessageEntity>>` ordenado por `createdAt ASC`, `lastN(chatId, n)`, `insert`, `updateStatus(id, status)`.

## 5. Contratos públicos

```kotlin
interface ChatRepository {
    fun observeChats(state: ChatState): Flow<List<Chat>>
    fun observeMessages(chatId: String): Flow<List<ChatMessage>>
    suspend fun createChat(title: String): Chat
    suspend fun addMessage(message: ChatMessage)
    suspend fun recentMessages(chatId: String, limit: Int): List<ChatMessage>
    suspend fun setMessageStatus(messageId: String, status: MessageStatus)
    suspend fun setState(chatId: String, state: ChatState)
    suspend fun deletePermanently(chatId: String)
}

interface CoachRepository {
    fun stream(context: String, history: List<ChatMessage>, userText: String): Flow<CoachEvent>
}
```

Casos de uso:

- `BuildCoachContextUseCase(profileRepo, mealRepo, activityRepo, currentUserId: () -> String, today: () -> LocalDate)`: devuelve el texto de contexto (§6.2). `currentUserId` es el mismo de `NutritionContainer`.
- `SendMessageUseCase(chatRepo, coachRepo, buildContext)`: guarda el mensaje del usuario, transmite los `CoachEvent` al llamador y guarda la respuesta final o marca el fallo. Devuelve `Flow<CoachEvent>`.
- `ArchiveChatUseCase(chatRepo)`: archivar, restaurar o eliminar (soft).

### Rutas (`CoachRoutes` en `Routes.kt`, grafo en `CoachNavGraph.kt`)

| Ruta | Pantalla |
|---|---|
| `coach/intro` | `CoachIntroScreen` |
| `coach/chat?chatId={chatId}` | `ChatScreen` (`chatId` opcional: sin él, chat nuevo) |
| `coach/history` | `ChatHistoryScreen` |

El `CoachCard` del Home (`onAskCoachClick`) navega a `coach/intro` si `coachIntroSeen` es falso y a `coach/chat` si es verdadero. La `GymSuggestionCard` navega a `FitnessRoutes.directions(gymId)` (`places/gyms/{gymId}/directions`), que ya existe.

## 6. Integración con Firebase AI Logic

### 6.1 Cliente

`FirebaseCoachRepository` en `data/remote`:

```kotlin
Firebase.ai(backend = GenerativeBackend.googleAI())
    .generativeModel(
        modelName = CoachConfig.MODEL,           // "gemini-3.5-flash-lite" (2.5-flash ya no se ofrece a proyectos nuevos)
        systemInstruction = content { text(SYSTEM_PROMPT) },
        tools = listOf(Tool.functionDeclarations(listOf(findNearbyGyms)))
    )
```

- El historial se convierte en `content(role = "user" | "model")`.
- Se usa `startChat(history).sendMessageStream(...)`. Cada chunk con texto emite `TextDelta`.
- Si llega una `FunctionCallPart` con nombre `buscar_gimnasios_cercanos`, el repositorio lee `PlacesRepository.observeGyms().first().take(3)`, emite `GymSuggestion`, responde al modelo con una `FunctionResponsePart` (nombre y dirección de cada gimnasio) y sigue transmitiendo su texto.
- Errores: `IOException` u otra falta de conexión → `NETWORK`; `PromptBlockedException` o `ResponseStoppedException` por seguridad → `BLOCKED`; `QuotaExceededException` → `QUOTA`; el resto → `UNKNOWN`.

### 6.2 Contexto del día

El contexto se arma en un bloque de texto que va como primera parte del mensaje del usuario. Cada línea solo aparece si sus datos existen:

```
[Contexto del usuario]
Perfil: 28 años, 72 kg, 175 cm, objetivo: perder peso, nivel: intermedio, dieta: vegetariana
Hoy (2026-12-06): 1450 kcal consumidas · P 80 g · C 160 g · G 45 g · 3 comidas
Actividad hoy: Running 30 min, 4.2 km, 310 kcal
Últimos 7 días: 4 actividades, 3 h 10 min en total
```

Si un repositorio lanza una excepción, su línea se omite y el chat continúa.

### 6.3 Prompt de sistema

> Eres Uplift, el coach de fitness y nutrición de la app Mova. Responde en el idioma del usuario, de forma breve y accionable (máximo unas 150 palabras salvo que pida más detalle). Usa el bloque [Contexto del usuario] cuando sea relevante, sin repetirlo entero. No des diagnósticos médicos ni dosis de medicamentos; ante síntomas o lesiones, recomienda consultar a un profesional de la salud. Usa la herramienta buscar_gimnasios_cercanos solo cuando el usuario quiera entrenar fuera de casa o pregunte por lugares para entrenar.

### 6.4 Configuración (una sola vez, en la consola de Firebase)

En *Build → AI Logic → Get started*, elegir **Gemini Developer API**. No se guardan claves en el repositorio; el SDK usa la configuración de `google-services.json`.

**App Check.** Firebase exige App Check para AI Logic (en este proyecto la exigencia está en modo supervisado hasta el 21 de enero de 2027). La app lo instala en `AppCheckSetup`: proveedor de depuración en `src/debug` y Play Integrity en `src/release`, con tokens de uso limitado. Cada desarrollador registra una vez su token de depuración:

1. Ejecutar la app en debug y buscar en Logcat `DebugAppCheckProvider`: imprime `Firebase App Check debug token: …`.
2. En la consola: *App Check → Apps → Mova → ⋮ → Administrar tokens de depuración → Agregar token*, y pegarlo.
3. El token dura mientras no se desinstale la app ni se borren sus datos.

Para publicar hay que registrar Play Integrity con la huella SHA-256 de la llave de firma de release.

## 7. Presentación

### 7.1 `ChatScreen` / `ChatViewModel`

```kotlin
data class ChatUiState(
    val chatId: String? = null,
    val messages: List<ChatMessageUi> = emptyList(),
    val streamingText: String? = null,      // null = no hay respuesta en curso
    val isSending: Boolean = false,
    val input: String = "",
    val suggestions: List<String> = DEFAULT_SUGGESTIONS,  // visibles solo con el chat vacío
    val isListening: Boolean = false,
    val error: CoachErrorKind? = null
)

sealed interface ChatEvent {
    data class InputChanged(val text: String) : ChatEvent
    data object Send : ChatEvent
    data class SuggestionClicked(val text: String) : ChatEvent
    data class Retry(val messageId: String) : ChatEvent
    data class VoiceResult(val text: String) : ChatEvent
    data class ListeningChanged(val listening: Boolean) : ChatEvent
    data class GymClicked(val gymId: String) : ChatEvent
}
```

- Las sugerencias por defecto son «¿Qué ceno hoy?», «Rutina de 20 min en casa», «¿Cómo voy hoy?» y «Gimnasios cerca». Tocar una la envía directamente.
- La lista usa `reverseLayout`. La burbuja en curso muestra `streamingText` con un indicador «escribiendo…» mientras está vacía.
- Enviar está deshabilitado si `input` está vacío o `isSending` es verdadero.
- Un mensaje `FAILED` muestra «No pude responder · Reintentar».

### 7.2 Voz (`VoiceInputButton`)

Usa `SpeechRecognizer` con `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` en español (`es-CO`), no el idioma del dispositivo: con el teléfono en inglés el reconocedor transcribía mal. Pide `RECORD_AUDIO` en tiempo de ejecución. Si `SpeechRecognizer.isRecognitionAvailable` es falso, el botón no se muestra; si el permiso se niega, aparece un snackbar. El texto reconocido se pone en el campo y no se envía solo.

### 7.3 `ChatHistoryScreen` / `ChatHistoryViewModel`

- Pestañas IA (`ACTIVE`), Archivados (`ARCHIVED`) y Eliminados (`DELETED`).
- Cada fila muestra título, `lastMessagePreview` y fecha relativa. Tocarla abre `coach/chat?chatId=…`.
- El menú de cada fila ofrece: en IA, Archivar y Eliminar; en Archivados, Restaurar y Eliminar; en Eliminados, Restaurar y Eliminar definitivamente (con diálogo de confirmación).
- Si la pestaña está vacía, se usa `EmptyState`.

### 7.4 `CoachIntroScreen`

Presentación de Uplift, el aviso médico y el botón «Empezar». Al pulsarlo se guarda `coachIntroSeen = true` y se navega a `coach/chat`, quitando la intro de la pila.

### 7.5 Inyección

`CoachContainer` (DI manual, como `FitnessContainer`) crea `coach.db`, los repositorios y los casos de uso; se inicializa en `MovaApp`. Tiene un flag `useFakeCoach` (falso por defecto) que cambia `FirebaseCoachRepository` por `FakeCoachRepository`, para demos y pruebas sin red.

## 8. Dependencias de build

- Agregar `firebase-ai` al catálogo `libs.versions.toml` y a `app/build.gradle.kts`.
- Unificar el BoM de Firebase: hoy se declaran dos (`34.4.0` en el catálogo y `35.1.0` a mano). Se deja solo el del catálogo, con la versión más reciente, y `firebase-analytics` pasa al catálogo.
- Agregar `<uses-permission android:name="android.permission.RECORD_AUDIO" />` al manifiesto.

## 9. Pruebas

Unitarias, con JUnit y `kotlinx-coroutines-test`:

- `BuildCoachContextUseCaseTest`: datos completos; campos faltantes; un repositorio que lanza excepción.
- `SendMessageUseCaseTest` (con `FakeCoachRepository` y `FakeChatRepository`): guarda el mensaje del usuario y un único mensaje del asistente con el texto concatenado; guarda `gymIds` tras un `GymSuggestion`; ante `Error` marca el mensaje del usuario como `FAILED`; solo envía los últimos 20 mensajes.
- `ChatViewModelTest`: `streamingText` crece con los deltas y vuelve a `null` en `Done`; Send deshabilitado con input vacío; Retry; los chips desaparecen tras el primer mensaje.
- `ChatHistoryViewModelTest`: filtrado por pestaña; archivar, restaurar, eliminar y eliminar definitivamente.
- `ChatMappersTest`: entidad ↔ dominio, incluida la lista `gymIds` (vacía y con valores).
- `ArchitectureTest` (existente) sigue pasando: `domain` sin imports de Android ni de Firebase.

`FirebaseCoachRepository` y la voz se prueban a mano en un dispositivo.

## 10. Qué se implementará

1. Dependencias y configuración (§8).
2. Dominio: modelos, contratos y casos de uso, con sus pruebas.
3. Datos: Room (`coach.db`), mappers, `ChatRepositoryImpl`, `FakeCoachRepository`.
4. `FirebaseCoachRepository` con streaming y la herramienta de gimnasios.
5. `CoachContainer` e inicialización en `MovaApp`.
6. `ChatViewModel` + `ChatScreen` + `ChatBubble` + chips + `GymSuggestionCard`.
7. `VoiceInputButton`.
8. `ChatHistoryViewModel` + `ChatHistoryScreen`.
9. `CoachIntroScreen` + flag en DataStore.
10. Rutas, `CoachNavGraph` y conexión del `CoachCard` del Home.

## 11. Fuera de alcance

- Pantalla de estadísticas de chats (CFA 19, `ChatStatsScreen`).
- Sincronizar chats con Firestore.
- Acciones del coach sobre los datos (por ejemplo registrar una comida desde el chat).
- Contexto de sueño, hidratación o plan diario (esos módulos aún no existen).
