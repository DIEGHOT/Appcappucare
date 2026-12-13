package cl.duoc.cappucare.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cappucare.model.comoAppError
import cl.duoc.cappucare.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecuperarErrores(
    val correo: String? = null,
    val codigo: String? = null,
    val nuevaClave: String? = null,
    val confirmacion: String? = null
) {
    val hayErrores: Boolean get() = listOf(correo, codigo, nuevaClave, confirmacion).any { it != null }
}

data class RecuperarUiState(
    val correo: String = "",
    val codigo: String = "",
    val nuevaClave: String = "",
    val confirmacion: String = "",
    /** Código entregado por el servidor (simula el correo). Si es null, aún se está en el paso 1. */
    val codigoGenerado: String? = null,
    val errores: RecuperarErrores = RecuperarErrores(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val completado: Boolean = false
)

/** Paso 1: el correo debe existir y tener formato válido. */
fun validarCorreoRecuperacion(correo: String): String? = when {
    correo.isBlank() -> "Ingresa tu correo"
    !FORMATO_CORREO.matches(correo.trim()) -> "El correo no es válido"
    else -> null
}

/** Paso 2: código y nueva contraseña. */
fun validarRestablecimiento(codigo: String, nuevaClave: String, confirmacion: String): RecuperarErrores =
    RecuperarErrores(
        codigo = if (codigo.isBlank()) "Ingresa el código recibido" else null,
        nuevaClave = when {
            nuevaClave.isEmpty() -> "Elige una contraseña nueva"
            nuevaClave.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
            else -> null
        },
        confirmacion = if (nuevaClave != confirmacion) "Las contraseñas no coinciden" else null
    )

class RecuperarViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(RecuperarUiState())
    val state: StateFlow<RecuperarUiState> = _state.asStateFlow()

    fun onCorreoChange(v: String) =
        _state.update { it.copy(correo = v, errores = it.errores.copy(correo = null), errorGeneral = null) }

    fun onCodigoChange(v: String) =
        _state.update { it.copy(codigo = v.filter(Char::isDigit).take(6), errores = it.errores.copy(codigo = null), errorGeneral = null) }

    fun onNuevaClaveChange(v: String) =
        _state.update { it.copy(nuevaClave = v, errores = it.errores.copy(nuevaClave = null, confirmacion = null), errorGeneral = null) }

    fun onConfirmacionChange(v: String) =
        _state.update { it.copy(confirmacion = v, errores = it.errores.copy(confirmacion = null), errorGeneral = null) }

    /** Paso 1: pide el código al servidor. */
    fun solicitarCodigo() {
        val s = _state.value
        if (s.cargando) return
        val error = validarCorreoRecuperacion(s.correo)
        if (error != null) {
            _state.update { it.copy(errores = it.errores.copy(correo = error)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(cargando = true, errorGeneral = null) }
            repository.solicitarRecuperacion(s.correo)
                .onSuccess { codigo -> _state.update { it.copy(cargando = false, codigoGenerado = codigo) } }
                .onFailure { causa -> _state.update { it.copy(cargando = false, errorGeneral = causa.comoAppError().mensaje) } }
        }
    }

    /** Paso 2: cambia la contraseña con el código. */
    fun restablecer() {
        val s = _state.value
        if (s.cargando || s.codigoGenerado == null) return
        val errores = validarRestablecimiento(s.codigo, s.nuevaClave, s.confirmacion)
        if (errores.hayErrores) {
            _state.update { it.copy(errores = errores) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(cargando = true, errorGeneral = null) }
            repository.restablecerClave(s.correo, s.codigo, s.nuevaClave)
                .onSuccess { _state.update { it.copy(cargando = false, completado = true, nuevaClave = "", confirmacion = "") } }
                .onFailure { causa ->
                    _state.update {
                        it.copy(cargando = false, nuevaClave = "", confirmacion = "", errorGeneral = causa.comoAppError().mensaje)
                    }
                }
        }
    }

    /** Limpia todo al entrar o salir de la pantalla. */
    fun reiniciar() {
        _state.value = RecuperarUiState()
    }
}
