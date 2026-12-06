package ph.carinderia.counter.capture

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import ph.carinderia.counter.CounterApplication

class MessengerNotificationListener : NotificationListenerService() {
    private val app get() = application as CounterApplication
    private val packages = setOf("com.facebook.orca", "com.facebook.mlite")
    private val parser = MessengerNotificationParser()
    private val events = Channel<Pair<StatusBarNotification, Boolean>>(Channel.UNLIMITED)

    override fun onCreate() {
        super.onCreate()
        app.scope.launch(Dispatchers.IO) {
            for ((event, posted) in events) {
                try {
                    if (posted) {
                        val ignoredGcs = app.repository.settings.getSettings()?.ignoredGcList().orEmpty()
                        val messages = parser.parse(event, ignoredGcs)
                        messages.forEach { app.repository.capture(it) }
                        if (messages.isNotEmpty() && app.captureIssue.value?.startsWith("Messenger") == true) {
                            app.captureIssue.value = null
                        }
                        if (parser.hiddenPreview) app.captureIssue.value = "Messenger preview unavailable. Check message previews in Messenger."
                    } else parser.remove(event.key)
                } catch (e: Exception) {
                    app.captureIssue.value = "Messenger capture failed. Check the conversation in Messenger."
                }
            }
        }
    }
    override fun onListenerConnected() { app.listenerConnected.value = true }
    override fun onListenerDisconnected() {
        app.listenerConnected.value = false
        try {
            requestRebind(ComponentName(this, MessengerNotificationListener::class.java))
        } catch (_: SecurityException) {
            app.captureIssue.value = "Messenger access was revoked. Open setup to reconnect."
        }
    }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName in packages) events.trySend(sbn to true)
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName in packages) events.trySend(sbn to false)
    }
    override fun onDestroy() {
        events.close()
        app.listenerConnected.value = false
        super.onDestroy()
    }
}
