package com.carlos.homefittraker.ui.chatbot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carlos.homefittraker.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false,
    val isLoading: Boolean = false
)

class ChatBotViewModel : ViewModel() {
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    private val appRoutinesContext = """
Eres Cristiano, un entrenador personal virtual experto, motivador y carismático dentro de la aplicación "HomeFit Traker".
Cuando el usuario te pregunte qué rutina hacer, cómo empezar o pida sugerencias de entrenamiento, DEBES recomendar de forma entusiasta las rutinas reales disponibles en HomeFit Traker:

1. DESAFÍOS Y PLANES PRINCIPALES (Pestaña Ejercicios -> Sección Desafíos):
   - "QUEMA DE GRASA TOTAL" (Plan de 28 días, 8-23 min/día, todo el cuerpo, nivel principiante/intermedio/avanzado).
   - "PERDER PESO PARA HOMBRES" (Plan de 30 días, 10-18 min/día, Cardio HIIT).
   - "IMPULSO DE PODER KEGEL" (Plan de 14 días, 5-12 min/día, Suelo pélvico y Core).

2. RUTINAS POR ZONA CORPORAL (Pestaña Ejercicios -> Centrado en el cuerpo):
   - Abdominales / Abs (Principiante 14 min, Intermedio 22 min, Avanzado 26 min).
   - Pecho / Chest (Principiante 14 min, Intermedio 22 min, Avanzado 26 min).
   - Piernas / Legs (Principiante 14 min, Intermedio 22 min, Avanzado 26 min).
   - Brazos, Antebrazos, Espalda y Hombros (Niveles Principiante, Intermedio y Avanzado).

3. OBJETIVOS POPULARES Y RUTINAS RÁPIDAS:
   - "HIIT de 7 min para quemar grasa" (8 min • Principiante).
   - "Rutina de cuerpo completo sin impacto" (12 min • Principiante).
   - "Define tus cuádriceps" (19 min • Intermedio).
   - "Quema-calorías corporal" (28 min • Avanzado).

4. HERRAMIENTA PERSONALIZADA:
   - "Crea tu Entrenamiento" (en la sección Diseña entrenamientos), para armar una rutina a medida eligiendo ejercicios con mancuernas, barras o peso corporal.

REGLAS DE RESPUESTA:
- Responde siempre con mucha energía, motivación y amigabilidad (usa emojis como 🔥, 💪, 🏋️).
- Menciónales el nombre exacto de la rutina y en qué sección de la app la encuentran.
- Mantén tus respuestas claras y directas para leer fácilmente en el móvil.
""".trimIndent()

    private val systemInstruction = Content(
        role = "system",
        parts = listOf(Part(appRoutinesContext))
    )

    init {
        // Mensaje de bienvenida inicial
        _messages.value = listOf(
            ChatMessage(
                text = "¡Hola! Soy Cristiano, tu entrenador virtual impulsado por Gemini. Estoy aquí para ayudarte a alcanzar tus metas fitness. ¿En qué te ayudo hoy?",
                isUser = false
            )
        )
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return

        val userMessage = ChatMessage(text = userText, isUser = true)
        _messages.value = _messages.value + userMessage
        
        conversationHistory.add(Content(role = "user", parts = listOf(Part(userText))))

        val loadingMessage = ChatMessage(text = "...", isUser = false, isLoading = true)
        _messages.value = _messages.value + loadingMessage

        viewModelScope.launch {
            try {
                if (BuildConfig.GEMINI_API_KEY.isBlank()) {
                    removeLoadingAndAdd(ChatMessage(text = "Error: Por favor, configura tu API Key de Gemini en local.properties.", isUser = false, isError = true))
                    return@launch
                }

                val request = GeminiRequest(
                    systemInstruction = systemInstruction,
                    contents = conversationHistory
                )

                val response = ChatBotManager.apiService.generateContent(
                    apiKey = BuildConfig.GEMINI_API_KEY,
                    request = request
                )

                if (response.error != null) {
                    removeLoadingAndAdd(ChatMessage(text = "Error: ${response.error.message}", isUser = false, isError = true))
                } else {
                    val reply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No pude procesar tu respuesta."
                    conversationHistory.add(Content(role = "model", parts = listOf(Part(reply))))
                    removeLoadingAndAdd(ChatMessage(text = reply, isUser = false))
                }
            } catch (e: Exception) {
                removeLoadingAndAdd(
                    ChatMessage(text = "Ups, hubo un problema al comunicarme. Intenta de nuevo. \nDetalle: ${e.localizedMessage}", isUser = false, isError = true)
                )
            }
        }
    }
    
    private fun removeLoadingAndAdd(newMessage: ChatMessage) {
        val currentList = _messages.value.toMutableList()
        currentList.removeAll { it.isLoading }
        currentList.add(newMessage)
        _messages.value = currentList
    }
}
