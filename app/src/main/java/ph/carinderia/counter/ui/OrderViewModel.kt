package ph.carinderia.counter.ui

import android.app.Application
import androidx.lifecycle.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import ph.carinderia.counter.CounterApplication
import ph.carinderia.counter.data.*

data class StatusUndoAction(
    val orderId: Long,
    val ticketNumber: Int,
    val senderName: String,
    val previousStatus: OrderStatus,
    val newStatus: OrderStatus
)

@OptIn(ExperimentalCoroutinesApi::class)
class OrderViewModel(application: Application, private val saved: SavedStateHandle) : AndroidViewModel(application) {
    private val app = application as CounterApplication
    private val repo = app.repository

    val orders = repo.orders.observeNewestFirst()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waitingNewCount = repo.orders.observeWaitingNewCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val settings = repo.settings.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CounterSettingsEntity())

    val selectedId = saved.getStateFlow<Long?>("selection", null)

    val detail = selectedId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repo.orders.observeById(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val openParentOrder = detail.flatMapLatest { current ->
        val parentId = current?.parentOrderId
        if (current != null && current.needsFollowUpReview && parentId != null) {
            repo.orders.observeById(parentId)
        } else {
            flowOf(null)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val muted = repo.settings.observeMuted()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val speechIssue = app.speech.issue
    val captureIssue = app.captureIssue
    val connected = app.listenerConnected

    private val _undoAction = MutableStateFlow<StatusUndoAction?>(null)
    val undoAction: StateFlow<StatusUndoAction?> = _undoAction.asStateFlow()
    private var undoClearJob: Job? = null

    private fun change(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                captureIssue.value = "Could not save the change. Check available storage and try again."
            }
        }
    }

    fun select(id: Long) {
        saved["selection"] = id
        change { repo.orders.markRead(id) }
    }

    fun setMuted(value: Boolean) = change { repo.setMuted(value) }
    fun setReminderMinutes(minutes: Int) = change { repo.setReminderMinutes(minutes) }
    fun addIgnoredGc(name: String) = change {
        val clean = name.trim()
        if (clean.isBlank()) return@change
        val current = settings.value?.ignoredGcList().orEmpty()
        repo.setIgnoredGroupChats(current + clean)
    }

    fun removeIgnoredGc(name: String) = change {
        val current = settings.value?.ignoredGcList().orEmpty()
        repo.setIgnoredGroupChats(current.filterNot { it.equals(name, ignoreCase = true) })
    }
    fun replay(id: Long) = change { repo.replay(id) }

    fun transitionWithUndo(order: OrderMessageEntity, next: OrderStatus) {
        val previous = order.status
        if (previous == next) return
        change {
            repo.setOrderStatus(order.id, next)
            _undoAction.value = StatusUndoAction(
                orderId = order.id,
                ticketNumber = order.ticketNumber,
                senderName = order.senderName,
                previousStatus = previous,
                newStatus = next
            )
            undoClearJob?.cancel()
            undoClearJob = viewModelScope.launch {
                delay(6500L)
                _undoAction.value = null
            }
        }
    }

    fun performUndo() {
        val pending = _undoAction.value ?: return
        undoClearJob?.cancel()
        _undoAction.value = null
        change { repo.setOrderStatus(pending.orderId, pending.previousStatus) }
    }

    fun dismissUndo() {
        undoClearJob?.cancel()
        _undoAction.value = null
    }

    fun attachFollowUp(followUpId: Long, parentOrderId: Long, summary: String, pickupTime: String?) {
        change {
            repo.attachFollowUpToOrder(followUpId, parentOrderId, summary, pickupTime)
            saved["selection"] = parentOrderId
        }
    }

    fun promoteToNewOrder(followUpId: Long) = change { repo.promoteFollowUpToNewOrder(followUpId) }
    fun markMessageOnly(messageId: Long) = change { repo.markAsMessageOnly(messageId) }

    fun delete(id: Long) = change {
        repo.orders.deleteById(id)
        if (selectedId.value == id) saved.set<Long?>("selection", null)
    }

    fun clearAllOrders() = change {
        undoClearJob?.cancel()
        _undoAction.value = null
        saved.set<Long?>("selection", null)
        repo.clearAllOrders()
    }

    fun testOrder() = change { repo.testOrder() }
}

