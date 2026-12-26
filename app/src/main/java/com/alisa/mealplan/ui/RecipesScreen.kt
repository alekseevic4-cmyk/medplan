package com.alisa.mealplan.ui

import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alisa.mealplan.data.AppDatabase
import com.alisa.mealplan.data.Recipe

@Composable
fun RecipesScreen(modifier: Modifier = Modifier) {
    val db = AppDatabase.db()
    var recipes by remember { mutableStateOf<List<Recipe>>(emptyList()) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Recipe?>(null) }

    suspend fun reload() {
        recipes = db.recipeDao().all()
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { reload() }
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showForm = true }) {
                Text("+", style = MaterialTheme.typography.titleLarge)
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(12.dp)) {
            items(recipes) { recipe ->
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
