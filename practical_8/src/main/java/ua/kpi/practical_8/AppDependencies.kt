package ua.kpi.practical_8

import ua.kpi.practical_8.data.repository.ReadingRepository
import ua.kpi.practical_8.data.repository.StationRepository

/**
 * Простий контейнер залежностей (ручний DI): репозиторії створюються
 * один раз в Activity і передаються у ViewModel через фабрики.
 * У тестах сюди підставляються репозиторії-заглушки.
 */
class AppDependencies(
    val readings: ReadingRepository,
    val station: StationRepository
)
