package ph.carinderia.counter.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import ph.carinderia.counter.R
import ph.carinderia.counter.data.MessageSource

val MessageSource.label: String
    get() = if (this == MessageSource.SMS) "SMS" else "Messenger"

@Composable
fun ChannelLogo(source: MessageSource, modifier: Modifier = Modifier) {
    val icon = if (source == MessageSource.SMS) R.drawable.ic_source_sms else R.drawable.ic_source_messenger
    Image(painterResource(icon), source.label, modifier)
}
