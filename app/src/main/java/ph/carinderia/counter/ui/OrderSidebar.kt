package ph.carinderia.counter.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import ph.carinderia.counter.data.*
import ph.carinderia.counter.ui.theme.*

@Composable
fun OrderSidebar(
    items: List<OrderListItem>,
    selected: Long?,
    select: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier
) {
    val listState = rememberLazyListState()
    val topId = items.firstOrNull()?.id

    LaunchedEffect(topId) {
        if (topId != null && listState.firstVisibleItemIndex <= 1) {
            listState.animateScrollToItem(0)
        }
    }

    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(15000)
        }
    }

    Column(modifier.fillMaxHeight().background(SidebarColor).padding(horizontal = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Inbox",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            if (items.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 28.dp)
                ) {
                    Text(
                        "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(items, key = { it.id }) { order ->
                val age = ((now - order.timestamp) / 60000).coerceAtLeast(0)
                val time = when {
                    age == 0L -> "now"
                    age < 60 -> "${age}m"
                    age < 1440 -> "${age / 60}h"
                    else -> "${age / 1440}d"
                }
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected == order.id) SelectionColor else Color.Transparent)
                        .clickable { select(order.id) }
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    val compact = maxWidth < 165.dp
                    val avatarSize = if (compact) 28.dp else 40.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(avatarSize)) {
                            Box(
                                Modifier.fillMaxSize().background(Color(0xFF445872), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val initials = order.senderName.split(' ').filter(String::isNotBlank).take(2)
                                    .joinToString("") { it.take(1).uppercase() }
                                Text(
                                    initials.ifBlank { "?" },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (compact) 11.sp else 14.sp,
                                    maxLines = 1
                                )
                            }
                            ChannelLogo(
                                order.source,
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(if (compact) 13.dp else 17.dp)
                                    .background(SidebarColor, CircleShape)
                                    .padding(1.dp)
                            )
                        }
                        Spacer(Modifier.width(if (compact) 6.dp else 8.dp))
                        Column(Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val titlePrefix = if (order.ticketNumber > 0 && order.messageType == "ORDER") "#${order.ticketNumber} · " else ""
                                Text(
                                    titlePrefix + order.senderName,
                                    Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (compact) 13.sp else 15.sp,
                                    color = Color.White
                                )
                                if (!order.isRead) {
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        Modifier
                                            .size(7.dp)
                                            .background(UnreadBlue, CircleShape)
                                            .semantics { contentDescription = "Unread" }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    order.preview.replace('\n', ' '),
                                    Modifier.weight(1f),
                                    color = SecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    " · $time",
                                    color = SecondaryText,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            val badgeText = when {
                                order.needsFollowUpReview -> "Follow-up?"
                                order.messageType == "CHAT" -> "Mensahe lang"
                                !order.pickupTime.isNullOrBlank() -> "Pickup ${order.pickupTime}"
                                order.isTest -> "Test"
                                else -> null
                            }
                            if (badgeText != null) {
                                val badgeColor = when {
                                    order.needsFollowUpReview -> Color(0xFFFFB74D)
                                    !order.pickupTime.isNullOrBlank() -> Color(0xFF9AC6FF)
                                    else -> SecondaryText
                                }
                                Text(
                                    badgeText,
                                    color = badgeColor,
                                    fontSize = 11.sp,
                                    fontWeight = if (order.needsFollowUpReview) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
