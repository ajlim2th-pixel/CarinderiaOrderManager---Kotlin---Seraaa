package ph.carinderia.counter.data

import androidx.room.TypeConverter

class RoomConverters {
    @TypeConverter fun sourceName(value: MessageSource): String = value.name
    @TypeConverter fun source(value: String): MessageSource = MessageSource.valueOf(value)
    @TypeConverter fun statusName(value: OrderStatus): String = value.name
    @TypeConverter fun status(value: String): OrderStatus = OrderStatus.valueOf(value)
}
