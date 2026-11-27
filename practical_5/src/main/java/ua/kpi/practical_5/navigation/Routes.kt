package ua.kpi.practical_5.navigation

/**
 * Маршрути (routes) навігаційних графів. Зберігаються в одному місці,
 * щоб не дублювати рядки й легко додавати нові екрани.
 */
object Routes {
    const val MENU = "menu"
    const val MONITORING = "monitoring"
    const val INFO = "info"
    const val INPUT = "input"
    const val SETTINGS = "settings"
    const val LOGIN = "login"
    const val REGISTER = "register"

    // Маршрут з аргументом: швидкість вітру передається в шляху
    const val FORECAST = "forecast/{speed}"
    const val ARG_SPEED = "speed"
    fun forecast(speed: Float) = "forecast/$speed"

    // Головне меню домашнього завдання з аргументом — логіном користувача
    const val HOME = "home/{login}"
    const val ARG_LOGIN = "login"
    fun home(login: String) = "home/$login"

    /** Ключ для повернення результату на попередній екран через SavedStateHandle. */
    const val KEY_RESULT = "result"
}
