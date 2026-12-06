package ph.carinderia.counter.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceJobDao {
    @Query("""
        SELECT j.orderId, j.token, o.sender_name AS sender, o.message_text AS body, o.source AS source
        FROM voice_jobs j
        INNER JOIN orders o ON o.id = j.orderId
        WHERE j.state = 'PENDING'
        ORDER BY j.createdAt ASC, j.orderId ASC
        LIMIT 1
    """)
    fun observeNext(): Flow<VoiceTicket?>

    @Query("SELECT * FROM voice_jobs WHERE orderId = :id")
    suspend fun get(id: Long): VoiceJobEntity?

    @Upsert
    suspend fun save(job: VoiceJobEntity)

    @Query("UPDATE voice_jobs SET state = 'PLAYING' WHERE token = :token AND state = 'PENDING'")
    suspend fun claim(token: String): Int

    @Query("DELETE FROM voice_jobs WHERE token = :token")
    suspend fun finish(token: String)

    @Query("DELETE FROM voice_jobs")
    suspend fun recover()

    @Query("DELETE FROM voice_jobs")
    suspend fun clear()
}
