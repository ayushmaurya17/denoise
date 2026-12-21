package com.am17.denoise

import android.app.Application
import com.am17.denoise.data.AppContainer

class DenoiseApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
