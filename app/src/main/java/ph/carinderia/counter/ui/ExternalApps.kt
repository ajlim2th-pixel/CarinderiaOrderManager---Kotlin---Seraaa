package ph.carinderia.counter.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import ph.carinderia.counter.data.MessageSource

object ExternalApps {
    private val messengerPackages = listOf("com.facebook.orca", "com.facebook.mlite")

    fun openSource(context: Context, source: MessageSource): String? {
        return when (source) {
            MessageSource.MESSENGER -> openMessenger(context)
            MessageSource.SMS -> openSms(context)
        }
    }

    private fun openMessenger(context: Context): String? {
        val pm = context.packageManager
        for (pkg in messengerPackages) {
            val launch = pm.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) {
                return null
            }
        }

        val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse("fb-messenger://threads")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(deepLink) }.isSuccess) {
            return null
        }

        return "Hindi mabuksan ang Messenger. I-check kung naka-install ang Messenger app."
    }

    private fun openSms(context: Context): String? {
        val defaultSms = Telephony.Sms.getDefaultSmsPackage(context)
        val launch = defaultSms?.let { context.packageManager.getLaunchIntentForPackage(it) }
            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (runCatching { context.startActivity(launch) }.isSuccess) {
            null
        } else {
            "Hindi mabuksan ang Messages app sa phone na ito."
        }
    }
}
