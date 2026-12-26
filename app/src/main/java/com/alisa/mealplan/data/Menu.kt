package com.alisa.mealplan.data

import org.json.JSONObject

data class Meal(
    val time: String,
    val name: String,
    val dish: String,
    val weight: Int,
    val unit: String
)

data class DayMenu(val date: String, val meals: List<Meal>) {
    fun mealByTime(time: String): Meal? = meals.firstOrNull { it.time == time }
}

object MenuParser {
    fun parse(json: String): List<DayMenu> {
        val root = JSONObject(json)
        val days = root.optJSONArray("days") ?: return emptyList()
        val result = mutableListOf<DayMenu>()
        for (i in 0 until days.length()) {
            val dayObj = days.getJSONObject(i)
            val date = dayObj.optString("date", "")
            val mealsArr = dayObj.optJSONArray("meals") ?: continue
            val meals = mutableListOf<Meal>()
            for (j in 0 until mealsArr.length()) {
                val m = mealsArr.getJSONObject(j)
                meals.add(
                    Meal(
                        time = m.optString("time", ""),
                        name = m.optString("name", ""),
                        dish = m.optString("dish", ""),
                        weight = m.optInt("weight", 300),
                        unit = m.optString("unit", "г")
                    )
                )
            }
            result.add(DayMenu(date, meals))
        }
        return result.sortedBy { it.date }
    }
}
