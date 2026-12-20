package inc.`fun`.joyride

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Multi-model vision-action client producing Joyride Skydive computer.commands.
 * Routes each encrypted key strictly to its matching provider host.
 */
internal class MultiModelAgent(private val vault: KeyVault) {
    data class Observation(
        val task: String,
        val screenshotBase64Jpeg: String?,
        val width: Int,
        val height: Int,
        val focusedPackage: String,
        val uiSummary: String,
        val stepIndex: Int,
        val history: List<String>,
    )

    data class AgentDecision(
        val thought: String,
        val done: Boolean,
        val commands: JSONArray,
        val rawText: String,
    )

    suspend fun nextStep(selection: ModelSelection, obs: Observation): AgentDecision =
        withContext(Dispatchers.IO) {
            if (selection.provider == ModelProvider.DEMO) {
                return@withContext demoDecision(obs)
            }

            val apiKey = vault.readKey(selection.provider)
            if (selection.provider.requiresApiKey && apiKey.isNullOrBlank()) {
                throw IOException("Missing API key for ${selection.provider.label}. Save a key in step 2.")
            }

            val prompt = buildUserPrompt(obs)
            val raw = when (selection.provider) {
                ModelProvider.GEMINI -> callGemini(selection, apiKey.orEmpty(), prompt, obs.screenshotBase64Jpeg)
                ModelProvider.ANTHROPIC -> callAnthropic(selection, apiKey.orEmpty(), prompt, obs.screenshotBase64Jpeg)
                ModelProvider.OPENROUTER,
                ModelProvider.OPENAI,
                ModelProvider.LOCAL,
                -> callOpenAiCompatible(selection, apiKey, prompt, obs.screenshotBase64Jpeg)
                ModelProvider.DEMO -> ""
            }
            parseDecision(raw)
        }

    private fun callGemini(
        selection: ModelSelection,
        apiKey: String,
        prompt: String,
        jpegBase64: String?,
    ): String {
        val url = URL("${selection.resolvedEndpoint.trimEnd('/')}/models/${selection.modelId}:generateContent")
        val parts = JSONArray().apply {
            if (!jpegBase64.isNullOrBlank()) {
                put(JSONObject().put("inline_data", JSONObject()
                    .put("mime_type", "image/jpeg")
                    .put("data", jpegBase64)))
            }
            put(JSONObject().put("text", prompt))
        }
        val body = JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))

        val response = postJson(url, body, mapOf("x-goog-api-key" to apiKey))
        val candidates = response.optJSONArray("candidates") ?: throw IOException("Empty Gemini response")
        return candidates.getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
    }

    private fun callAnthropic(
        selection: ModelSelection,
        apiKey: String,
        prompt: String,
        jpegBase64: String?,
    ): String {
        val content = JSONArray().apply {
            if (!jpegBase64.isNullOrBlank()) {
                put(JSONObject()
                    .put("type", "image")
                    .put("source", JSONObject()
                        .put("type", "base64")
                        .put("media_type", "image/jpeg")
                        .put("data", jpegBase64)))
            }
            put(JSONObject().put("type", "text").put("text", prompt))
        }
        val body = JSONObject()
            .put("model", selection.modelId)
            .put("max_tokens", 1024)
            .put("system", SYSTEM_PROMPT)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))

        val response = postJson(
            URL(selection.resolvedEndpoint),
            body,
            mapOf(
                "x-api-key" to apiKey,
                "anthropic-version" to "2023-06-01",
            ),
        )
        return response.getJSONArray("content").getJSONObject(0).getString("text")
    }

    private fun callOpenAiCompatible(
        selection: ModelSelection,
        apiKey: String?,
        prompt: String,
        jpegBase64: String?,
    ): String {
        val content = JSONArray().apply {
            put(JSONObject().put("type", "text").put("text", prompt))
            if (!jpegBase64.isNullOrBlank()) {
                put(JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$jpegBase64")))
            }
        }
        val body = JSONObject()
            .put("model", selection.modelId)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                .put(JSONObject().put("role", "user").put("content", content)))

        val headers = buildMap {
            if (!apiKey.isNullOrBlank()) put("Authorization", "Bearer $apiKey")
            if (selection.provider == ModelProvider.OPENROUTER) {
                put("X-Title", "Joyride Android")
            }
        }
        val response = postJson(URL(selection.resolvedEndpoint), body, headers)
        return response.getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")
    }

    private fun postJson(url: URL, body: JSONObject, headers: Map<String, String>): JSONObject {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "Joyride-Android/2")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("Provider HTTP $code: ${text.take(240)}")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun buildUserPrompt(obs: Observation): String = buildString {
        appendLine("Task: ${obs.task}")
        appendLine("Viewport: ${obs.width}x${obs.height} px")
        appendLine("Focused app: ${obs.focusedPackage}")
        appendLine("Step: ${obs.stepIndex + 1}")
        if (obs.history.isNotEmpty()) {
            appendLine("Previous actions: ${obs.history.takeLast(6).joinToString(" -> ")}")
        }
        appendLine("Visible UI elements:")
        appendLine(obs.uiSummary)
    }

    private fun parseDecision(raw: String): AgentDecision {
        val clean = raw.trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val json = JSONObject(clean)
        return AgentDecision(
            thought = json.optString("thought", "Executing next action."),
            done = json.optBoolean("done", false),
            commands = json.optJSONArray("commands") ?: JSONArray(),
            rawText = clean,
        )
    }

    private fun demoDecision(obs: Observation): AgentDecision {
        val commands = JSONArray()
        return if (obs.stepIndex == 0) {
            commands.put(JSONObject().put("type", "computer.move").put("x", obs.width / 2).put("y", obs.height / 2))
            commands.put(JSONObject().put("type", "computer.click").put("button", "left"))
            AgentDecision("Demo mode tapped the center control.", false, commands, "{}")
        } else {
            commands.put(JSONObject().put("type", "computer.hangup"))
            AgentDecision("Demo sequence complete.", true, commands, "{}")
        }
    }

    companion object {
        private val SYSTEM_PROMPT = """
            You are Joy, an Android UI operator for Joyride.
            Return ONLY strict JSON matching:
            {
              "thought": "Brief one-sentence reason",
              "done": false,
              "commands": [
                {"type": "computer.move", "x": 180, "y": 320},
                {"type": "computer.click", "button": "left"},
                {"type": "computer.text", "text": "Hello"},
                {"type": "computer.scroll", "dx": 0, "dy": -360},
                {"type": "computer.hotkey", "name": "home"},
                {"type": "computer.hangup"}
              ]
            }
            Use pixel coordinates inside the given Viewport. Never emit unknown command types.
            When the task is complete, emit {"type": "computer.hangup"} and set "done": true.
        """.trimIndent()
    }
}
