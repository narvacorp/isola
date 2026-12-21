package com.example.live

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.launcher.LiveNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReplyRecipientTest {
    @Suppress("DEPRECATION")
    private fun action(request: Int, resultKey: String = "reply"): Notification.Action {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent("com.example.REPLY").setPackage(context.packageName)
        val pending = PendingIntent.getBroadcast(context, request, intent, PendingIntent.FLAG_MUTABLE)
        return Notification.Action.Builder(0, "Rispondi", pending)
            .addRemoteInput(RemoteInput.Builder(resultKey).build()).build()
    }

    @Test fun bozzaLegataAlDestinatarioEAllAzione() {
        val item = LiveNotification("k", "chat", "Chat", "Anna", "Ciao", 100,
            LiveNotification.Kind.MESSAGE, replyAction = action(1), conversationId = "a", conversationTitle = "Chat A")
        val recipient = item.replyRecipient
        assertNotNull(recipient)
        assertEquals(recipient, item.copy(text = "Ancora ciao", postTime = 200, replyAction = action(1)).replyRecipient)
        assertNotEquals(recipient, item.copy(conversationId = "b").replyRecipient)
        assertNotEquals(recipient, item.copy(conversationTitle = "Chat B").replyRecipient)
        assertNotEquals(recipient, item.copy(title = "Bruno").replyRecipient)
        assertNotEquals(recipient, item.copy(replyAction = action(2)).replyRecipient)
        assertNotEquals(recipient, item.copy(replyAction = action(1, "other")).replyRecipient)
        assertNull(item.copy(replyAction = null).replyRecipient)
        assertNull(item.copy(conversationId = null).replyRecipient)
    }
}
