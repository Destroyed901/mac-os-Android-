package com.sequoia.desktop

import android.app.Application
import com.sequoia.desktop.core.data.PreferencesRepository

class SequoiaApplication : Application() {
    lateinit var preferencesRepository: PreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(applicationContext)
    }
}
