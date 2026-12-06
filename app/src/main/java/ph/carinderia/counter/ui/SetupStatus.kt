package ph.carinderia.counter.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import ph.carinderia.counter.capture.MessengerNotificationListener

data class SetupStatus(val sms: Boolean, val contacts: Boolean, val listener: Boolean, val exempt: Boolean) {
    companion object {
        fun read(ctx: Context): SetupStatus {
            fun granted(p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
            val access = ctx.getSystemService(NotificationManager::class.java)
                .isNotificationListenerAccessGranted(ComponentName(ctx, MessengerNotificationListener::class.java))
            return SetupStatus(granted(Manifest.permission.RECEIVE_SMS), granted(Manifest.permission.READ_CONTACTS),
                access, ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName))
        }
    }
}
