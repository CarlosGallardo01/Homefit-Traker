package com.carlos.homefittraker

import android.app.Application
import com.carlos.homefittraker.data.AppSettingsStore
import com.google.firebase.FirebaseApp

class HomeFitApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        AppSettingsStore.init(this)
    }
}