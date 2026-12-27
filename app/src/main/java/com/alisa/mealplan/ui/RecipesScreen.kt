package com.alisa.mealplan.ui

import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alisa.mealplan.data.AppDatabase
import com.alisa.mealplan.data.BuiltinRecipes
import com.alisa.mealplan.data.Recipe

@Composable
fun RecipesScreen(modifier: Modifier = Modifier) {
    val db = AppDatabase.db()
    var recipes by remember { mutableStateOf<List<Recipe>>(emptyList()) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Recipe?>(null) }
    var viewing by remember { mutableStateOf<Pair<String, String>?>(null) }
    var query by remember { mutableStateOf("") }

    suspend fun reload() {
        recipes = db.recipeDao().all()
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { reload() }
    }

    val builtinAll = remember { BuiltinRecipes.recipes.entries.sortedBy { it.key } }
    val categoryOrder = remember { BuiltinRecipes.categoryOrder }
    val categoryCounts = remember(builtinAll) {
        val counts = mutableMapOf<String, Int>()
        builtinAll.forEach { entry ->
            val cat = BuiltinRecipes.categories[entry.key] ?: "Прочее"
            counts[cat] = (counts[cat] ?: 0) + 1
        }
        counts
    }
    var selectedCategory by remember { mutableStateOf("Все") }

    val filteredBuiltin = builtinAll.filter { entry ->
        (selectedCategory == "Все" || (BuiltinRecipes.categories[entry.key] ?: "Прочее") == selectedCategory) &&
            (query.isBlank() || entry.key.contains(query.trim(), ignoreCase = true))
    }
    val filteredUser = if (query.isBlank()) recipes
    else recipes.filter { it.name.contains(query.trim(), ignoreCase = true) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showForm = true }) {
                Text("+", style = MaterialTheme.typography.titleLarge)
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Поиск по названию") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == "Все",
                        onClick = { selectedCategory = "Все" },
                        label = { Text("Все (${builtinAll.size})") }
                    )
                }
                items(categoryOrder) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = if (selectedCategory == cat) "Все" else cat
                        },
                        label = { Text("$cat (${categoryCounts[cat] ?: 0})") }
                    )
                }
            }
            LazyColumn(Modifier.padding(horizontal = 12.dp)) {
                if (filteredUser.isNotEmpty()) {
                    item {
                        Text(
                            "Мои рецепты — ${filteredUser.size}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(filteredUser, key = { "user_${it.id}" }) { recipe ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(recipe.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "%s · %.0f ккал · Б %.1f Ж %.1f У %.1f · соль %.1f г · %d %s"
                                            .format(
                                                recipe.category, recipe.kcal, recipe.protein,
                                                recipe.fat, recipe.carbs, recipe.saltG,
                                                recipe.weight, recipe.unit
                                            ),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                TextButton(onClick = {
                                    editing = recipe; showForm = true
                                }) { Text("Править") }
                                TextButton(onClick = {
                                    kotlinx.coroutines.CoroutineScope(
                                        kotlinx.coroutines.Dispatchers.IO
                                    ).launch {
                                        db.recipeDao().delete(recipe)
                                        kotlinx.coroutines.withContext(
                                            kotlinx.coroutines.Dispatchers.Main
                                        ) { reload() }
                                    }
                                }) { Text("Удалить") }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "Встроенные рецепты — ${filteredBuiltin.size}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                if (filteredBuiltin.isEmpty()) {
                    item {
                        Text(
                            "Ничего не найдено — попробуй другую категорию или изменить поиск",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                items(filteredBuiltin) { entry ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { viewing = entry.key to entry.value }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(entry.key, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                BuiltinRecipes.categories[entry.key] ?: "Без категории",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                entry.value.lineSequence().firstOrNull() ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        RecipeFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { recipe ->
                kotlinx.coroutines.CoroutineScope(
                    kotlinx.coroutines.Dispatchers.IO
                ).launch {
                    db.recipeDao().upsert(recipe)
                    kotlinx.coroutines.withContext(
                        kotlinx.coroutines.Dispatchers.Main
                    ) { reload() }
                }
                showForm = false
            }
        )
    }

    viewing?.let { pair ->
        AlertDialog(
            onDismissRequest = { viewing = null },
            title = { Text(pair.first) },
            text = {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(max = 480.dp)
                ) {
                    Text(pair.second, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { viewing = null }) { Text("Закрыть") }
            }
        )
    }
}

@Composable
fun RecipeFormDialog(
    initial: Recipe?,
    onDismiss: () -> Unit,
    onSave: (Recipe) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Обед") }
    var kcal by remember { mutableStateOf(initial?.kcal?.toString() ?: "") }
    var protein by remember { mutableStateOf(initial?.protein?.toString() ?: "") }
    var fat by remember { mutableStateOf(initial?.fat?.toString() ?: "") }
    var carbs by remember { mutableStateOf(initial?.carbs?.toString() ?: "") }
    var salt by remember { mutableStateOf(initial?.saltG?.toString() ?: "") }
    var weight by remember { mutableStateOf(initial?.weight?.toString() ?: "300") }
    var ingredients by remember { mutableStateOf(initial?.ingredients ?: "") }
    var steps by remember { mutableStateOf(initial?.steps ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новый рецепт" else "Править рецепт") },
        text = {
            Column {
                OutlinedTextField(name, { name = it },
                    label = { Text("Название") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(category, { category = it },
                    label = { Text("Приём пищи") },
                    modifier = Modifier.fillMaxWidth())
                Row {
                    OutlinedTextField(kcal, { kcal = it },
                        label = { Text("ккал") },
                        modifier = Modifier.weight(1f))
                    OutlinedTextField(weight, { weight = it },
                        label = { Text("вес, г") },
                        modifier = Modifier.weight(1f))
                }
                Row {
                    OutlinedTextField(protein, { protein = it },
                        label = { Text("Белки") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(fat, { fat = it },
                        label = { Text("Жиры") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(carbs, { carbs = it },
                        label = { Text("Углев.") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(salt, { salt = it },
                    label = { Text("Соль, г (на порцию)") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ingredients, { ingredients = it },
                    label = { Text("Ингредиенты (через запятую)") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(steps, { steps = it },
                    label = { Text("Шаги") },
                    modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && weight.toIntOrNull() != null) {
                    onSave(Recipe(
                        id = initial?.id ?: 0, name = name, category = category,
                        kcal = kcal.toDoubleOrNull() ?: 0.0,
                        protein = protein.toDoubleOrNull() ?: 0.0,
                        fat = fat.toDoubleOrNull() ?: 0.0,
                        carbs = carbs.toDoubleOrNull() ?: 0.0,
                        saltG = salt.toDoubleOrNull() ?: 0.0,
                        weight = weight.toInt(), unit = "г",
                        ingredients = ingredients, steps = steps
                    ))
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
