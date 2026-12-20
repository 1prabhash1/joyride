package inc.`fun`.joyride

/**
 * Supported inference backends for Joyride multi-model control.
 * Every provider produces normalized Skydive computer.commands JSON batches.
 */
internal enum class ModelProvider(
    val id: String,
    val label: String,
    val keyHint: String,
    val consoleLabel: String,
    val consoleUrl: String,
    val defaultModel: String,
    val defaultEndpoint: String,
    val requiresApiKey: Boolean,
    val privacySummary: String,
    val suggestedModels: List<String>,
) {
    OPENROUTER(
        id = "openrouter",
        label = "OpenRouter",
        keyHint = "sk-or-...",
        consoleLabel = "openrouter.ai/keys",
        consoleUrl = "https://openrouter.ai/keys",
        defaultModel = "google/gemini-2.5-flash",
        defaultEndpoint = "https://openrouter.ai/api/v1/chat/completions",
        requiresApiKey = true,
        privacySummary = "Screen frames, focused window metadata, and your task prompt are sent only to openrouter.ai and the routed model provider.",
        suggestedModels = listOf(
            "google/gemini-2.5-flash",
            "anthropic/claude-sonnet-4",
            "openai/gpt-4.1-mini",
            "qwen/qwen2.5-vl-72b-instruct",
        ),
    ),
    OPENAI(
        id = "openai",
        label = "OpenAI",
        keyHint = "sk-...",
        consoleLabel = "platform.openai.com/api-keys",
        consoleUrl = "https://platform.openai.com/api-keys",
        defaultModel = "gpt-4.1-mini",
        defaultEndpoint = "https://api.openai.com/v1/chat/completions",
        requiresApiKey = true,
        privacySummary = "Screen frames, focused window metadata, and your task prompt are sent directly to api.openai.com using your own API key.",
        suggestedModels = listOf("gpt-4.1-mini", "gpt-4.1", "o4-mini"),
    ),
    ANTHROPIC(
        id = "anthropic",
        label = "Anthropic",
        keyHint = "sk-ant-...",
        consoleLabel = "console.anthropic.com/settings/keys",
        consoleUrl = "https://console.anthropic.com/settings/keys",
        defaultModel = "claude-sonnet-4-20250514",
        defaultEndpoint = "https://api.anthropic.com/v1/messages",
        requiresApiKey = true,
        privacySummary = "Screen frames, focused window metadata, and your task prompt are sent directly to api.anthropic.com using your own API key.",
        suggestedModels = listOf("claude-sonnet-4-20250514", "claude-3-5-haiku-latest"),
    ),
    GEMINI(
        id = "gemini",
        label = "Gemini",
        keyHint = "AIza...",
        consoleLabel = "aistudio.google.com/apikey",
        consoleUrl = "https://aistudio.google.com/apikey",
        defaultModel = "gemini-3.1-flash-lite",
        defaultEndpoint = "https://generativelanguage.googleapis.com/v1beta",
        requiresApiKey = true,
        privacySummary = "Screen frames, focused window metadata, and your task prompt are sent directly to generativelanguage.googleapis.com using your own API key.",
        suggestedModels = listOf("gemini-3.1-flash-lite", "gemini-2.5-flash", "gemini-2.5-pro"),
    ),
    LOCAL(
        id = "local",
        label = "Local / custom server",
        keyHint = "Optional bearer token",
        consoleLabel = "OpenAI-compatible /v1/chat/completions endpoint",
        consoleUrl = "",
        defaultModel = "qwen2.5-vl:7b",
        defaultEndpoint = "http://192.168.1.10:11434/v1/chat/completions",
        requiresApiKey = false,
        privacySummary = "Screen frames and task text stay inside your configured LAN or custom endpoint. No cloud relay is used.",
        suggestedModels = listOf("qwen2.5-vl:7b", "llama3.2-vision", "gemma3:12b"),
    ),
    DEMO(
        id = "demo",
        label = "Demo",
        keyHint = "No key needed",
        consoleLabel = "On-device deterministic action script",
        consoleUrl = "",
        defaultModel = "joyride-demo-v1",
        defaultEndpoint = "",
        requiresApiKey = false,
        privacySummary = "Nothing leaves your phone. Demo mode runs scripted Skydive command sequences locally so you can test Joyride Controls safely.",
        suggestedModels = listOf("joyride-demo-v1"),
    );

    companion object {
        fun fromId(id: String?): ModelProvider =
            entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

internal data class ModelSelection(
    val provider: ModelProvider,
    val modelId: String,
    val customEndpoint: String = "",
) {
    val resolvedEndpoint: String
        get() = customEndpoint.trim().ifEmpty { provider.defaultEndpoint }
}
