package ph.carinderia.counter.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Query("""
        SELECT id, ticket_number AS ticketNumber, sender_name AS senderName,
            substr(CASE WHEN summary_line != '' THEN summary_line ELSE message_text END, 1, 160) AS preview,
            source, timestamp, is_read AS isRead, status, is_test AS isTest,
            message_type AS messageType, needs_followup_review AS needsFollowUpReview,
            pickup_time AS pickupTime
        FROM orders
        ORDER BY timestamp DESC, id DESC
    """)
    fun observeNewestFirst(): Flow<List<OrderListItem>>

    @Query("SELECT COUNT(*) FROM orders WHERE message_type = 'ORDER' AND status = 'NEW' AND needs_followup_review = 0")
    fun observeWaitingNewCount(): Flow<Int>

    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeById(id: Long): Flow<OrderMessageEntity?>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getById(id: Long): OrderMessageEntity?

    @Query("SELECT COALESCE(MAX(ticket_number), 0) FROM orders")
    suspend fun maxTicketNumber(): Int

    @Query("""
        SELECT * FROM orders
        WHERE sender_key = :senderKey
          AND message_type = 'ORDER'
          AND status != 'DONE'
          AND needs_followup_review = 0
        ORDER BY timestamp DESC, id DESC
        LIMIT 1
    """)
    suspend fun findOpenOrderForSender(senderKey: String): OrderMessageEntity?

    @Query("""
        SELECT * FROM orders
        WHERE message_type = 'ORDER'
          AND status = 'NEW'
          AND needs_followup_review = 0
          AND reminded_at IS NULL
          AND timestamp <= :cutoffTimestamp
        ORDER BY timestamp ASC
        LIMIT 1
    """)
    suspend fun findNextUnacknowledgedOrder(cutoffTimestamp: Long): OrderMessageEntity?

    @Insert
    suspend fun insert(order: OrderMessageEntity): Long

    @Update
    suspend fun update(order: OrderMessageEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM orders WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Query("UPDATE orders SET is_read = 1 WHERE id = :id AND is_read = 0")
    suspend fun markRead(id: Long): Int

    @Query("UPDATE orders SET status = :next WHERE id = :id")
    suspend fun setStatus(id: Long, next: OrderStatus): Int

    @Query("UPDATE orders SET reminded_at = :remindedAt WHERE id = :id")
    suspend fun markReminded(id: Long, remindedAt: Long): Int

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM orders")
    suspend fun clearAll()
}

