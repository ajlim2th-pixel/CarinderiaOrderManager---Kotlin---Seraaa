package ph.carinderia.counter.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ph.carinderia.counter.data.CounterSettingsEntity
import ph.carinderia.counter.data.MessageSource
import ph.carinderia.counter.data.OrderStatus
import ph.carinderia.counter.ui.theme.*

@Composable
fun OrderDashboardScreen(model: OrderViewModel) {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var status by remember { mutableStateOf(SetupStatus.read(ctx)) }
    var setup by rememberSaveable { mutableStateOf(false) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycle, ctx) {
        val watcher = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) status = SetupStatus.read(ctx)
        }
        lifecycle.addObserver(watcher)
        onDispose { lifecycle.removeObserver(watcher) }
    }

    val items by model.orders.collectAsStateWithLifecycle()
    val waitingNewCount by model.waitingNewCount.collectAsStateWithLifecycle()
    val settingsState by model.settings.collectAsStateWithLifecycle()
    val settings = settingsState ?: CounterSettingsEntity()
    val selection by model.selectedId.collectAsStateWithLifecycle()
    val detail by model.detail.collectAsStateWithLifecycle()
    val parentOrder by model.openParentOrder.collectAsStateWithLifecycle()
    val muted by model.muted.collectAsStateWithLifecycle()
    val connected by model.connected.collectAsStateWithLifecycle()
    val voiceIssue by model.speechIssue.collectAsStateWithLifecycle()
    val captureIssue by model.captureIssue.collectAsStateWithLifecycle()
    val undoAction by model.undoAction.collectAsStateWithLifecycle()

    Surface(color = PanelColor) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(
                        onClick = { setup = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(if (connected) "Setup" else "Finish setup", maxLines = 1, softWrap = false)
                    }
                    TextButton(
                        onClick = { model.setMuted(!muted) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(if (muted) "Unmute" else "Mute", maxLines = 1, softWrap = false)
                    }
                    TextButton(
                        onClick = model::testOrder,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Test", maxLines = 1, softWrap = false)
                    }

                    if (waitingNewCount > 0 || muted) {
                        Surface(
                            color = if (muted && waitingNewCount > 0) Color(0xFFFF9F0A) else SelectionColor,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                "$waitingNewCount new",
                                Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                color = if (muted && waitingNewCount > 0) Color.Black else Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF18191C))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Huling Messenger: ${formatLastReceived(settings.lastMessengerAt)}", color = SecondaryText, style = MaterialTheme.typography.labelSmall)
                }

                val issue = voiceIssue ?: captureIssue ?: when {
                    !connected -> "Messenger listener disconnected"
                    else -> null
                }
                if (issue != null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(SelectionColor)
                            .clickable { setup = true }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            issue,
                            Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (issue.contains("Messenger", ignoreCase = true)) {
                            TextButton(onClick = { ExternalApps.openSource(ctx, MessageSource.MESSENGER) }) {
                                Text("Messenger", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxSize()) {
                    OrderSidebar(
                        items = items,
                        selected = selection,
                        select = model::select,
                        onClearAll = { showClearConfirm = true },
                        modifier = Modifier.weight(0.38f)
                    )
                    OrderDashboard(
                        order = detail?.takeIf { it.id == selection },
                        parentOrder = parentOrder,
                        muted = muted,
                        model = model,
                        modifier = Modifier.weight(0.62f)
                    )
                }
            }

            undoAction?.let { action ->
                val stageText = when (action.newStatus) {
                    OrderStatus.PREPARING -> "Preparing"
                    OrderStatus.DELIVERING -> "Delivering"
                    OrderStatus.DONE -> "Done"
                    OrderStatus.NEW -> "New"
                }
                Surface(
                    color = Color(0xFF2C2E33),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth(0.90f)
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "#${action.ticketNumber} (${action.senderName}) → $stageText",
                            Modifier.weight(1f),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(onClick = { model.performUndo() }) {
                            Text("Undo", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { model.dismissUndo() }) {
                            Text("OK")
                        }
                    }
                }
            }
        }
    }

    if (setup) {
        SetupScreen(
            status = status,
            connected = connected,
            settings = settings,
            onReminderChange = model::setReminderMinutes,
            onAddIgnoredGc = model::addIgnoredGc,
            onRemoveIgnoredGc = model::removeIgnoredGc,
            refresh = { status = SetupStatus.read(ctx) },
            dismiss = { setup = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Messages?") },
            text = { Text("Mabubura ang lahat ng message sa inbox. Hindi na ito maibabalik.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        model.clearAllOrders()
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
