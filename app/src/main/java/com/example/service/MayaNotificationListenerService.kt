package com.example.service

import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "MayaWhatsAppListener"

data class WhatsAppIncomingMessage(
    val id: String,
    val notificationKey: String,
    val sender: String,
    val text: String,
    val packageName: String,
    val timestampMillis: Long,
    val canDirectReply: Boolean,
    val seenInMaya: Boolean = false,
    val repliedText: String? = null
)

object WhatsAppInboxBus {
    private val replyActions = LinkedHashMap<String, Pair<Notification.Action, Array<RemoteInput>>>()

    private val _messages = MutableStateFlow<List<WhatsAppIncomingMessage>>(emptyList())
    val messages: StateFlow<List<WhatsAppIncomingMessage>> = _messages.asStateFlow()

    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

    fun setServiceConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    fun onWhatsAppNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification?.extras ?: return
        val sender = (extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: extras.getCharSequence(Notification.EXTRA_TITLE))?.toString()?.trim().orEmpty()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()

        if (sender.isBlank() || body.isBlank()) return
        // Ignore WhatsApp summary notifications like "3 messages from 2 chats"
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val replyPair = findReplyAction(sbn.notification)
        val msgId = "${sbn.key}_${sbn.postTime}"
        if (replyPair != null) {
            synchronized(replyActions) {
                replyActions[msgId] = replyPair
                if (replyActions.size > 40) {
                    val oldest = replyActions.keys.firstOrNull()
                    if (oldest != null) replyActions.remove(oldest)
                }
            }
        }

        val item = WhatsAppIncomingMessage(
            id = msgId,
            notificationKey = sbn.key,
            sender = sender,
            text = body,
            packageName = sbn.packageName,
            timestampMillis = sbn.postTime,
            canDirectReply = replyPair != null
        )

        _messages.update { current ->
            if (current.any { it.id == msgId }) current
            else (listOf(item) + current).take(30)
        }
    }

    fun markSeen(messageId: String) {
        _messages.update { list ->
            list.map { if (it.id == messageId) it.copy(seenInMaya = true) else it }
        }
    }

    fun sendDirectReply(context: Context, messageId: String, replyText: String): Result<Unit> {
        val cleanReply = replyText.trim()
        if (cleanReply.isEmpty()) return Result.failure(IllegalArgumentException("Reply text is empty"))

        val actionPair = synchronized(replyActions) { replyActions[messageId] }
            ?: return Result.failure(IllegalStateException("Direct reply action is no longer active for this message."))

        return try {
            val (action, remoteInputs) = actionPair
            val intent = Intent()
            val bundle = Bundle()
            for (input in remoteInputs) {
                bundle.putCharSequence(input.resultKey, cleanReply)
            }
            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            action.actionIntent.send(context, 0, intent)
            _messages.update { list ->
                list.map {
                    if (it.id == messageId) it.copy(seenInMaya = true, repliedText = cleanReply)
                    else it
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Direct reply failed", e)
            Result.failure(e)
        }
    }

    private fun findReplyAction(notification: Notification): Pair<Notification.Action, Array<RemoteInput>>? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val inputs = action.remoteInputs
            if (!inputs.isNullOrEmpty() && action.actionIntent != null) {
                return action to inputs
            }
        }
        return null
    }
}

class MayaNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        WhatsAppInboxBus.setServiceConnected(true)
        try {
            activeNotifications?.forEach { sbn ->
                if (isWhatsAppPackage(sbn.packageName)) {
                    WhatsAppInboxBus.onWhatsAppNotification(sbn)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read active notifications on connect", e)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        WhatsAppInboxBus.setServiceConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (isWhatsAppPackage(sbn.packageName)) {
            WhatsAppInboxBus.onWhatsAppNotification(sbn)
        }
    }

    companion object {
        private fun isWhatsAppPackage(pkg: String?): Boolean =
            pkg == "com.whatsapp" || pkg == "com.whatsapp.w4b"

        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val component = ComponentName(context, MayaNotificationListenerService::class.java)
            return flat.split(":").any {
                ComponentName.unflattenFromString(it) == component
            }
        }
    }
}
