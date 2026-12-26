package com.alisa.mealplan.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.alisa.mealplan.R

object NotifChannels {
    const val MEALS = "meals"
    const val UPDATES = "updates"

    fun ensure(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                MEALS, "Приёмы пищи", NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Напоминания о приёмах пищи и воде" }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                UPDATES, "Обновления", NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Обновления меню и приложения" }
        )
    }
}

object NotifHelper {
    /**
     * Уведомление о приёме пищи: маленькая белая силуэтная иконка слева,
     * цвет мятный — крупная цветная иконка справа (Настройки > Уведомления).
     */
    fun mealReminder(context: Context, mealName: String, dish: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(context, NotifChannels.MEALS)
            .setSmallIcon(R.drawable.ic_stat_meal)          // белая иконка слева
            .setColor(ContextCompat.getColor(context, R.color.mint_primary)) // цветная справа
            .setContentTitle(mealName)
            .setContentText(dish)
            .setStyle(NotificationCompat.BigTextStyle().bigText(dish))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(dish.hashCode(), notification)
    }

    fun updateAvailable(context: Context, versionName: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(context, NotifChannels.UPDATES)
            .setSmallIcon(R.drawable.ic_stat_meal)
            .setColor(ContextCompat.getColor(context, R.color.mint_primary))
            .setContentTitle("Доступно обновление")
            .setContentText("Новая версия $versionName — откройте приложение, чтобы установить")
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1001, notification)
    }
}
