package ph.carinderia.counter.data
import androidx.room.*
@Entity(tableName = "capture_receipts", indices = [Index("expiresAt")])
data class CaptureReceiptEntity(@PrimaryKey val fingerprint: String, val expiresAt: Long)
