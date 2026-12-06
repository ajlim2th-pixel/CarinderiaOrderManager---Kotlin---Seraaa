package ph.carinderia.counter.data

import androidx.room.*

@Entity(
    tableName = "voice_jobs",
    foreignKeys = [ForeignKey(entity = OrderMessageEntity::class, parentColumns = ["id"], childColumns = ["orderId"], onDelete = ForeignKey.CASCADE)]
)
data class VoiceJobEntity(
    @PrimaryKey val orderId: Long,
    val createdAt: Long,
    val token: String = java.util.UUID.randomUUID().toString(),
    val state: String = "PENDING",
    val repeatRequested: Boolean = false
)

data class VoiceTicket(
    val orderId: Long,
    val token: String,
    val sender: String,
    val body: String,
    val source: String
)
