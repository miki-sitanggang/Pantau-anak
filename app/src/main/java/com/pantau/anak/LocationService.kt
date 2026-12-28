package com.pantau.anak

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.*

class LocationService : Service() {
    private lateinit var fused: FusedLocationProviderClient
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)
        startForeground(1, notif())
        scope.launch {
            while (isActive) {
                kirim()
                delay(5 * 60 * 1000L)
            }
        }
    }

    private fun notif(): Notification {
        val ch = "pantau"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(ch, "Pemantauan", NotificationManager.IMPORTANCE_LOW))
        }
        return NotificationCompat.Builder(this, ch)
            .setContentTitle("Pemantauan aktif")
            .setContentText("lokasi dikirim ke orang tua")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .build()
    }

    private fun kirim() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        try {
            fused.lastLocation.addOnSuccessListener { loc ->
                if (loc == null) return@addOnSuccessListener
                db.collection("anak").document(uid).collection("lokasi").add(mapOf(
                    "lat" to loc.latitude,
                    "lng" to loc.longitude,
                    "acc" to loc.accuracy,
                    "ts" to System.currentTimeMillis()
                ))
                db.collection("anak").document(uid).set(mapOf(
                    "battery" to battery(),
                    "updated" to System.currentTimeMillis()
                ), SetOptions.merge())
            }
        } catch (e: SecurityException) {}
    }

    private fun battery(): Int {
        val bm = getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        return bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
