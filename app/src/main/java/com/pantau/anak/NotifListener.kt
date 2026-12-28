package com.pantau.anak

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class NotifListener : NotificationListenerService() {
    private val db = FirebaseFirestore.getInstance()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: return
        val text = extras.getString(Notification.EXTRA_TEXT) ?: ""
        db.collection("anak").document(uid).collection("notif").add(mapOf(
            "app" to sbn.packageName,
            "title" to title,
            "preview" to if (text.length > 40) text.substring(0, 40) + "…" else text,
            "ts" to System.currentTimeMillis()
        ))
    }
}
