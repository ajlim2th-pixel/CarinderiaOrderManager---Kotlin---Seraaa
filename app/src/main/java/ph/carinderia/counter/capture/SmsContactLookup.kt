package ph.carinderia.counter.capture

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract.PhoneLookup
import android.telephony.PhoneNumberUtils

object SmsContactLookup {
    fun key(address: String): String {
        if (!address.matches(Regex("[+0-9() .-]+"))) return address
        return PhoneNumberUtils.formatNumberToE164(address, "PH") ?: PhoneNumberUtils.normalizeNumber(address)
    }

    fun displayName(context: Context, address: String): String {
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return address
        val cancel = CancellationSignal()
        val handler = Handler(Looper.getMainLooper())
        val expire = Runnable { cancel.cancel() }
        handler.postDelayed(expire, 900)
        return try {
            for (number in listOf(address, key(address)).distinct()) {
                val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
                val name = context.contentResolver.query(uri, arrayOf(PhoneLookup.DISPLAY_NAME),
                    null, null, null, cancel)?.use { if (it.moveToFirst()) it.getString(0) else null }
                if (!name.isNullOrBlank()) return name
            }
            address
        } catch (_: RuntimeException) { address }
        finally { handler.removeCallbacks(expire) }
    }
}
