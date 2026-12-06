package ph.carinderia.counter.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CounterSettingsDao {
    @Query("SELECT * FROM counter_settings WHERE id = 1")
    fun observeSettings(): Flow<CounterSettingsEntity?>

    @Query("SELECT * FROM counter_settings WHERE id = 1")
    suspend fun getSettings(): CounterSettingsEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM counter_settings WHERE id = 1 AND isMuted = 1)")
    fun observeMuted(): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM counter_settings WHERE id = 1 AND isMuted = 1)")
    suspend fun muted(): Boolean

    @Upsert
    suspend fun save(settings: CounterSettingsEntity)
}
