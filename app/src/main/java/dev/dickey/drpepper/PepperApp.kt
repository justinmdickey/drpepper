package dev.dickey.drpepper

import android.app.Application
import androidx.room.Room
import dev.dickey.drpepper.data.PepperDatabase
import dev.dickey.drpepper.data.PepperRepository
import dev.dickey.drpepper.data.SettingsStore
import dev.dickey.drpepper.data.UpdateChecker

class PepperApp : Application() {
    lateinit var container: Container
        private set

    override fun onCreate() {
        super.onCreate()
        container = Container(this)
    }

    class Container(app: PepperApp) {
        val settings = SettingsStore(app)
        val database: PepperDatabase = Room.databaseBuilder(app, PepperDatabase::class.java, "drpepper.db").build()
        val repository = PepperRepository(database.dao())
        val updateChecker = UpdateChecker()
    }
}