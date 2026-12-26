package com.alisa.mealplan

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.alisa.mealplan.data.AppDatabase
import com.alisa.mealplan.notif.NotifChannels
import com.alisa.mealplan.notif.ReminderWorker
import java.util.concurrent.TimeUnit

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDatabase.init(this)
        NotifChannels.ensure(this)
        // Проверка времени приёмов каждые 15 минут
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "meal_reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
