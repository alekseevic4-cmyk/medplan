package com.alisa.mealplan.ui

import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.alisa.mealplan.update.UpdateChecker
import com.alisa.mealplan.update.ReleaseInfo

@Composable
fun RulesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Правила диеты №5", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        val rules = listOf(
            "Соль — не более 5 г в сутки (прогресс на экране «Сегодня»)",
            "Вода — 6–8 стаканов в день (200 мл каждый)",
            "Питание 6 раз в день, маленькими порциями",
            "Готовьте на пару, варите, запекайте; жареное — исключить",
            "Хлеб — только вчерашний, подсушенный",
            "Мясо и рыба — нежирные: индейка, кролик, минтай, судак, окунь",
            "Супы — на втором бульоне или постные",
            "Исключить: алкоголь, свежий хлеб, жирное, острое, копчёное, бобовые",
            "Каши — разваренные; овощи — варёные или пюре"
        )
        rules.forEach { rule ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("•  ")
                Text(rule)
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Обновления", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            checking = true
            kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.Dispatchers.IO
            ).launch {
                val info = UpdateChecker.check(context)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    checking = false
                    if (info == null) {
                        message = "Обновлений нет или GitHub недоступен"
                    } else {
                        release = info
                        message = "Доступна версия ${info.versionName}"
                    }
                }
            }
        }) { Text(if (checking) "Проверяю…" else "Проверить обновление") }

        release?.let { info ->
            if (info.apkUrl != null) {
                Button(
                    onClick = {
                        kotlinx.coroutines.CoroutineScope(
                            kotlinx.coroutines.Dispatchers.IO
                        ).launch {
                            val apk = UpdateChecker.download(context, info.apkUrl, info.versionName)
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                if (apk != null) UpdateChecker.install(context, apk)
                                else message = "Не удалось скачать APK"
                            }
                        }
                    },
                    enabled = !checking
                ) { Text("Скачать и установить ${info.versionName}") }
            } else {
                Text("К релизу ${info.versionName} не прикреплён APK-файл")
            }
        }
        message?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
    }
}
