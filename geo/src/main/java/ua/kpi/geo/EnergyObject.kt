package ua.kpi.geo

/** Географічна точка. */
data class GeoPos(val lat: Double, val lon: Double)

/** Тип енергетичного об'єкта. */
enum class ObjectType(val title: String, val short: String) {
    WIND_FARM("Вітрова електростанція", "ВЕС"),
    SUBSTATION("Підстанція", "ПС"),
    STORAGE("Накопичувач енергії", "СНЕ"),
    MET_MAST("Метеощогла", "Метео")
}

/** Стан роботи. */
enum class ObjectStatus(val title: String) { RUNNING("працює"), MAINTENANCE("обслуговування"), OFFLINE("відключено") }

/**
 * Енергетичний об'єкт, пов'язаний з вітровою генерацією.
 * @property capacityMw встановлена потужність
 * @property forecastMw прогнозована потужність на найближчу годину
 * @property updatedAt час останнього оновлення даних, мс
 */
data class EnergyObject(
    val id: Int,
    val name: String,
    val type: ObjectType,
    val region: String,
    val pos: GeoPos,
    val capacityMw: Double,
    val forecastMw: Double,
    val status: ObjectStatus,
    val description: String,
    val updatedAt: Long
) {
    /** Завантаження відносно встановленої потужності, %. */
    val loadPercent: Double get() = if (capacityMw == 0.0) 0.0 else forecastMw / capacityMw * 100
}

/** Набір об'єктів (імітаційне джерело даних; координати — приблизні реальні місця). */
object EnergyObjects {
    private const val T0 = 1_764_252_000_000L // 27.11.2026 14:00
    private const val H = 3_600_000L

    val all: List<EnergyObject> = listOf(
        EnergyObject(1, "ВЕС «Вітер-4»", ObjectType.WIND_FARM, "Херсонська", GeoPos(46.63, 32.62), 50.0, 31.6, ObjectStatus.RUNNING,
            "20 турбін Vestas V90 по 2,5 МВт; висота маточини 80 м", T0 - 1 * H),
        EnergyObject(2, "Ботієвська ВЕС", ObjectType.WIND_FARM, "Запорізька", GeoPos(46.69, 35.95), 200.0, 142.0, ObjectStatus.RUNNING,
            "65 турбін Vestas V112; одна з найбільших ВЕС України", T0 - 2 * H),
        EnergyObject(3, "Тилігульська ВЕС", ObjectType.WIND_FARM, "Миколаївська", GeoPos(46.92, 30.93), 114.0, 77.5, ObjectStatus.RUNNING,
            "19 турбін Vestas V126 по 6 МВт", T0 - 30 * 60_000L),
        EnergyObject(4, "Сиваська ВЕС", ObjectType.WIND_FARM, "Херсонська", GeoPos(46.13, 34.30), 250.0, 0.0, ObjectStatus.OFFLINE,
            "Nordex N149; тимчасово відключена від мережі", T0 - 26 * H),
        EnergyObject(5, "Овідіопольська ВЕС", ObjectType.WIND_FARM, "Одеська", GeoPos(46.25, 30.43), 22.0, 12.1, ObjectStatus.RUNNING,
            "8 турбін GE 2.75 біля Дністровського лиману", T0 - 3 * H),
        EnergyObject(6, "Старобешівська ВЕС", ObjectType.WIND_FARM, "Донецька", GeoPos(47.75, 38.03), 30.0, 0.0, ObjectStatus.OFFLINE,
            "Дані відсутні — об'єкт не на зв'язку", T0 - 900 * H),
        EnergyObject(7, "Рівненська ВЕС", ObjectType.WIND_FARM, "Рівненська", GeoPos(50.62, 26.25), 48.0, 18.4, ObjectStatus.MAINTENANCE,
            "Планове ТО 3 турбін; решта працює", T0 - 5 * H),
        EnergyObject(8, "Дніпровська ВЕС", ObjectType.WIND_FARM, "Дніпропетровська", GeoPos(48.10, 34.95), 110.0, 64.0, ObjectStatus.RUNNING,
            "Кластер з 28 турбін на правому березі", T0 - 4 * H),
        EnergyObject(9, "ПС 750 кВ «Дніпровська»", ObjectType.SUBSTATION, "Запорізька", GeoPos(47.55, 35.20), 2000.0, 1340.0, ObjectStatus.RUNNING,
            "Системна підстанція, видача потужності ВЕС півдня", T0 - 1 * H),
        EnergyObject(10, "ПС 330 кВ «Каховська»", ObjectType.SUBSTATION, "Херсонська", GeoPos(46.80, 33.48), 800.0, 0.0, ObjectStatus.MAINTENANCE,
            "Відновлювальні роботи після пошкоджень", T0 - 48 * H),
        EnergyObject(11, "СНЕ «Південь-1»", ObjectType.STORAGE, "Одеська", GeoPos(46.48, 30.73), 20.0, 8.0, ObjectStatus.RUNNING,
            "Літій-іонний накопичувач 20 МВт / 40 МВт·год", T0 - 2 * H),
        EnergyObject(12, "СНЕ «Київ-Схід»", ObjectType.STORAGE, "Київська", GeoPos(50.43, 30.75), 50.0, 22.0, ObjectStatus.RUNNING,
            "Балансування мережі столичного регіону", T0 - 6 * H),
        EnergyObject(13, "Метеощогла «Азов-2»", ObjectType.MET_MAST, "Запорізька", GeoPos(46.75, 36.70), 0.0, 0.0, ObjectStatus.RUNNING,
            "Вимірювання вітру на висотах 40/80/120 м", T0 - 10 * 60_000L),
        EnergyObject(14, "Метеощогла «Карпати»", ObjectType.MET_MAST, "Львівська", GeoPos(49.05, 23.50), 0.0, 0.0, ObjectStatus.MAINTENANCE,
            "Оцінка вітрового потенціалу для нової ВЕС", T0 - 72 * H)
    )
}
