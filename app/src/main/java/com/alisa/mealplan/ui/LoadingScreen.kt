package com.alisa.mealplan.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisa.mealplan.R
import com.alisa.mealplan.ui.theme.MintDark
import com.alisa.mealplan.ui.theme.MintBgStart
import com.alisa.mealplan.ui.theme.MintBgEnd
import com.alisa.mealplan.ui.theme.MintPrimary
import com.alisa.mealplan.ui.theme.MintTrack
import kotlinx.coroutines.delay

/**
 * Экран загрузки по макету design/splash_final.png:
 * силуэт печени сверху, эмблема в центре, подпись, полоса у нижнего края.
 */
@Composable
fun LoadingScreen(progress: Float, onReady: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MintBgStart, MintBgEnd))),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(64.dp))
        // Силуэт печени сверху — не перекрывается полосой загрузки
        Image(
            painter = painterResource(R.drawable.splash_logo),
            contentDescription = null,
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.weight(1f))
        // Эмблема: тарелка с листом и колоском
        Image(
            painter = painterResource(R.drawable.splash_logo),
            contentDescription = null,
            modifier = Modifier.size(220.dp)
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "ЗДОРОВОЕ МЕНЮ —",
            color = MintDark,
            fontSize = 22.sp,
            letterSpacing = 2.sp
        )
        Text(
            text = "ЗАБОТА О ПЕЧЕНИ",
            color = MintDark,
            fontSize = 22.sp,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.weight(1f))
        // Полоса загрузки у нижнего края — печень и эмблема всегда открыты
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(8.dp)
                .padding(bottom = 56.dp),
            color = MintPrimary,
            trackColor = MintTrack
        )
        Spacer(Modifier.height(16.dp))
    }
    if (progress >= 1f) {
        androidx.compose.runtime.LaunchedEffect(progress) {
            delay(300)
            onReady()
        }
    }
}
