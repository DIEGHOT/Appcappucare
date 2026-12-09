package cl.duoc.cappucare.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cappucare.model.Sesion
import cl.duoc.cappucare.model.comoAppError
import cl.duoc.cappucare.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginErrores(
    val usuario: String? = null,
    val clave: String? = null
) {
    val hayErrores: Boolean get() = usuario != null || clave != null
}

data class LoginUiState(
    val usuario: String = "",
    val clave: String = "",
    val errores: LoginErrores = LoginErrores(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    /** null = comprobando, true = servidor encendido, false = sin respuesta. */
    val servidorActivo: Boolean? = null
)

/** Validación del formulario de login (sin tocar la red). */
fun validarLogin(usuario: String, clave: String): LoginErrores = LoginErrores(
    usuario = if (usuario.isBlank()) "Ingresa tu usuario" else null,
    clave = when {
        clave.isEmpty() -> "Ingresa tu contraseña"
        clave.length < 4 -> "La contraseña debe tener al menos 4 caracteres"
        else -> null
    }
)

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    /** Sesión activa; la navegación muestra el login mientras sea null. */
    val sesion: StateFlow<Sesion?> = repository.sesion

    init {
        verificarServidor()
    }

    fun verificarServidor() {
        viewModelScope.launch {
            _state.update { it.copy(servidorActivo = null) }
            val activo = repository.servidorDisponible()
            _state.update { it.copy(servidorActivo = activo) }
        }
    }

    fun onUsuarioChange(valor: String) =
        _state.update { it.copy(usuario = valor, errores = it.errores.copy(usuario = null), errorGeneral = null) }

    fun onClaveChange(valor: String) =
        _state.update { it.copy(clave = valor, errores = it.errores.copy(clave = null), errorGeneral = null) }

    fun iniciarSesion() {
        val actual = _state.value
        if (actual.cargando) return

        val errores = validarLogin(actual.usuario, actual.clave)
        if (errores.hayErrores) {
            _state.update { it.copy(errores = errores) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(cargando = true, errorGeneral = null) }
            repository.iniciarSesion(actual.usuario, actual.clave)
                .onSuccess {
                    // Se limpia el formulario: la contraseña no se queda en memoria de la pantalla.
                    _state.value = LoginUiState(servidorActivo = true)
                }
                .onFailure { causa ->
                    _state.update {
                        it.copy(cargando = false, clave = "", errorGeneral = causa.comoAppError().mensaje)
                    }
                }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            repository.cerrarSesion()
            _state.value = LoginUiState()
            verificarServidor()
        }
    }
}
