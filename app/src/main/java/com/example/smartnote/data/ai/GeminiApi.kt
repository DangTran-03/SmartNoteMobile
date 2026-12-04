package com.example.smartnote.data.ai

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generate(
        @Header("x-goog-api-key") apiKey: String,
        @Path("model") model: String,
        @Body body: GenerateRequest
    ): GenerateResponse
}

// Các kiểu dưới đây khớp tên trường JSON của Gemini. Trường phía phản hồi để nullable
// vì Gson không chạy hàm khởi tạo Kotlin nên trường thiếu sẽ là null.
data class Part(val text: String? = null)
data class Content(val role: String? = null, val parts: List<Part>? = null)
data class GenerationConfig(
    val temperature: Double? = null,
    val maxOutputTokens: Int? = null,
    val responseMimeType: String? = null
)
data class GenerateRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null,
    val generationConfig: GenerationConfig? = null
)
data class Candidate(val content: Content? = null, val finishReason: String? = null)
data class PromptFeedback(val blockReason: String? = null)
data class GenerateResponse(
    val candidates: List<Candidate>? = null,
    val promptFeedback: PromptFeedback? = null
)