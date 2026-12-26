package com.alisa.mealplan.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.alisa.mealplan.data.AppDatabase
import com.alisa.mealplan.data.DayMenu
import com.alisa.mealplan.data.DishLibrary
import com.alisa.mealplan.data.Meal
import com.alisa.mealplan.data.MealMark
import com.alisa.mealplan.data.MealOverride
import com.alisa.mealplan.data.MenuRepository
import com.alisa.mealplan.data.Nutrients
import com.alisa.mealplan.data.Prefs
import com.alisa.mealplan.data.Scaled
import com.alisa.mealplan.data.WaterEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    val db = AppDatabase.db()
    val scope = remember { CoroutineScope(Dispatchers.IO) }

    var menu by remember { mutableStateOf<List<DayMenu>>(emptyList()) }
    var overrides by remember { mutableStateOf<List<MealOverride>>(emptyList()) }
    var marks by remember { mutableStateOf<List<MealMark>>(emptyList()) }
    var water by remember { mutableStateOf(WaterEntry(today, 0)) }
    var editingMeal by remember { mutableStateOf<Meal?>(null) }
    var showPortionDialog by remember { mutableStateOf(false) }
    var showReplaceDialog by remember { mutableStateOf(false) }

    suspend fun reload() {
        overrides = db.overrideDao().all()
        marks = db.markDao().all()
        water = db.waterDao().all().firstOrNull { it.date == today }
            ?: WaterEntry(today, 0)
    }

    LaunchedEffect(Unit) {
        menu = MenuRepository.loadAll(context)
        withContext(Dispatchers.IO) { reload() }
    }

    val day = menu.firstOrNull { it.date == today }
    val saltLimit = Prefs.SALT_LIMIT_G

    // КБЖУ и соль пересчитываются по фактической порции каждого съеденного приёма
    val totals = remember(marks, overrides, menu) {
        val sum = Nutrients(0.0, 0.0, 0.0, 0.0, 0.0)
        day?.meals?.forEach { meal ->
            val key = "$today|${meal.time}"
            if (marks.firstOrNull { it.key == key }?.eaten == true) {
                val base = DishLibrary.nutrientsFor(
                    overrides.firstOrNull { it.key == key }?.dish ?: meal.dish
                )
                val portion = overrides.firstOrNull { it.key == key }?.weight ?: meal.weight
                val scaled = Scaled.nutrients(base, meal.weight, portion)
                sum.kcal += scaled.kcal; sum.protein += scaled.protein
                sum.fat += scaled.fat; sum.carbs += scaled.carbs
                sum.saltG += scaled.saltG
            }
        }
        sum
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM", Locale("ru"))),
            style = MaterialTheme.typography.headlineSmall
        )

        // Сводка дня: КБЖУ, соль, вода
        Card(Modifier.padding(top = 8.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "Съедено: %.0f ккал · Б %.0f · Ж %.0f · У %.0f".format(
                        totals.kcal, totals.protein, totals.fat, totals.carbs
                    )
                )
                Text(
                    "Соль: %.1f из %.0f г".format(totals.saltG, saltLimit),
                    style = MaterialTheme.typography.bodySmall
                )
                LinearProgressIndicator(
                    progress = { (totals.saltG / saltLimit).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Вода: ${water.glasses} из 8")
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        scope.launch {
                            db.waterDao().upsert(
                                WaterEntry(today, (water.glasses + 1).coerceAtMost(12))
                            )
                            reload()
                        }
                    }) { Text("+ стакан") }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Приёмы пищи: тап по кнопке "Порция" — правка веса в граммах, "Заменить" — смена блюда
        day?.meals?.forEach { meal ->
            val key = "$today|${meal.time}"
            val eaten = marks.firstOrNull { it.key == key }?.eaten == true
            val ov = overrides.firstOrNull { it.key == key }
            val portion = ov?.weight ?: meal.weight
            val n = Scaled.nutrients(
                DishLibrary.nutrientsFor(ov?.dish ?: meal.dish), meal.weight, portion
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = eaten,
                    onCheckedChange = { checked ->
                        scope.launch {
                            db.markDao().upsert(MealMark(key, checked))
                            reload()
                        }
                    }
                )
                Column(Modifier.weight(1f)) {
                    Text("${meal.time} · ${meal.dish}")
                    Text(
                        "$portion г · %.0f ккал · Б %.0f · Ж %.0f · У %.0f".format(
                            n.kcal, n.protein, n.fat, n.carbs
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(onClick = {
                    editingMeal = meal
                    showPortionDialog = true
                }) { Text("Порция") }
                TextButton(onClick = {
                    editingMeal = meal
                    showReplaceDialog = true
                }) { Text("Заменить") }
            }
        }
    }

    // Диалог правки порции конкретного блюда — число в граммах, с подсказкой плана
    if (showPortionDialog && editingMeal != null) {
        val meal = editingMeal!!
        val key = "$today|${meal.time}"
        val current = overrides.firstOrNull { it.key == key }?.weight ?: meal.weight
        var text by remember(meal) { mutableStateOf(current.toString()) }

        AlertDialog(
            onDismissRequest = { showPortionDialog = false },
            title = { Text(meal.dish) },
            text = {
                Column {
                    Text("План: ${meal.weight} г")
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Фактический вес, г") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = text.toIntOrNull()
                    if (w != null && w > 0) {
                        scope.launch {
                            db.overrideDao().upsert(MealOverride(key, meal.dish, w, null))
                            reload()
                        }
                    }
                    showPortionDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch {
                        db.overrideDao().delete(key)
                        reload()
                    }
                    showPortionDialog = false
                }) { Text("Сбросить") }
            }
        )
    }

    // Диалог замены блюда на своё
    if (showReplaceDialog && editingMeal != null) {
        val meal = editingMeal!!
        val key = "$today|${meal.time}"
        val ov = overrides.firstOrNull { it.key == key }
        var dishText by remember(meal) { mutableStateOf(ov?.dish ?: meal.dish) }

        AlertDialog(
            onDismissRequest = { showReplaceDialog = false },
            title = { Text("Замена блюда") },
            text = {
                Column {
                    Text("Было: ${meal.dish}")
                    OutlinedTextField(
                        value = dishText,
                        onValueChange = { dishText = it.take(60) },
                        label = { Text("Новое блюдо") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val d = dishText.trim()
                    if (d.isNotEmpty()) {
                        val w = ov?.weight ?: meal.weight
                        scope.launch {
                            db.overrideDao().upsert(MealOverride(key, d, w, null))
                            reload()
                        }
                    }
                    showReplaceDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceDialog = false }) { Text("Отмена") }
            }
        )
    }
}
