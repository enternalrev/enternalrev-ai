package ai.enternalrev.assistant

import ai.enternalrev.assistant.ai.AiClient
import ai.enternalrev.assistant.data.ChatStore
import ai.enternalrev.assistant.data.Conversation
import ai.enternalrev.assistant.data.Message
import ai.enternalrev.assistant.data.SecretStore
import ai.enternalrev.assistant.data.Settings
import ai.enternalrev.assistant.data.SettingsRepository
import ai.enternalrev.assistant.data.providerLabel
import ai.enternalrev.assistant.update.UpdateInfo
import ai.enternalrev.assistant.update.Updater
import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

data class UiState(
    val settings: Settings = Settings(),
    val conversations: List<Conversation> = emptyList(),
    val currentId: String = "",
    val input: String = "",
    val streaming: Boolean = false,
    val streamingText: String = "",
    val error: String? = null,
    val notice: String? = null,
    val update: UpdateInfo? = null,
    val updateProgress: Float? = null,
    val checkingUpdate: Boolean = false,
)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val settingsRepo = SettingsRepository(app)
    private val secrets = SecretStore(app)
    private val chatStore = ChatStore(app)
    private val client = AiClient()
    private val updater = Updater(app)
    private val io = Dispatchers.IO

    var state by mutableStateOf(UiState(settings = settingsRepo.load()))
        private set

    private var job: Job? = null
    private val lock = Any()
    private var tts: TextToSpeech? = null

    val currentMessages: List<Message>
        get() = state.conversations.firstOrNull { it.id == state.currentId }?.messages.orEmpty()

    init {
        viewModelScope.launch {
            val loaded = withContext(io) { chatStore.load() }
            val sorted = loaded.sortedByDescending { it.updatedAt }
            if (sorted.isEmpty()) {
                val fresh = newConversation()
                state = state.copy(conversations = listOf(fresh), currentId = fresh.id)
            } else {
                state = state.copy(conversations = sorted, currentId = sorted.first().id)
            }
            if (state.settings.autoCheckUpdates) checkForUpdates(silent = true)
        }
    }

    // ----- settings & secrets -----

    fun updateSettings(settings: Settings) {
        state = state.copy(settings = settings)
        settingsRepo.save(settings)
    }

    fun apiKey(provider: String): String = secrets.get("api_key_$provider")

    fun setApiKey(provider: String, value: String) {
        secrets.put("api_key_$provider", value.trim())
    }

    // ----- chat -----

    fun setInput(text: String) {
        state = state.copy(input = text)
    }

    fun newChat() {
        val empty = state.conversations.firstOrNull { it.messages.isEmpty() }
        if (empty != null) {
            state = state.copy(currentId = empty.id)
            return
        }
        val fresh = newConversation()
        state = state.copy(conversations = listOf(fresh) + state.conversations, currentId = fresh.id)
        persist()
    }

    fun selectConversation(id: String) {
        if (state.conversations.any { it.id == id }) state = state.copy(currentId = id)
    }

    fun deleteConversation(id: String) {
        val remaining = state.conversations.filter { it.id != id }
        if (remaining.isEmpty()) {
            val fresh = newConversation()
            state = state.copy(conversations = listOf(fresh), currentId = fresh.id)
        } else {
            state = state.copy(
                conversations = remaining,
                currentId = if (state.currentId == id) remaining.first().id else state.currentId,
            )
        }
        persist()
    }

    fun send(text: String = state.input) {
        val prompt = text.trim()
        if (prompt.isEmpty() || state.streaming) return
        val settings = state.settings
        val key = apiKey(settings.provider)
        if (key.isBlank()) {
            state = state.copy(error = "Add your ${providerLabel(settings.provider)} API key in Settings first.")
            return
        }
        val conv = state.conversations.firstOrNull { it.id == state.currentId } ?: return
        val userMsg = Message(UUID.randomUUID().toString(), "user", prompt)
        val title = if (conv.messages.none { it.role == "user" }) {
            if (prompt.length > 48) prompt.take(48) + "…" else prompt
        } else {
            conv.title
        }
        val updatedConv = conv.copy(
            messages = conv.messages + userMsg,
            title = title,
            updatedAt = System.currentTimeMillis(),
        )
        state = state.copy(
            conversations = state.conversations.map { if (it.id == conv.id) updatedConv else it },
            input = "",
            streaming = true,
            streamingText = "",
            error = null,
        )
        persist()

        job = viewModelScope.launch {
            val acc = StringBuilder()
            try {
                val reply = withContext(io) {
                    client.generate(settings, key, updatedConv.messages) { piece ->
                        synchronized(lock) { acc.append(piece) }
                        val snapshot = synchronized(lock) { acc.toString() }
                        viewModelScope.launch {
                            if (state.streaming) state = state.copy(streamingText = snapshot)
                        }
                    }
                }
                finishReply(updatedConv, reply.ifBlank { synchronized(lock) { acc.toString() } })
            } catch (e: CancellationException) {
                finishReply(updatedConv, synchronized(lock) { acc.toString() })
                throw e
            } catch (e: Exception) {
                if (acc.isNotEmpty()) finishReply(updatedConv, synchronized(lock) { acc.toString() })
                state = state.copy(
                    streaming = false,
                    streamingText = "",
                    error = e.message ?: "Request failed",
                )
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    fun shareText(): String {
        val conv = state.conversations.firstOrNull { it.id == state.currentId } ?: return ""
        return conv.messages.joinToString("\n\n") { m ->
            (if (m.role == "user") "You" else "Enternalrev AI") + ": " + m.text
        }
    }

    private fun finishReply(conv: Conversation, reply: String) {
        if (reply.isBlank()) {
            state = state.copy(streaming = false, streamingText = "")
            return
        }
        val assistant = Message(UUID.randomUUID().toString(), "assistant", reply)
        val finalConv = conv.copy(
            messages = conv.messages + assistant,
            updatedAt = System.currentTimeMillis(),
        )
        state = state.copy(
            conversations = state.conversations.map { if (it.id == conv.id) finalConv else it },
            streaming = false,
            streamingText = "",
        )
        persist()
        speak(reply)
    }

    private fun persist() {
        val snapshot = state.conversations
        viewModelScope.launch(io) { chatStore.save(snapshot) }
    }

    private fun newConversation() = Conversation(
        id = UUID.randomUUID().toString(),
        title = "New chat",
        messages = emptyList(),
        updatedAt = System.currentTimeMillis(),
    )

    // ----- speech output -----

    private fun speak(text: String) {
        if (!state.settings.speakReplies) return
        val engine = synchronized(lock) {
            if (tts == null) {
                tts = TextToSpeech(getApplication()) { }
            }
            tts
        } ?: return
        try {
            engine.language = Locale.getDefault()
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reply")
        } catch (_: Exception) {
            // TTS is optional.
        }
    }

    // ----- errors / notices -----

    fun dismissError() {
        state = state.copy(error = null)
    }

    fun dismissNotice() {
        state = state.copy(notice = null)
    }

    fun dismissUpdate() {
        state = state.copy(update = null)
    }

    // ----- in-app updates -----

    fun checkForUpdates(silent: Boolean = false) {
        if (state.checkingUpdate) return
        state = state.copy(checkingUpdate = true)
        viewModelScope.launch {
            try {
                val current = BuildConfig.VERSION_NAME.substringBefore("-")
                val info = withContext(io) { updater.latest(BuildConfig.UPDATE_REPO, current) }
                if (info != null) {
                    state = state.copy(update = info)
                } else if (!silent) {
                    state = state.copy(notice = "You're on the latest version (${BuildConfig.VERSION_NAME}).")
                }
            } catch (e: Exception) {
                if (!silent) state = state.copy(error = "Update check failed: ${e.message}")
            } finally {
                state = state.copy(checkingUpdate = false)
            }
        }
    }

    fun downloadUpdate() {
        val info = state.update ?: return
        if (state.updateProgress != null) return
        if (!updater.canInstallPackages()) {
            updater.openInstallPermissionSettings()
            state = state.copy(
                notice = "Allow \"Install unknown apps\" for Enternalrev AI, then tap Update again.",
            )
            return
        }
        state = state.copy(updateProgress = 0f)
        viewModelScope.launch {
            try {
                val file = withContext(io) {
                    updater.download(info) { p ->
                        viewModelScope.launch {
                            if (state.updateProgress != null) state = state.copy(updateProgress = p)
                        }
                    }
                }
                state = state.copy(updateProgress = null, update = null)
                updater.install(file)
                state = state.copy(notice = "Installer opened. Follow the prompt to update.")
            } catch (e: Exception) {
                state = state.copy(updateProgress = null, error = "Update failed: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        job?.cancel()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        super.onCleared()
    }
}
