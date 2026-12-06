package ph.carinderia.counter.ui.theme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SidebarColor = Color(0xFF1C1E21)
val PanelColor = Color(0xFF121212)
val CardColor = Color(0xFF1E2024)
val SelectionColor = Color(0xFF2C2E33)
val UnreadBlue = Color(0xFF2E89FF)
val SecondaryText = Color(0xFFBBC1CB)

@Composable fun CounterTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF9AC6FF),
        secondary = Color(0xFF95D1AE), surface = CardColor, background = PanelColor), content = content)
}
