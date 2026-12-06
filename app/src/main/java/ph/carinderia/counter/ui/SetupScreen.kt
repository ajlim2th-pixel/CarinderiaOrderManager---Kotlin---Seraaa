package ph.carinderia.counter.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ph.carinderia.counter.data.CounterSettingsEntity
import ph.carinderia.counter.ui.theme.SecondaryText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val healthTimeFmt = DateTimeFormatter.ofPattern("MMM d · h:mm a", Locale.ENGLISH)
    .withZone(ZoneId.of("Asia/Manila"))

fun formatLastReceived(timestamp: Long?): String {
    return if (timestamp == null || timestamp <= 0L) "Wala pa"
    else healthTimeFmt.format(Instant.ofEpochMilli(timestamp))
}

@Composable
fun SetupScreen(
    status: SetupStatus,
    connected: Boolean,
    settings: CounterSettingsEntity,
    onReminderChange: (Int) -> Unit,
    onAddIgnoredGc: (String) -> Unit = {},
    onRemoveIgnoredGc: (String) -> Unit = {},
    refresh: () -> Unit,
    dismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var warning by remember { mutableStateOf<String?>(null) }
    var gcInput by remember { mutableStateOf("") }
    val ignoredGcs = remember(settings.ignoredGroupChats) { settings.ignoredGcList() }

    fun open(intent: Intent) {
        try {
            ctx.startActivity(intent)
        } catch (_: RuntimeException) {
            warning = "Open this setting manually in Android Settings."
        }
    }

    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Counter setup & health check") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Huling totoong message (hindi Test)", fontWeight = FontWeight.Bold)
                Text("• Huling Messenger: ${formatLastReceived(settings.lastMessengerAt)}", color = SecondaryText)
                OutlinedButton(onClick = {
                    val err = ExternalApps.openSource(ctx, ph.carinderia.counter.data.MessageSource.MESSENGER)
                    if (err != null) warning = err
                }) {
                    Text("Buksan ang Messenger")
                }

                HorizontalDivider()

                Text("Ignored Messenger GCs", fontWeight = FontWeight.Bold)
                Text(
                    "Ilagay ang pangalan ng personal GC para hindi pumasok sa inbox at hindi basahin ng voice alert (tuloy pa rin ang Order GC).",
                    color = SecondaryText,
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = gcInput,
                        onValueChange = { gcInput = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Hal. Family GC") }
                    )
                    Button(
                        onClick = {
                            if (gcInput.isNotBlank()) {
                                onAddIgnoredGc(gcInput)
                                gcInput = ""
                            }
                        }
                    ) {
                        Text("Add")
                    }
                }
                if (ignoredGcs.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ignoredGcs.forEach { gcName ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• $gcName", modifier = Modifier.weight(1f))
                                TextButton(onClick = { onRemoveIgnoredGc(gcName) }) {
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Text("Messenger · " + when {
                    connected -> "Connected"
                    status.listener -> "Waiting for connection"
                    else -> "Access needed"
                }, fontWeight = FontWeight.Bold)
                Text("Enable Carinderia order capture in Notification access. Turn on Messenger notifications and message previews.")
                TextButton(onClick = { open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Notification access") }

                Text("Battery · " + if (status.exempt) "Exempt" else "Optimized", fontWeight = FontWeight.Bold)
                TextButton(onClick = { open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }) { Text("Battery settings") }

                Text("Voice · Install Filipino offline speech data. Use Test Order in airplane mode to check playback.", fontWeight = FontWeight.Bold)
                TextButton(onClick = { open(Intent("com.android.settings.TTS_SETTINGS")) }) { Text("Text-to-speech settings") }

                TextButton(onClick = {
                    open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }) { Text("App info") }

                warning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Back to orders") } }
    )
}
