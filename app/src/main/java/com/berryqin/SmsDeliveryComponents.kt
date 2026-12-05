package com.berryqin

import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.telephony.SmsManager
import android.telephony.SmsMessage
import android.provider.Telephony
import android.widget.Toast

/** Stores an incoming SMS when QinBerry is explicitly selected as the default SMS app. */
class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return
        val address = messages.firstOrNull()?.displayOriginatingAddress
            ?: messages.firstOrNull()?.originatingAddress
            ?: return
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val receivedAt = messages.minOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, receivedAt)
            put(Telephony.Sms.DATE_SENT, 0L)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.SEEN, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
        }
        runCatching {
            context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
        }.onFailure {
            Toast.makeText(context, "Не удалось сохранить входящее SMS", Toast.LENGTH_LONG).show()
        }
    }
}

/** Respond-via-message handler used by Android when QinBerry is the default SMS app. */
class RespondViaMessageService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val address = intent?.data?.schemeSpecificPart.orEmpty()
        val body = intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        if (address.isNotBlank() && body.isNotBlank()) {
            runCatching {
                @Suppress("DEPRECATION")
                val manager = if (android.os.Build.VERSION.SDK_INT >= 31) {
                    getSystemService(SmsManager::class.java)
                } else {
                    SmsManager.getDefault()
                }
                val parts = manager.divideMessage(body)
                if (parts.size == 1) manager.sendTextMessage(address, null, body, null, null)
                else manager.sendMultipartTextMessage(address, null, parts, null, null)
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}

/** Declared for the SMS role contract; MMS payload decoding is not implemented in this release. */
class MmsWapPushReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // QinBerry currently implements SMS, not MMS.
    }
}
