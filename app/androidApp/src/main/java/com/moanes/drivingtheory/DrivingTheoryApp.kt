package com.moanes.drivingtheory

import android.app.Application
import com.moanes.drivingtheory.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class DrivingTheoryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@DrivingTheoryApp)
            modules(appModule)
        }
    }
}
