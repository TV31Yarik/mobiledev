package ua.kpi.practical_9

import ua.kpi.practical_9.data.BasicTaskRepository
import ua.kpi.practical_9.data.TaskRepository

/** Контейнер залежностей: репозиторії створюються один раз у MainActivity. */
class AppDependencies(val basic: BasicTaskRepository, val tasks: TaskRepository)
