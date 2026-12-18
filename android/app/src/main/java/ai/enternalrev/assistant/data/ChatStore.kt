package ai.enternalrev.assistant.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Message(
    val id: String,
    val role: String,
    val text: String,
    val ts: Long = System.currentTimeMillis(),
)

data class Conversation(
    val id: String,
    val title: String,
    val messages: List<Message>,
    val updatedAt: Long,
)

/** Chat history persisted as JSON in the app's private files directory. */
class ChatStore(context: Context) {
    private val file = File(context.filesDir, "chats.json")

    fun load(): List<Conversation> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val c = array.optJSONObject(i) ?: continue
                    val messages = mutableListOf<Message>()
                    val msgs = c.optJSONArray("messages") ?: JSONArray()
                    for (j in 0 until msgs.length()) {
                        val m = msgs.optJSONObject(j) ?: continue
                        messages += Message(
                            id = m.optString("id"),
                            role = m.optString("role"),
                            text = m.optString("text"),
                            ts = m.optLong("ts"),
                        )
                    }
                    add(
                        Conversation(
                            id = c.optString("id"),
                            title = c.optString("title", "Chat"),
                            messages = messages,
                            updatedAt = c.optLong("updatedAt"),
                        ),
                    )
                }
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(conversations: List<Conversation>) {
        try {
            val array = JSONArray()
            conversations.forEach { c ->
                val msgs = JSONArray()
                c.messages.forEach { m ->
                    msgs.put(
                        JSONObject()
                            .put("id", m.id)
                            .put("role", m.role)
                            .put("text", m.text)
                            .put("ts", m.ts),
                    )
                }
                array.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("title", c.title)
                        .put("messages", msgs)
                        .put("updatedAt", c.updatedAt),
                )
            }
            file.writeText(array.toString())
        } catch (_: Exception) {
            // History is best-effort; never crash the chat over a failed save.
        }
    }
}
