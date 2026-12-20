package com.example

import android.app.Application
import com.example.background.NotificationHelper
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.GamesRepository

class FreeGamesApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var settingsStore: SettingsStore
        private set

    lateinit var repository: GamesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        database = AppDatabase.getInstance(this)
        settingsStore = SettingsStore(this)
        repository = GamesRepository(database.gameDao(), settingsStore)
    }
}
