package ua.kpi.practical_1.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
 * Середній рівень: змінні дані (швидкість вітру та потужність),
 * випадкова зміна значень при натисканні та компонування Column + Row.
 */
@Composable
fun WindAppLevel2() {
    var reading by remember { mutableStateOf(WindSimulator.nextReading()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F8E9))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Моніторинг ВЕС", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20))
        Spacer(Modifier.height(24.dp))

        // Row: підпис ліворуч, значення праворуч
        ValueRow(label = "Швидкість вітру", value = "%.1f м/с".format(reading.windSpeed))
        ValueRow(label = "Потужність турбіни", value = "%.0f кВт".format(reading.turbinePowerKw))
        ValueRow(label = "Потужність станції", value = "%.2f МВт".format(reading.stationPowerMw))

        Spacer(Modifier.height(24.dp))
        Button(onClick = { reading = WindSimulator.nextReading() }) {
            Text("Оновити дані")
        }
    }
}

/** Рядок «підпис — значення». */
@Composable
private fun ValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 17.sp)
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Preview(showBackground = true)
@Composable
fun WindAppLevel2Preview() {
    WindAppLevel2()
}
