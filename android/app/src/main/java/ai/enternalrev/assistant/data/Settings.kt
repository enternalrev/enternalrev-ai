package ai.enternalrev.assistant.data

import android.content.Context
import android.content.SharedPreferences

const val DEFAULT_SYSTEM_PROMPT =
    "You are Enternalrev AI, a helpful voice assistant. Keep answers clear and concise unless asked for detail."

data class Provider(
    val id: String,
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val models: List<String>,
)

val PROVIDERS = listOf(
    Provider(
        "openai", "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini",
        listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1", "o4-mini"),
    ),
    Provider(
        "openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini",
        listOf(
            "openai/gpt-4o-mini",
            "anthropic/claude-3.5-sonnet",
            "google/gemini-2.0-flash-001",
            "meta-llama/llama-3.3-70b-instruct",
        ),
    ),
    Provider(
        "anthropic", "Anthropic", "https://api.anthropic.com", "claude-3-5-haiku-latest",
        listOf(
            "claude-3-5-haiku-latest",
            "claude-3-5-sonnet-latest",
            "claude-sonnet-4-20250514",
            "claude-opus-4-20250514",
        ),
    ),
    Provider(
        "gemini", "Google Gemini", "https://generativelanguage.googleapis.com", "gemini-2.0-flash",
        listOf("gemini-2.0-flash", "gemini-2.5-flash", "gemini-2.5-pro", "gemini-1.5-flash"),
    ),
    Provider(
        "custom", "Custom (OpenAI-compatible)", "", "llama3.1",
        listOf("llama3.1", "qwen2.5", "mistral", "local-model"),
    ),
)

fun providerLabel(id: String): String = PROVIDERS.firstOrNull { it.id == id }?.label ?: id

data class Settings(
    val provider: String = "openai",
    val model: String = "gpt-4o-mini",
    val baseUrl: String = "",
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    val temperature: Float = 0.7f,
    val maxTokens: Int = 1024,
    val stream: Boolean = true,
    val speakReplies: Boolean = false,
    val theme: String = "system",
    val autoCheckUpdates: Boolean = true,
)

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): Settings = Settings(
        provider = prefs.getString("provider", "openai") ?: "openai",
        model = prefs.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini",
        baseUrl = prefs.getString("base_url", "") ?: "",
        systemPrompt = prefs.getString("system_prompt", DEFAULT_SYSTEM_PROMPT) ?: DEFAULT_SYSTEM_PROMPT,
        temperature = prefs.getFloat("temperature", 0.7f),
        maxTokens = prefs.getInt("max_tokens", 1024),
        stream = prefs.getBoolean("stream", true),
        speakReplies = prefs.getBoolean("speak_replies", false),
        theme = prefs.getString("theme", "system") ?: "system",
        autoCheckUpdates = prefs.getBoolean("auto_check_updates", true),
    )

    fun save(s: Settings) {
        prefs.edit()
            .putString("provider", s.provider)
            .putString("model", s.model)
            .putString("base_url", s.baseUrl)
            .putString("system_prompt", s.systemPrompt)
            .putFloat("temperature", s.temperature)
            .putInt("max_tokens", s.maxTokens)
            .putBoolean("stream", s.stream)
            .putBoolean("speak_replies", s.speakReplies)
            .putString("theme", s.theme)
            .putBoolean("auto_check_updates", s.autoCheckUpdates)
            .apply()
    }
}
