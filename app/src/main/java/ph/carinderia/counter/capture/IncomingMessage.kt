package ph.carinderia.counter.capture
import ph.carinderia.counter.data.MessageSource
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Base64

data class IncomingMessage(val sender: String, val senderKey: String, val body: String,
    val source: MessageSource, val timestamp: Long, val fingerprint: String,
    val retentionMs: Long = 7L * 24 * 60 * 60 * 1000)

internal fun fingerprint(vararg fields: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    for (field in fields) {
        val bytes = field.toByteArray(Charsets.UTF_8)
        digest.update(ByteBuffer.allocate(4).putInt(bytes.size).array())
        digest.update(bytes)
    }
    return Base64.getEncoder().encodeToString(digest.digest())
}
