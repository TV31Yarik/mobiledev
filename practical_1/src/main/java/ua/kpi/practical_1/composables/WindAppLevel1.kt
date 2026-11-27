package ua.kpi.practical_1.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.practical_1.data.WindSimulator

/**
 * Базовий рівень: заголовок, текст, кнопка оновлення та простий колір фону.
 */
@Composable
fun WindAppLevel1() {
    // Текст із поточною швидкістю вітру; remember зберігає його між перемальовуваннями
    var info by remember { mutableStateOf("Натисніть «Оновити», щоб отримати дані") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE3F2FD)) // простий світло-блакитний фон
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Вітрова електростанція",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0D47A1)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = info, fontSize = 18.sp, color = Color(0xFF102A43))
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = {
            info = "Швидкість вітру: ${WindSimulator.randomWindSpeed()} м/с"
        }) {
            Text("Оновити")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WindAppLevel1Preview() {
    WindAppLevel1()
}
