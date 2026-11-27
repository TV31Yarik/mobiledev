package ua.kpi.practical_8.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Показання одного енергетичного параметра — швидкості вітру
 * (таблиця для базового рівня та домашнього завдання).
 */
@Entity(tableName = "wind_readings")
data class WindReading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val windSpeed: Double,   // м/с
    val powerKw: Double,     // розрахована потужність турбіни, кВт
    val note: String,        // коментар оператора
    val timestamp: Long      // час запису, мс
)

/** Турбіна станції (батьківська таблиця). */
@Entity(tableName = "turbines")
data class Turbine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sector: String,        // сектор розташування: А, Б, В
    val ratedPowerKw: Double,  // номінальна потужність
    val updatedAt: Long = 0    // час останньої синхронізації (для кешу)
)

/**
 * Вимірювання роботи турбіни (дочірня таблиця, зв'язок «один-до-багатьох»).
 * Зовнішній ключ із CASCADE: видалення турбіни видаляє її вимірювання.
 */
@Entity(
    tableName = "measurements",
    foreignKeys = [ForeignKey(
        entity = Turbine::class,
        parentColumns = ["id"],
        childColumns = ["turbineId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("turbineId")]
)
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val turbineId: Long,
    val windSpeed: Double, // м/с
    val powerKw: Double,   // середня потужність за інтервал, кВт
    val hours: Double,     // тривалість інтервалу, год
    val timestamp: Long
)

/** Турбіна разом з усіма її вимірюваннями (@Relation, читається в транзакції). */
data class TurbineWithMeasurements(
    @Embedded val turbine: Turbine,
    @Relation(parentColumn = "id", entityColumn = "turbineId")
    val measurements: List<Measurement>
)

/**
 * Агреговані показники турбіни — обчислювані поля SQL-запиту
 * (COUNT, AVG, SUM і коефіцієнт використання потужності).
 */
data class TurbineStats(
    val turbineId: Long,
    val name: String,
    val sector: String,
    val ratedPowerKw: Double,
    val measurementCount: Int,
    val avgWindSpeed: Double,
    val energyMwh: Double,
    val capacityFactor: Double // %
)
