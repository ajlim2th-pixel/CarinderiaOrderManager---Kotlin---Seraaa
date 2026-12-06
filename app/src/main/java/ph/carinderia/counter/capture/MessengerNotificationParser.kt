package ph.carinderia.counter.capture

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import ph.carinderia.counter.data.MessageSource

class MessengerNotificationParser {
    private val snapshots = object : LinkedHashMap<String, Set<String>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Set<String>>?): Boolean = size > 256
    }
    private val placeholders = setOf("new message", "you have a new message", "content hidden",
        "notification content hidden", "message content hidden")
    var hiddenPreview = false
        private set

    fun remove(key: String) { snapshots.remove(key) }

    fun parse(event: StatusBarNotification, ignoredGcs: List<String> = emptyList()): List<IncomingMessage> {
        hiddenPreview = false
        val n = event.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return emptyList()
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val rawConvTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString().orEmpty()
        val body = listOf(Notification.EXTRA_BIG_TEXT, Notification.EXTRA_TEXT)
            .firstNotNullOfOrNull { extras.getCharSequence(it)?.toString()?.takeIf(String::isNotBlank) }.orEmpty()
        val conversation = n.shortcutId ?: event.key
        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)

        val gcTitle = style?.conversationTitle?.toString()?.takeIf { it.isNotBlank() }
            ?: rawConvTitle.takeIf { it.isNotBlank() }
            ?: if (title.contains(":")) title.substringBefore(":").trim() else ""

        if (gcTitle.isNotBlank() && ignoredGcs.any { ignored ->
                gcTitle.equals(ignored, ignoreCase = true) || gcTitle.contains(ignored, ignoreCase = true)
            }) {
            return emptyList()
        }

        if (style != null && style.messages.isNotEmpty()) {
            val previous = snapshots[event.key]
            val current = mutableSetOf<String>()
            val accepted = mutableListOf<IncomingMessage>()
            style.messages.forEachIndexed { index, entry ->
                val person = entry.person ?: return@forEachIndexed
                val self = style.user
                if (person == self) return@forEachIndexed
                val text = entry.text?.toString().orEmpty()
                if (text.isBlank()) return@forEachIndexed
                val senderName = person.name?.toString()?.takeIf(String::isNotBlank) ?: title.ifBlank { "Unknown sender" }
                val displayName = if (gcTitle.isNotBlank() && !senderName.equals(gcTitle, ignoreCase = true)) {
                    "$senderName ($gcTitle)"
                } else {
                    senderName
                }
                val senderKey = person.key ?: person.uri ?: displayName
                val key = fingerprint(event.packageName, conversation, senderKey, entry.timestamp.toString(), text)
                current.add(key)
                if (previous == null && index != style.messages.lastIndex || previous?.contains(key) == true) return@forEachIndexed
                val hasTime = entry.timestamp > 0
                accepted += IncomingMessage(displayName, senderKey, text, MessageSource.MESSENGER,
                    if (hasTime) entry.timestamp else event.postTime, key, if (hasTime) 604800000L else 5000L)
            }
            snapshots[event.key] = current
            return accepted
        }
        val statusTitle = title.trim().equals("Chat heads active", true)
        val appTitle = title.isBlank() || title.trim().equals("Messenger", true) || title.trim().equals("Messenger Lite", true)
        val statusBody = body.trim().equals("Chat heads active", true)
        if ((statusTitle || statusBody && (appTitle || event.isOngoing)) && n.category != Notification.CATEGORY_MESSAGE) return emptyList()
        if (event.isOngoing || n.category in setOf(Notification.CATEGORY_CALL, Notification.CATEGORY_SERVICE,
                Notification.CATEGORY_PROGRESS, Notification.CATEGORY_TRANSPORT)) return emptyList()
        if (body.isBlank() || body.trim().lowercase() in placeholders) {
            hiddenPreview = true
            return emptyList()
        }
        val sender = title.ifBlank { "Unknown sender" }
        return listOf(IncomingMessage(sender, conversation, body, MessageSource.MESSENGER, event.postTime,
            fingerprint(event.packageName, conversation, sender, body), 5000L))
    }
}
