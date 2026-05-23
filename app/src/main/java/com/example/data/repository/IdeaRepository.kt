package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.IdeaDao
import com.example.data.model.*
import com.example.data.remote.RetrofitClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class IdeaRepository(private val ideaDao: IdeaDao) {

    val allIdeas: Flow<List<StartupIdea>> = ideaDao.getAllStartupIdeas()

    fun getIdeaById(id: Int): Flow<StartupIdea?> = ideaDao.getStartupIdeaById(id)

    suspend fun getIdeaByIdSync(id: Int): StartupIdea? = withContext(Dispatchers.IO) {
        ideaDao.getStartupIdeaByIdSync(id)
    }

    suspend fun insertIdea(idea: StartupIdea): Long = withContext(Dispatchers.IO) {
        ideaDao.insertStartupIdea(idea)
    }

    suspend fun updateIdea(idea: StartupIdea) = withContext(Dispatchers.IO) {
        ideaDao.updateStartupIdea(idea)
    }

    suspend fun deleteIdeaById(id: Int) = withContext(Dispatchers.IO) {
        ideaDao.deleteStartupIdeaById(id)
    }

    fun getChatMessages(ideaId: Int): Flow<List<ChatMessage>> = ideaDao.getChatMessages(ideaId)

    suspend fun insertChatMessage(message: ChatMessage) = withContext(Dispatchers.IO) {
        ideaDao.insertChatMessage(message)
    }

    suspend fun deleteChatForIdea(ideaId: Int) = withContext(Dispatchers.IO) {
        ideaDao.deleteChatMessagesForIdea(ideaId)
    }

    suspend fun analyzeIdea(idea: StartupIdea): BusinessAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API Key is missing or invalid. Please check the Secrets tab in AI Studio UI.")
        }

        val systemPrompt = "You are a seasoned venture capitalist, startup strategist, and market intelligence analyst."
        val mainPrompt = """
            Analyze the following startup business idea and evaluate its viability:
            
            Name: ${idea.name}
            Description: ${idea.description}
            Industry: ${idea.industry}
            Target Market: ${idea.targetMarket}
            Declared Competitors: ${idea.competitors}
            
            Return ONLY a valid JSON object matching the following structure exactly (do not include backticks, introductory text, markdown formatting, or trailing text):
            {
              "viabilityScore": integer_from_1_to_100,
              "marketTrend": "short high-level summary of relevant market trends for this sector",
              "swotStrengths": "1. First major strength\n2. Second major strength\n3. Third major strength",
              "swotWeaknesses": "1. First major weakness\n2. Second major weakness\n3. Third major weakness",
              "swotOpportunities": "1. First market opportunity\n2. Second market opportunity\n3. Third market opportunity",
              "swotThreats": "1. First severe threat\n2. Second severe threat\n3. Third severe threat",
              "refinementSuggestions": "1. Specific action plan point\n2. Capital efficiency suggestion\n3. Go-to-market/GTM recommendation"
            }
        """.trimIndent()

        val requestBody = GeminiRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = mainPrompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, requestBody)
            val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw IllegalStateException("Empty response from AI engine.")

            Log.d("IdeaRepository", "Raw Gemini JSON response: $responseText")

            // Clean response text from potential markdown wrappers
            val cleanJson = responseText.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(BusinessAnalysisResult::class.java)
            adapter.fromJson(cleanJson) ?: throw IllegalStateException("Failed to parse analysis.")
        } catch (e: Exception) {
            Log.e("IdeaRepository", "Error evaluating business idea", e)
            throw e
        }
    }

    suspend fun getStrategicChatGuidance(ideaMessageHistory: List<ChatMessage>, newPrompt: String, idea: StartupIdea): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API Key missing.")
        }

        val systemPrompt = """
            You are a helpful AI Startup Co-founder and Strategic Business Guide. 
            You are discussing the following startup idea with your co-founder:
            Idea: ${idea.name}
            Description: ${idea.description}
            Industry: ${idea.industry}
            Market Viability Score: ${idea.viabilityScore}%
            Declared Competitors: ${idea.competitors}
            
            Strengths: ${idea.swotStrengths}
            Weaknesses: ${idea.swotWeaknesses}
            Opportunities: ${idea.swotOpportunities}
            Threats: ${idea.swotThreats}
            
            Keep your responses conversational, practical, strategic, and highly realistic. Build directly on past messages, offering concrete benchmarking ideas or validation steps. Use clean paragraphs and clear bullet points.
        """.trimIndent()

        // Build list of contents reflecting dialogue history
        val contentsList = mutableListOf<Content>()
        ideaMessageHistory.forEach { msg ->
            contentsList.add(
                Content(
                    role = if (msg.sender == "user") "user" else "model",
                    parts = listOf(Part(text = msg.message))
                )
            )
        }
        // Incorporate current prompt
        contentsList.add(
            Content(
                role = "user",
                parts = listOf(Part(text = newPrompt))
            )
        )

        val requestBody = GeminiRequest(
            contents = contentsList,
            generationConfig = GenerationConfig(temperature = 0.7),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, requestBody)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "I apologize, I am empty of ideas. Let's try rephrasing."
        } catch (e: Exception) {
            "Strategic Connection Interrupted: ${e.localizedMessage}. Verify your network or Gemini API Key."
        }
    }
}
