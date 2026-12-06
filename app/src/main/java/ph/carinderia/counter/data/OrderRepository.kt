package ph.carinderia.counter.data

import androidx.room.withTransaction
import ph.carinderia.counter.capture.IncomingMessage
import ph.carinderia.counter.speech.OrderTtsManager
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class OrderRepository(
    private val db: AppDatabase,
    private val speech: OrderTtsManager? = null
) {
    val orders = db.orders()
    val settings = db.settings()

    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
        .withZone(ZoneId.of("Asia/Manila"))

    suspend fun capture(message: IncomingMessage, test: Boolean = false): Long? {
        if (message.source != MessageSource.MESSENGER) return null
        var isMuted = false
        val id = db.withTransaction {
            val now = System.currentTimeMillis()
            db.receipts().prune(now)
            val receipt = CaptureReceiptEntity(message.fingerprint, now + message.retentionMs)
            if (db.receipts().reserve(receipt) == -1L) return@withTransaction null

            val openOrder = if (!test && message.senderKey.isNotBlank()) {
                orders.findOpenOrderForSender(message.senderKey)
            } else null

            val isFollowUp = openOrder != null
            val nextTicket = if (isFollowUp) 0 else orders.maxTicketNumber() + 1
            val detectedPickup = extractPickupTime(message.body)

            val insertedId = orders.insert(
                OrderMessageEntity(
                    ticketNumber = nextTicket,
                    senderName = message.sender,
                    senderKey = message.senderKey,
                    messageText = message.body,
                    summaryLine = message.body.trim(),
                    pickupTime = detectedPickup,
                    pickupSortMinutes = pickupToMinutes(detectedPickup),
                    messageType = "ORDER",
                    needsFollowUpReview = isFollowUp,
                    parentOrderId = openOrder?.id,
                    source = message.source,
                    timestamp = message.timestamp,
                    isTest = test
                )
            )

            if (!test) {
                val currentSettings = settings.getSettings() ?: CounterSettingsEntity()
                val updatedSettings = when (message.source) {
                    MessageSource.SMS -> currentSettings.copy(lastSmsAt = message.timestamp)
                    MessageSource.MESSENGER -> currentSettings.copy(lastMessengerAt = message.timestamp)
                }
                settings.save(updatedSettings)
            }

            isMuted = settings.muted()
            insertedId
        } ?: return null

        if (!isMuted) {
            speech?.enqueue(message.sender, message.body, message.source)
        }
        return id
    }

    suspend fun attachFollowUpToOrder(
        followUpId: Long,
        parentOrderId: Long,
        updatedSummary: String,
        updatedPickupTime: String?
    ) = db.withTransaction {
        val followUp = orders.getById(followUpId) ?: return@withTransaction
        val parent = orders.getById(parentOrderId) ?: return@withTransaction
        val stamp = timeFmt.format(Instant.ofEpochMilli(followUp.timestamp))
        val addedLine = "[$stamp · ${followUp.source.name}] ${followUp.messageText}"
        val combinedUpdates = listOf(parent.attachedUpdates, addedLine)
            .filter { it.isNotBlank() }
            .joinToString("\n")
        val cleanPickup = updatedPickupTime?.trim()?.takeIf { it.isNotBlank() }

        orders.update(
            parent.copy(
                summaryLine = updatedSummary.trim().ifBlank { parent.summaryLine },
                pickupTime = cleanPickup,
                pickupSortMinutes = pickupToMinutes(cleanPickup),
                attachedUpdates = combinedUpdates,
                timestamp = maxOf(parent.timestamp, followUp.timestamp),
                isRead = true
            )
        )
        orders.deleteById(followUpId)
    }

    suspend fun promoteFollowUpToNewOrder(followUpId: Long) = db.withTransaction {
        val followUp = orders.getById(followUpId) ?: return@withTransaction
        val nextTicket = if (followUp.ticketNumber > 0) followUp.ticketNumber else orders.maxTicketNumber() + 1
        orders.update(
            followUp.copy(
                ticketNumber = nextTicket,
                needsFollowUpReview = false,
                parentOrderId = null,
                messageType = "ORDER",
                isRead = true
            )
        )
    }

    suspend fun markAsMessageOnly(messageId: Long) = db.withTransaction {
        val msg = orders.getById(messageId) ?: return@withTransaction
        orders.update(
            msg.copy(
                ticketNumber = 0,
                messageType = "CHAT",
                needsFollowUpReview = false,
                parentOrderId = null,
                isRead = true
            )
        )
    }

    suspend fun testOrder() = capture(
        IncomingMessage(
            "Aling Nena",
            "test_aling_nena",
            "Dalawang adobo at tatlong kanin po. 12:30 ko kukunin.",
            MessageSource.MESSENGER, System.currentTimeMillis(), UUID.randomUUID().toString()), test = true
    )

    suspend fun setMuted(muted: Boolean) {
        db.withTransaction {
            val current = settings.getSettings() ?: CounterSettingsEntity()
            settings.save(current.copy(isMuted = muted))
        }
        if (muted) speech?.stopAll()
    }

    suspend fun setReminderMinutes(minutes: Int) = db.withTransaction {
        val current = settings.getSettings() ?: CounterSettingsEntity()
        settings.save(current.copy(reminderMinutes = minutes))
    }

    suspend fun setIgnoredGroupChats(gcNames: List<String>) = db.withTransaction {
        val current = settings.getSettings() ?: CounterSettingsEntity()
        val encoded = gcNames.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.joinToString("|")
        settings.save(current.copy(ignoredGroupChats = encoded))
    }

    suspend fun replay(id: Long) {
        if (settings.muted()) return
        val order = orders.getById(id) ?: return
        speech?.enqueue(order.senderName, order.messageText, order.source)
    }

    suspend fun setOrderStatus(orderId: Long, next: OrderStatus) {
        orders.setStatus(orderId, next)
    }

    suspend fun clearAllOrders() {
        speech?.stopAll()
        orders.clearAll()
    }

    companion object {
        private val timeRegex = Regex("""\b(1[0-2]|0?[1-9]):([0-5][0-9])\s*(am|pm)?\b|\b(1[0-2]|[1-9])\s*(am|pm)\b""", RegexOption.IGNORE_CASE)

        fun extractPickupTime(text: String): String? {
            val match = timeRegex.find(text) ?: return null
            return match.value.trim()
        }

        fun pickupToMinutes(pickup: String?): Int {
            if (pickup.isNullOrBlank()) return 99999
            val clean = pickup.trim().lowercase()
            val match = timeRegex.find(clean) ?: return 99998
            val isPm = clean.contains("pm")
            val isAm = clean.contains("am")
            val nums = Regex("""\d+""").findAll(match.value).map { it.value.toInt() }.toList()
            var hour = nums.getOrNull(0) ?: return 99998
            val minute = nums.getOrNull(1) ?: 0
            if (isPm && hour < 12) hour += 12
            if (isAm && hour == 12) hour = 0
            if (!isPm && !isAm && hour in 1..6) hour += 12
            return hour * 60 + minute
        }
    }
}

