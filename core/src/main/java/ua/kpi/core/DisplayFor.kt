package ua.kpi.core

/**
 * Режими відображення застосунку: домашнє завдання та три рівні складності.
 * @property title підпис, який показується на кнопці перемикача
 */
enum class DisplayFor(val title: String) {
    HOMEWORK("ДЗ"),
    BASIC_LEVEL("Базовий"),
    MIDDLE_LEVEL("Середній"),
    ADVANCED_LEVEL("Просун.")
}
