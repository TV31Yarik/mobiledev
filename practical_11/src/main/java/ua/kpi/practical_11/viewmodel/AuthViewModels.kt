package ua.kpi.practical_11.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.network.api.SecureReportDto
import ua.kpi.network.auth.MockJwt
import ua.kpi.network.auth.TokenClaims
import ua.kpi.practical_11.data.AuthException
import ua.kpi.practical_11.data.AuthRepository
import ua.kpi.practical_11.data.Session

/**
 * Базовий рівень: імітаційний (mocked) вхід без сервера.
 * Після перевірки полів генерується тестовий токен і зберігається у ViewModel.
 */
class BasicAuthViewModel : ViewModel() {
    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token.asStateFlow()
    private val _message = MutableStateFlow<Pair<String, Boolean>?>(null) // текст, успіх
    val message: StateFlow<Pair<String, Boolean>?> = _message.asStateFlow()

    fun login(login: String, password: String) {
        if (login.isBlank() || password.isBlank()) {
            _message.value = "Заповніть логін і пароль" to false
            return
        }
        _token.value = MockJwt.create(login.trim(), login.trim(), "operator", ttlSeconds = 3600)
        _message.value = "Вхід успішний, токен згенеровано" to true
    }

    fun claims(): TokenClaims? = _token.value?.let { MockJwt.decode(it) }
}

/** Стан екрана автентифікації. */
data class AuthUiState(
    val session: Session? = null,
    val report: SecureReportDto? = null,
    val adminResult: String? = null,
    val message: String? = null,
    val isError: Boolean = false,
    val loading: Boolean = false
)

/**
 * ViewModel для середнього, просунутого рівнів і ДЗ.
 * UI → ViewModel → AuthRepository → Retrofit (+AuthInterceptor) → API.
 * Перед зверненням до захищеного ресурсу перевіряється термін дії токена.
 */
class AuthViewModel(private val repository: AuthRepository, initial: AuthUiState? = null) : ViewModel() {
    private val _state = MutableStateFlow(initial ?: AuthUiState(session = repository.currentSession()))
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    /** Валідація: логін і пароль не порожні. */
    fun login(login: String, password: String, shortToken: Boolean = false) {
        if (login.isBlank() || password.isBlank()) { error("Логін і пароль не можуть бути порожніми"); return }
        launchWithLoading {
            repository.login(login, password, if (shortToken) 30 else 3600).fold(
                onSuccess = { s -> _state.update { it.copy(session = s, report = null, adminResult = null, message = "Вітаємо, ${s.claims.name}!", isError = false) } },
                onFailure = { e -> error(e.message ?: "Помилка входу") }
            )
        }
    }

    /** Запит до захищеного ресурсу (токен додає Interceptor). */
    fun loadReport() {
        val s = repository.currentSession()
        if (s != null && s.claims.isExpired()) {
            repository.logout()
            _state.update { it.copy(session = null, report = null) }
            error("Термін дії токена минув. Увійдіть повторно")
            return
        }
        launchWithLoading {
            repository.secureReport().fold(
                onSuccess = { r -> _state.update { it.copy(report = r, message = "Звіт отримано з захищеного ресурсу", isError = false) } },
                onFailure = { e -> handleAuthError(e) }
            )
        }
    }

    /** Адміністративна дія (сервер перевіряє роль у токені). */
    fun stopTurbine(id: Int) = launchWithLoading {
        repository.stopTurbine(id).fold(
            onSuccess = { r -> _state.update { it.copy(adminResult = r.message, message = r.message, isError = false) } },
            onFailure = { e -> handleAuthError(e) }
        )
    }

    fun logout() {
        repository.logout()
        _state.value = AuthUiState(message = "Ви вийшли із системи")
    }

    /** Демонстрація: запит із пошкодженим токеном. */
    fun corruptTokenAndRequest() { repository.corruptToken(); loadReport() }

    /** Демонстрація: запит без токена. */
    fun requestWithoutToken() { repository.logout(); _state.update { it.copy(session = null) }; loadReport() }

    private fun handleAuthError(e: Throwable) {
        val code = (e as? AuthException)?.code
        // 401 — сесія недійсна: прибираємо її з UI, 403 — сесія дійсна, але бракує прав
        if (code == 401) _state.update { it.copy(session = repository.currentSession()?.takeIf { s -> !s.claims.isExpired() }, report = null) }
        error((if (code != null && code > 0) "[$code] " else "") + (e.message ?: "Помилка"))
    }

    private fun error(msg: String) = _state.update { it.copy(message = msg, isError = true) }

    private fun launchWithLoading(block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            block()
            _state.update { it.copy(loading = false) }
        }
    }
}
