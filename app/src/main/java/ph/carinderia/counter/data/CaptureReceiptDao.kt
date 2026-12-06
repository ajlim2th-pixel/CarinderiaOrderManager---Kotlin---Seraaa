package ph.carinderia.counter.data
import androidx.room.*
@Dao interface CaptureReceiptDao {
    @Query("DELETE FROM capture_receipts WHERE expiresAt <= :now") suspend fun prune(now: Long)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun reserve(receipt: CaptureReceiptEntity): Long
}
