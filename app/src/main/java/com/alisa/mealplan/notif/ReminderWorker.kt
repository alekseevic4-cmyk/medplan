package com.alisa.mealplan.notif

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.alisa.mealplan.data.MenuRepository
import com.alisa.mealplan.data.Prefs
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Каждые 15 минут проверяет, не пора ли напомнить о ближайшем приёме пищи. */
class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val context = applicationContext
        val now = LocalDateTime.now()
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val menu = MenuRepository.loadAll(context)
        val day = menu.firstOrNull { it.date == today } ?: return Result.success()

        val prefs = Prefs.get(context)
        for (meal in day.meals) {
            val mealTime = try { LocalTime.parse(meal.time) } catch (e: Exception) { continue }
            val notifyTime = mealTime.minusMinutes(15)
            val current = now.toLocalTime()
            val inWindow = current.isAfter(notifyTime) &&
                current.isBefore(mealTime.plusMinutes(1))
            val key = "$today|${meal.time}"
            val sentKey = "sent_$key"
            if (inWindow && !prefs.getBoolean(sentKey, false)) {
                NotifHelper.mealReminder(context, meal.name, meal.dish)
                // Напомнить и о воде к этому приёму: половина дневной нормы / 3
                prefs.edit().putBoolean(sentKey, true).commit()
            }
        }
        return Result.success()
    }
}
