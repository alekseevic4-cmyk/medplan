package com.alisa.mealplan.data

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences("mealplan_prefs", Context.MODE_PRIVATE)

    const val SALT_LIMIT_G = 5.0
}
