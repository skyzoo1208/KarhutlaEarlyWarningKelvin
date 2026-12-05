package com.kelvin.karhutla

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate

class KarhutlaApp:Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs=getSharedPreferences("appearance", MODE_PRIVATE)
        AppCompatDelegate.setDefaultNightMode(
            if(prefs.getBoolean("dark",false))AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager=getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(NotificationChannel("status_demo","Status laporan (simulasi)",NotificationManager.IMPORTANCE_DEFAULT).apply {
                description="Perubahan status pada perangkat ini; bukan pesan instansi resmi"
            })
        }
    }
}
