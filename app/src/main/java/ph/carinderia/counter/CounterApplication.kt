package ph.carinderia.counter

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import ph.carinderia.counter.data.*
import ph.carinderia.counter.speech.OrderTtsManager

class CounterApplication : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val listenerConnected = MutableStateFlow(false)
    val captureIssue = MutableStateFlow<String?>(null)
    val speech by lazy { OrderTtsManager(this) }
    val repository by lazy {
        OrderRepository(
            Room.databaseBuilder(this, AppDatabase::class.java, "counter.db")
                .fallbackToDestructiveMigration(true)
                .build(),
            speech
        )
    }

    override fun onCreate() {
        super.onCreate()
        speech.start(scope)
    }
}
