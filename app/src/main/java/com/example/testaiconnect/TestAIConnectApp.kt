package com.example.testaiconnect

import android.app.Application
import com.example.testaiconnect.DI.networkModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TestAIConnectApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TestAIConnectApp)
            modules(networkModule)
        }
    }
}
