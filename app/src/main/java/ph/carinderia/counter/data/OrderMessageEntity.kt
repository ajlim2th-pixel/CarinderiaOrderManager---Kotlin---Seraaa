package ph.carinderia.counter.data

import androidx.room.*

enum class MessageSource { SMS, MESSENGER }
enum class OrderStatus { NEW, PREPARING, DELIVERING, DONE }

@Entity(tableName = "orders", indices = [Index(value = ["timestamp", "id"]), Index(value = ["sender_key"])])
data class OrderMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "ticket_number", defaultValue = "0") val ticketNumber: Int = 0,
    @ColumnInfo(name = "sender_name") val senderName: String,
    @ColumnInfo(name = "sender_key") val senderKey: String,
    @ColumnInfo(name = "message_text") val messageText: String,
    @ColumnInfo(name = "summary_line", defaultValue = "''") val summaryLine: String = "",
    @ColumnInfo(name = "pickup_time") val pickupTime: String? = null,
    @ColumnInfo(name = "pickup_sort_minutes", defaultValue = "99999") val pickupSortMinutes: Int = 99999,
    @ColumnInfo(name = "message_type", defaultValue = "'ORDER'") val messageType: String = "ORDER",
    @ColumnInfo(name = "needs_followup_review", defaultValue = "0") val needsFollowUpReview: Boolean = false,
    @ColumnInfo(name = "parent_order_id") val parentOrderId: Long? = null,
    @ColumnInfo(name = "attached_updates", defaultValue = "''") val attachedUpdates: String = "",
    @ColumnInfo(name = "reminded_at") val remindedAt: Long? = null,
    val source: MessageSource,
    val timestamp: Long,
    @ColumnInfo(name = "is_read", defaultValue = "0") val isRead: Boolean = false,
    @ColumnInfo(defaultValue = "'NEW'") val status: OrderStatus = OrderStatus.NEW,
    @ColumnInfo(name = "is_test", defaultValue = "0") val isTest: Boolean = false
)

data class OrderListItem(
    val id: Long,
    val ticketNumber: Int,
    val senderName: String,
    val preview: String,
    val source: MessageSource,
    val timestamp: Long,
    val isRead: Boolean,
    val status: OrderStatus,
    val isTest: Boolean,
    val messageType: String,
    val needsFollowUpReview: Boolean,
    val pickupTime: String?
)
