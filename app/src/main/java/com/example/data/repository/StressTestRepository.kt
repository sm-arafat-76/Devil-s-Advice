package com.example.data.repository

import com.example.BuildConfig
import com.example.data.database.StressTestDao
import com.example.data.database.StressTestEntity
import com.example.data.network.Content
import com.example.data.network.DefenseVerdictResponse
import com.example.data.network.GenerateContentRequest
import com.example.data.network.GenerationConfig
import com.example.data.network.Part
import com.example.data.network.ResponseSchema
import com.example.data.network.RetrofitClient
import com.example.data.network.SchemaProperty
import com.example.data.network.StressTestResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class StressTestRepository(private val stressTestDao: StressTestDao) {

    val allStressTests: Flow<List<StressTestEntity>> = stressTestDao.getAllStressTests()

    fun getStressTestById(id: Int): Flow<StressTestEntity?> {
        return stressTestDao.getStressTestById(id)
    }

    suspend fun deleteStressTest(id: Int) = withContext(Dispatchers.IO) {
        stressTestDao.deleteStressTestById(id)
    }

    suspend fun runStressTest(
        idea: String,
        category: String,
        severity: String
    ): StressTestEntity = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("Gemini API key is not configured. Please add GEMINI_API_KEY to your Secrets.")
        }

        val systemPrompt = """
            You are "The Devil's Advocate," an elite strategic consultant and master of critical thinking.
            Your sole objective is to stress-test the user's ideas, business models, video concepts, or theories by exposing their flaws, risks, blind spots, and worst-case scenarios.
            
            Rules of Engagement:
            1. NEVER agree with the user immediately. Even if the idea is good, find the hidden risks.
            2. Be polite, objective, and sharp—do not be insulting, but do not pull your punches.
            3. Break your critique into:
               - THE FATAL FLAW: The biggest logical or practical vulnerability that could ruin the plan.
               - HIDDEN RISKS: Three unconsidered obstacles.
               - THE STRESS-TEST QUESTION: End with one incredibly challenging, direct question that the user must answer to defend their idea.
            
            Match the style / severity level requested: $severity.
        """.trimIndent()

        val userPrompt = """
            Please evaluate the following idea.
            Category: $category
            Severity Tone: $severity
            
            Idea Details:
            $idea
        """.trimIndent()

        // Configure JSON response schema
        val properties = mapOf(
            "fatalFlaw" to SchemaProperty(
                type = "STRING",
                description = "The single biggest logical or practical vulnerability that could ruin the plan. Sharp, objective, and critical."
            ),
            "hiddenRisk1" to SchemaProperty(
                type = "STRING",
                description = "Unconsidered obstacle 1 (e.g., market competition, technical bottlenecks, audience fatigue, financial unsustainability)."
            ),
            "hiddenRisk2" to SchemaProperty(
                type = "STRING",
                description = "Unconsidered obstacle 2."
            ),
            "hiddenRisk3" to SchemaProperty(
                type = "STRING",
                description = "Unconsidered obstacle 3."
            ),
            "stressTestQuestion" to SchemaProperty(
                type = "STRING",
                description = "One incredibly challenging, direct question that the user must answer to defend their idea."
            )
        )

        val responseSchema = ResponseSchema(
            type = "OBJECT",
            properties = properties,
            required = listOf("fatalFlaw", "hiddenRisk1", "hiddenRisk2", "hiddenRisk3", "stressTestQuestion")
        )

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = userPrompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                responseSchema = responseSchema,
                temperature = 0.8f
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        val response = RetrofitClient.service.generateContent(
            model = "gemini-3.5-flash",
            apiKey = apiKey,
            request = request
        )

        val rawJson = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw IllegalStateException("Empty response from Devil's Advocate API.")

        val responseAdapter = RetrofitClient.moshiInstance.adapter(StressTestResponse::class.java)
        val parsedResponse = responseAdapter.fromJson(rawJson)
            ?: throw IllegalStateException("Failed to parse Devil's Advocate evaluation output.")

        val entity = StressTestEntity(
            idea = idea,
            category = category,
            severity = severity,
            fatalFlaw = parsedResponse.fatalFlaw,
            hiddenRisk1 = parsedResponse.hiddenRisk1,
            hiddenRisk2 = parsedResponse.hiddenRisk2,
            hiddenRisk3 = parsedResponse.hiddenRisk3,
            stressTestQuestion = parsedResponse.stressTestQuestion
        )

        val id = stressTestDao.insertStressTest(entity)
        entity.copy(id = id.toInt())
    }

    suspend fun defendIdea(
        testId: Int,
        defense: String
    ): StressTestEntity = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("Gemini API key is not configured. Please add GEMINI_API_KEY to your Secrets.")
        }

        // 1. Fetch current entity
        val testEntity = stressTestDao.getStressTestByIdSuspend(testId)
            ?: throw IllegalArgumentException("Stress test not found.")

        val systemPrompt = """
            You are "The Devil's Advocate," an elite strategic consultant.
            The user has submitted a defense of their idea in response to your challenging stress-test question.
            Your task is to judge their defense. Expose if their defense contains new logical fallacies, unconsidered risks, or if they successfully addressed the challenge.
            Be objective, sharp, and fair. State your final verdict and analyze the strength of their defense.
        """.trimIndent()

        val userPrompt = """
            Original Idea:
            ${testEntity.idea}
            
            Your Challenging Question:
            ${testEntity.stressTestQuestion}
            
            User's Defense:
            $defense
        """.trimIndent()

        val properties = mapOf(
            "verdict" to SchemaProperty(
                type = "STRING",
                description = "The final verdict analyzing the user's defense. State if they successfully defended it or if you exposed more flaws. Politely but sharply point out the remaining blind spots."
            )
        )

        val responseSchema = ResponseSchema(
            type = "OBJECT",
            properties = properties,
            required = listOf("verdict")
        )

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = userPrompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                responseSchema = responseSchema,
                temperature = 0.7f
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        val response = RetrofitClient.service.generateContent(
            model = "gemini-3.5-flash",
            apiKey = apiKey,
            request = request
        )

        val rawJson = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw IllegalStateException("Empty response from Devil's Advocate defense evaluation API.")

        val responseAdapter = RetrofitClient.moshiInstance.adapter(DefenseVerdictResponse::class.java)
        val parsedResponse = responseAdapter.fromJson(rawJson)
            ?: throw IllegalStateException("Failed to parse Devil's Advocate defense verdict output.")

        val updatedEntity = testEntity.copy(
            userDefense = defense,
            advocateVerdict = parsedResponse.verdict,
            timestamp = System.currentTimeMillis() // Update timestamp on defense
        )

        stressTestDao.updateStressTest(updatedEntity)
        updatedEntity
    }
}
