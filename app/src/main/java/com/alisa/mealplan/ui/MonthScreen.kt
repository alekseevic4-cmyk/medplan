package com.alisa.mealplan.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.alisa.mealplan.data.AppDatabase
import com.alisa.mealplan.data.DayMenu
import com.alisa.mealplan.data.MealOverride
import com.alisa.mealplan.data.MenuRepository
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MonthScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var days by remember { mutableStateOf<List<DayMenu>>(emptyList()) }
    var overrides by remember { mutableStateOf<List<MealOverride>>(emptyList()) }
    var expanded by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        days = MenuRepository.loadAll(context)
        overrides = AppDatabase.db().overrideDao().all()
    }

    LazyColumn(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        items(days.size) { i ->
            val day = days[i]
            val isExpanded = expanded == day.date
            Surface(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clickable { expanded = if (isExpanded) null else day.date },
                shape = MaterialTheme.shapes.small,
                tonalElevation = if (isExpanded) 2.dp else 0.dp
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text(
                        day.date.takeLast(5).replace("-", ".") + " · " +
                            day.meals.firstOrNull()?.dish,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (isExpanded) {
                        Spacer(Modifier.height(6.dp))
                        day.meals.forEach { meal ->
                            val key = "${day.date}|${meal.time}"
                            val dish = overrides.firstOrNull { it.key == key }?.dish
                                ?: meal.dish
                            Text(
                                "${meal.time} — ${meal.name}: $dish (${meal.weight} ${meal.unit})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
