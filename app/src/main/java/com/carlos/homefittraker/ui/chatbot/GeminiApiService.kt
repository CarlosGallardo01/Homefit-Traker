package com.carlos.homefittraker.ui.chatbot

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

// Models for Gemini REST API
data class GeminiRequest(
    val systemInstruction: Content? = null,
    val contents: List<Content>
)

data class Content(
    val role: String, // "user" or "model" or "system"
    val parts: List<Part>
)

data class Part(
    val text: String
)

data class GeminiResponse(
    val candidates: List<Candidate>? = null,
    val error: GeminiError? = null
)

data class Candidate(
    val content: Content
)

data class GeminiError(
    val message: String,
    val code: Int
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash-lite:generateContent")
    suspend fun generateContent(
        @Header("x-goog-api-key") apiKey: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: GeminiRequest
    ): GeminiResponse
}
