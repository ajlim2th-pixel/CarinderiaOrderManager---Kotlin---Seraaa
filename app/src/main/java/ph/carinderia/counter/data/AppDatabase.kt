package ph.carinderia.counter.data

import androidx.room.*

@Database(
    entities = [
        OrderMessageEntity::class,
        CaptureReceiptEntity::class,
        VoiceJobEntity::class,
        CounterSettingsEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun orders(): OrderDao
    abstract fun receipts(): CaptureReceiptDao
    abstract fun jobs(): VoiceJobDao
    abstract fun settings(): CounterSettingsDao
}

