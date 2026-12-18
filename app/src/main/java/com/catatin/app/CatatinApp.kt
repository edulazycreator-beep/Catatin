package com.catatin.app

import android.app.Application
import com.catatin.app.data.AppDatabase
import com.catatin.app.data.Prefs
import com.catatin.app.data.Repository
import com.catatin.app.reminder.ReminderWorker

class CatatinApp : Application() {
    lateinit var repository: Repository
        private set
    lateinit var prefs: Prefs
        private set

    override fun onCreate() {
        super.onCreate()
        repository = Repository(AppDatabase.build(this))
        prefs = Prefs(this)
        ReminderWorker.createChannel(this)
        ReminderWorker.schedule(this)
    }
}
