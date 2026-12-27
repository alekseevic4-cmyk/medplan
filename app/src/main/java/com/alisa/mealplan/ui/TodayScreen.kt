package com.alisa.mealplan.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alisa.mealplan.data.AppDatabase
import com.alisa.mealplan.data.BuiltinRecipes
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
    var showRecipeDialog by remember { mutableStateOf(false) }
    var showReplacePicker by remember { mutableStateOf(false) }
    var replaceCategory by remember { mutableStateOf<String?>(null) }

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
                LinearProgressIndicator(
                    progress = { (totals.saltG / saltLimit).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Text(
                    "Соль: %.1f из %.0f г".format(totals.saltG, saltLimit),
                    style = MaterialTheme.typography.labelMedium
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Вода: ${water.cups} стаканов (${water.cups * 200} мл)")
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        water = WaterEntry(today, (water.cups + 1).coerceAtMost(12))
                        scope.launch { db.waterDao().upsert(water) }
                    }) { Text("+1") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        day?.meals?.forEach { meal ->
            val key = "$today|${meal.time}"
            val override = overrides.firstOrNull { it.key == key }
            val dish = override?.dish ?: meal.dish
            val weight = override?.weight ?: meal.weight
            val eaten = marks.firstOrNull { it.key == key }?.eaten == true

            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .combinedClickable(
                        onClick = {
                            editingMeal = meal
                            showPortionDialog = true
                        },
                        onLongClick = {
                            editingMeal = meal
                            showReplaceDialog = true
                        }
                    )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                meal.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(dish, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${meal.time} · $weight ${meal.unit}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(checked = eaten, onCheckedChange = { checked ->
                            marks = marks.filter { it.key != key } + MealMark(key, checked)
                            scope.launch { db.markDao().upsert(MealMark(key, checked)) }
                        })
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton(onClick = {
                            editingMeal = meal
                            showPortionDialog = true
                        }) { Text("Порция") }
                        TextButton(onClick = {
                            editingMeal = meal
                            showRecipeDialog = true
                        }) { Text("Рецепт") }
                        TextButton(onClick = {
                            editingMeal = meal
                            replaceCategory = null
                            showReplacePicker = true
                        }) { Text("Заменить") }
                    }
                }
            }
        } ?: Text("Меню на сегодня не найдено — проверьте файл menu_data.json")
    }

    if (showReplaceDialog && editingMeal != null) {
        ReplaceDialog(
            meal = editingMeal!!,
            onDismiss = { showReplaceDialog = false },
            onOpenPortions = {
                showReplaceDialog = false
                showPortionDialog = true
            },
            onPickDish = { newDish ->
                val key = "$today|${editingMeal!!.time}"
                val o = MealOverride(
                    key, newDish,
                    overrides.firstOrNull { it.key == key }?.weight ?: editingMeal!!.weight,
                    null
                )
                overrides = overrides.filter { it.key != key } + o
                scope.launch { db.overrideDao().upsert(o) }
                showReplaceDialog = false
            }
        )
    }

    if (showReplacePicker && editingMeal != null) {
        AlertDialog(
            onDismissRequest = {
                showReplacePicker = false
                replaceCategory = null
            },
            title = {
                Text(
                    if (replaceCategory == null) "Выберите категорию"
                    else replaceCategory!!
                )
            },
            text = {
                if (replaceCategory == null) {
                    Column(
                        Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        BuiltinRecipes.categoryOrder.forEach { cat ->
                            val count = BuiltinRecipes.categories.count { it.value == cat }
                            Text(
                                "$cat · $count",
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { replaceCategory = cat }
                                    .padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                } else {
                    Column(
                        Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        BuiltinRecipes.categories
                            .filter { it.value == replaceCategory }
                            .keys
                            .sorted()
                            .forEach { dishName ->
                                Text(
                                    dishName,
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val key = "$today|${editingMeal!!.time}"
                                            val o = MealOverride(
                                                key, dishName,
                                                overrides.firstOrNull { it.key == key }?.weight
                                                    ?: editingMeal!!.weight,
                                                null
                                            )
                                            overrides = overrides.filter { it.key != key } + o
                                            scope.launch { db.overrideDao().upsert(o) }
                                            showReplacePicker = false
                                            replaceCategory = null
                                        }
                                        .padding(vertical = 10.dp),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                    }
                }
            },
            confirmButton = {
                if (replaceCategory != null) {
                    TextButton(onClick = { replaceCategory = null }) { Text("Назад") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showReplacePicker = false
                    replaceCategory = null
                }) { Text("Отмена") }
            }
        )
    }

    if (showPortionDialog && editingMeal != null) {
        val key = "$today|${editingMeal!!.time}"
        val current = overrides.firstOrNull { it.key == key }?.weight ?: editingMeal!!.weight
        var portionText by remember(editingMeal) {
            mutableStateOf(current.toInt().toString())
        }
        AlertDialog(
            onDismissRequest = { showPortionDialog = false },
            title = { Text("Порция") },
            text = {
                Column {
                    Text(
                        "План: ${editingMeal!!.weight} ${editingMeal!!.unit}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = portionText,
                        onValueChange = { value ->
                            portionText = value.filter { it.isDigit() }.take(4)
                        },
                        label = { Text("Вес порции, ${editingMeal!!.unit}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newWeight = portionText.toIntOrNull()
                    if (newWeight != null && newWeight > 0) {
                        val o = MealOverride(
                            key,
                            overrides.firstOrNull { it.key == key }?.dish ?: editingMeal!!.dish,
                            newWeight, null
                        )
                        overrides = overrides.filter { it.key != key } + o
                        scope.launch { db.overrideDao().upsert(o) }
                        showPortionDialog = false
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showPortionDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showRecipeDialog && editingMeal != null) {
        val recipeText = BuiltinRecipes.recipes[editingMeal!!.dish]
        AlertDialog(
            onDismissRequest = { showRecipeDialog = false },
            title = { Text(editingMeal!!.dish) },
            text = {
                Column(
                    Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(recipeText ?: "Рецепт для этого блюда пока не добавлен.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecipeDialog = false }) { Text("Закрыть") }
            }
        )
    }
}
