package ph.carinderia.counter.data

import androidx.room.*

@Entity(tableName = "counter_settings")
data class CounterSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val isMuted: Boolean = false,
    @ColumnInfo(name = "reminder_minutes", defaultValue = "3") val reminderMinutes: Int = 3,
    @ColumnInfo(name = "last_sms_at") val lastSmsAt: Long? = null,
    @ColumnInfo(name = "last_messenger_at") val lastMessengerAt: Long? = null,
    @ColumnInfo(name = "ignored_group_chats", defaultValue = "''") val ignoredGroupChats: String = ""
) {
    fun ignoredGcList(): List<String> =
        ignoredGroupChats.split("|").map { it.trim() }.filter { it.isNotBlank() }
}
