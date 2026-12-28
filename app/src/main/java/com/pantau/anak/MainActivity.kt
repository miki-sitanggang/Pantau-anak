package com.pantau.anak

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        auth = FirebaseAuth.getInstance()

        findViewById<Button>(R.id.btnLogin).setOnClickListener {
            val e = findViewById<EditText>(R.id.etEmail).text.toString().trim()
            val p = findViewById<EditText>(R.id.etPass).text.toString().trim()
            if (e.isEmpty() || p.isEmpty()) { toast("isi email & password"); return@setOnClickListener }
            auth.signInWithEmailAndPassword(e, p)
                .addOnSuccessListener {
                    getSharedPreferences("pantau", MODE_PRIVATE)
                        .edit().putString("uid", auth.currentUser?.uid).apply()
                    mintaIzin()
                }
                .addOnFailureListener { toast("login gagal: ${it.message}") }
        }

        findViewById<Button>(R.id.btnNotif).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        findViewById<Button>(R.id.btnUsage).setOnClickListener {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    private fun mintaIzin() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        val belum = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (belum.isEmpty()) mulai()
        else ActivityCompat.requestPermissions(this, belum.toTypedArray(), 100)
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, g: IntArray) {
        super.onRequestPermissionsResult(rc, p, g)
        if (rc == 100) mulai()
    }

    private fun mulai() {
        val i = Intent(this, LocationService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        UsageWorker.schedule(this)
        simpanInfo()
        toast("pemantauan aktif")
    }

    private fun simpanInfo() {
        val uid = auth.currentUser?.uid ?: return
        val apps = packageManager.getInstalledApplications(0)
            .filter { (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { it.packageName }
        FirebaseFirestore.getInstance().collection("anak").document(uid)
            .set(mapOf(
                "apps" to apps,
                "model" to Build.MODEL,
                "android" to Build.VERSION.RELEASE,
                "updated" to System.currentTimeMillis()
            ))
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
