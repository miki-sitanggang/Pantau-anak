package com.pantau.anak

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) {
            val pref = ctx.getSharedPreferences("pantau", Context.MODE_PRIVATE)
            if (pref.getString("uid", null) != null) {
                val svc = Intent(ctx, LocationService::class.java)
                if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(svc)
                else ctx.startService(svc)
                UsageWorker.schedule(ctx)
            }
        }
    }
}
