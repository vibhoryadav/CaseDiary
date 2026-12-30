package com.casediary.app

import android.app.Application
import com.casediary.app.di.AppContainer

class CaseDiaryApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
