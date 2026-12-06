package ph.carinderia.counter.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ph.carinderia.counter.data.*
import ph.carinderia.counter.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatter = DateTimeFormatter.ofPattern("MMM d · h:mm a", Locale.ENGLISH)
    .withZone(ZoneId.of("Asia/Manila"))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderDashboard(
    order: OrderMessageEntity?,
    parentOrder: OrderMessageEntity?,
    muted: Boolean,
    model: OrderViewModel,
    modifier: Modifier
) {
    val ctx = LocalContext.current
    var deleting by remember(order?.id) { mutableStateOf(false) }
    var editingUpdate by remember(order?.id) { mutableStateOf(false) }
    var messengerWarning by remember(order?.id) { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier.fillMaxHeight().background(PanelColor).padding(10.dp)) {
        if (order == null) {
            Text(
                "Pumili ng message sa kaliwa",
                Modifier.align(Alignment.Center),
                color = SecondaryText,
                textAlign = TextAlign.Center
            )
            return@BoxWithConstraints
        }

        val large = maxWidth >= 340.dp
        val font = if (large) 26.sp else 21.sp

        key(order.id) {
            var editedSummary by remember(order.id, parentOrder?.id) {
                mutableStateOf(parentOrder?.summaryLine?.ifBlank { parentOrder.messageText } ?: order.summaryLine)
            }
            var editedPickup by remember(order.id, parentOrder?.id) {
                mutableStateOf(
                    OrderRepository.extractPickupTime(order.messageText)
                        ?: parentOrder?.pickupTime
                        ?: order.pickupTime
                        ?: ""
                )
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (order.ticketNumber > 0 && order.messageType == "ORDER") {
                        Surface(color = UnreadBlue, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                "#${order.ticketNumber}",
                                Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Text(
                        order.senderName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChannelLogo(order.source, Modifier.size(18.dp))
                    Text(order.source.label, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "· ${formatter.format(Instant.ofEpochMilli(order.timestamp))}",
                        color = SecondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!order.pickupTime.isNullOrBlank()) {
                        Text(
                            "· Pickup ${order.pickupTime}",
                            color = Color(0xFF9AC6FF),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    val statusLabel = when {
                        order.messageType == "CHAT" -> "Mensahe lang"
                        order.status == OrderStatus.NEW -> "New"
                        order.status == OrderStatus.PREPARING -> "Preparing"
                        order.status == OrderStatus.DELIVERING -> "Delivering"
                        else -> "Done"
                    }
                    Text(
                        "· $statusLabel",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { model.replay(order.id) },
                        enabled = !muted,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Replay Voice", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            messengerWarning = ExternalApps.openSource(ctx, MessageSource.MESSENGER)
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Open Messenger", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                }
                messengerWarning?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (order.needsFollowUpReview) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF28241C)),
                        border = BorderStroke(1.dp, Color(0xFFFFB74D)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (parentOrder != null)
                                    "May bukas na order si ${order.senderName} (#${parentOrder.ticketNumber}: ${parentOrder.summaryLine.ifBlank { parentOrder.messageText }})"
                                else
                                    "Follow-up message mula kay ${order.senderName}",
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall
                            )

                            if (!editingUpdate) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (parentOrder != null) {
                                        Button(
                                            onClick = { editingUpdate = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E89FF))
                                        ) {
                                            Text("I-update #${parentOrder.ticketNumber}", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Button(onClick = { model.promoteToNewOrder(order.id) }) {
                                        Text("Bagong order")
                                    }
                                    OutlinedButton(onClick = { model.markMessageOnly(order.id) }) {
                                        Text("Mensahe lang")
                                    }
                                }
                            } else if (parentOrder != null) {
                                OutlinedTextField(
                                    value = editedSummary,
                                    onValueChange = { editedSummary = it },
                                    label = { Text("Order summary") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = editedPickup,
                                    onValueChange = { editedPickup = it },
                                    label = { Text("Pickup time (hal. 12:30)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            model.attachFollowUp(order.id, parentOrder.id, editedSummary, editedPickup)
                                            editingUpdate = false
                                        }
                                    ) {
                                        Text("I-save")
                                    }
                                    TextButton(onClick = { editingUpdate = false }) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = CardColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val displayMain = order.summaryLine.ifBlank { order.messageText }
                        Text(
                            displayMain,
                            color = Color.White,
                            fontSize = font,
                            fontWeight = FontWeight.Bold,
                            lineHeight = if (large) 34.sp else 28.sp,
                            textAlign = TextAlign.Center
                        )

                        if (order.summaryLine.isNotBlank() && order.summaryLine != order.messageText) {
                            HorizontalDivider(color = SelectionColor)
                            Text(
                                "Unang mensahe: ${order.messageText}",
                                color = SecondaryText,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (order.attachedUpdates.isNotBlank()) {
                            HorizontalDivider(color = SelectionColor)
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Mga follow-up:", color = Color(0xFF9AC6FF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(order.attachedUpdates, color = SecondaryText, fontSize = 14.sp)
                            }
                        }
                    }
                }

                // Status Buttons: Preparing, Delivering, Done
                if (order.messageType == "ORDER" && !order.needsFollowUpReview) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { model.transitionWithUndo(order, OrderStatus.PREPARING) },
                            enabled = order.status == OrderStatus.NEW,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text("Preparing", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { model.transitionWithUndo(order, OrderStatus.DELIVERING) },
                            enabled = order.status == OrderStatus.NEW || order.status == OrderStatus.PREPARING,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text("Delivering", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { model.transitionWithUndo(order, OrderStatus.DONE) },
                            enabled = order.status != OrderStatus.DONE,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = { deleting = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                } else {
                    TextButton(onClick = { deleting = true }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (deleting) {
            AlertDialog(
                onDismissRequest = { deleting = false },
                title = { Text("Delete this message?") },
                text = { Text("This removes the message from ${order.senderName}.") },
                confirmButton = {
                    TextButton(onClick = { deleting = false; model.delete(order.id) }) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleting = false }) { Text("Cancel") }
                }
            )
        }
    }
}
