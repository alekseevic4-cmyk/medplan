package com.alisa.mealplan

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.alisa.mealplan.data.MenuRepository
import com.alisa.mealplan.ui.LoadingScreen
import com.alisa.mealplan.ui.MonthScreen
import com.alisa.mealplan.ui.RecipesScreen
import com.alisa.mealplan.ui.RulesScreen
import com.alisa.mealplan.ui.TodayScreen
import com.alisa.mealplan.ui.theme.MealPlanTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        // Системный splash отдаём сразу: LoadingScreen с полосой загрузки берёт на себя
        splash.setKeepOnScreenCondition { false }

        setContent {
            MealPlanTheme {
                var loading by remember { mutableStateOf(true) }
                var progress by remember { mutableStateOf(0.05f) }

                androidx.compose.runtime.LaunchedEffect(Unit) {
                    withContext(Dispatchers.IO) {
                        // 1) читаем локальное меню
                        MenuRepository.loadAll(this@MainActivity)
                        progress = 0.5f
                        // 2) синхронизируем свежее меню из GitHub (без переустановки)
                        MenuRepository.syncFromGithub(this@MainActivity)
                        progress = 0.85f
                        // 3) готово
                        progress = 1f
                    }
                }
                if (loading) {
                    LoadingScreen(progress = progress) { loading = false }
                } else {
                    MainScaffold()
                }
            }
        }
    }
}

@Composable
fun MainScaffold() {
    var tab by remember { mutableStateOf(0) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(tab == 0, onClick = { tab = 0 },
                    label = { Text("Сегодня") }, icon = { Text("\uD83D\uDCC5") })
                NavigationBarItem(tab == 1, onClick = { tab = 1 },
                    label = { Text("Месяц") }, icon = { Text("\uD83D\uDD52") })
                NavigationBarItem(tab == 2, onClick = { tab = 2 },
                    label = { Text("Рецепты") }, icon = { Text("\uD83D\uDCDA") })
                NavigationBarItem(tab == 3, onClick = { tab = 3 },
                    label = { Text("Правила") }, icon = { Text("\u2713") })
            }
        }
    ) { padding ->
        when (tab) {
            0 -> TodayScreen(Modifier.padding(padding))
            1 -> MonthScreen(Modifier.padding(padding))
            2 -> RecipesScreen(Modifier.padding(padding))
            else -> RulesScreen(Modifier.padding(padding))
        }
    }
}
