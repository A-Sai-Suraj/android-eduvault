package com.eduvault

import android.app.Application
import com.eduvault.di.AppContainer

class EduVaultApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
