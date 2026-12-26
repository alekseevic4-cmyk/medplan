package com.alisa.mealplan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alisa.mealplan.data.DishLibrary
import com.alisa.mealplan.data.Meal

/** Долгое нажатие на блюдо: заменить или изменить порцию. */
@Composable
fun ReplaceDialog(
    meal: Meal,
    onDismiss: () -> Unit,
    onOpenPortions: () -> Unit,
    onPickDish: (String) -> Unit
) {
    val options = DishLibrary.replacementsFor(meal)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(meal.name) },
        text = {
            Column {
                TextButton(onClick = onOpenPortions) { Text("Размер порции") }
                options.forEach { option ->
                    TextButton(onClick = { onPickDish(option) }) { Text(option) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

/** Слайдер порции 50–200% от базового веса. */
@Composable
fun PortionDialog(
    baseWeight: Int,
    initialWeight: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var weight by remember { mutableStateOf(initialWeight.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Размер порции") },
        text = {
            Column {
                Text("%d г (%d%% от ${baseWeight} г)".format(
                    weight.toInt(), (weight / baseWeight * 100).toInt()))
                Slider(
                    value = weight,
                    onValueChange = { weight = it },
                    valueRange = baseWeight * 0.5f..baseWeight * 2f
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(weight.toInt()) }) { Text("Применить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
