package cl.duoc.cappucare.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cappucare.data.remote.RegistroRequestDto
import cl.duoc.cappucare.model.comoAppError
import cl.duoc.cappucare.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroErrores(
    val nombre: String? = null,
    val rut: String? = null,
    val correo: String? = null,
    val usuario: String? = null,
    val clave: String? = null,
    val confirmacion: String? = null
) {
    val hayErrores: Boolean
        get() = listOf(nombre, rut, correo, usuario, clave, confirmacion).any { it != null }
}

data class RegistroUiState(
    val nombre: String = "",
    val rut: String = "",
    val correo: String = "",
    val usuario: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val perfil: String = "Administrador",
    val errores: RegistroErrores = RegistroErrores(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false
)

private val FORMATO_RUT = Regex("""^\d{1,2}\.?\d{3}\.?\d{3}-[\dkK]$""")
internal val FORMATO_CORREO = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")
private val FORMATO_USUARIO = Regex("""^[a-zA-Z0-9_]{3,30}$""")

/** Validación del formulario de registro (sin tocar la red). El RUT es ficticio: solo se revisa su formato. */
fun validarRegistro(
    nombre: String,
    rut: String,
    correo: String,
    usuario: String,
    clave: String,
    confirmacion: String
): RegistroErrores = RegistroErrores(
    nombre = when {
        nombre.isBlank() -> "Ingresa tu nombre"
        nombre.trim().length < 3 -> "El nombre debe tener al menos 3 caracteres"
        else -> null
    },
    rut = when {
        rut.isBlank() -> "Ingresa tu RUT"
        !FORMATO_RUT.matches(rut.trim()) -> "Formato inválido. Ejemplo: 12.345.678-9"
        else -> null
    },
    correo = when {
        correo.isBlank() -> "Ingresa tu correo"
        !FORMATO_CORREO.matches(correo.trim()) -> "El correo no es válido"
        else -> null
    },
    usuario = when {
        usuario.isBlank() -> "Elige un nombre de usuario"
        !FORMATO_USUARIO.matches(usuario.trim()) -> "Entre 3 y 30 letras, números o guion bajo"
        else -> null
    },
    clave = when {
        clave.isEmpty() -> "Elige una contraseña"
        clave.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
        else -> null
    },
    confirmacion = if (clave != confirmacion) "Las contraseñas no coinciden" else null
)

class RegistroViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(RegistroUiState())
    val state: StateFlow<RegistroUiState> = _state.asStateFlow()

    fun onNombreChange(v: String) = _state.update { it.copy(nombre = v, errores = it.errores.copy(nombre = null), errorGeneral = null) }
    fun onRutChange(v: String) = _state.update { it.copy(rut = v, errores = it.errores.copy(rut = null), errorGeneral = null) }
    fun onCorreoChange(v: String) = _state.update { it.copy(correo = v, errores = it.errores.copy(correo = null), errorGeneral = null) }
    fun onUsuarioChange(v: String) = _state.update { it.copy(usuario = v, errores = it.errores.copy(usuario = null), errorGeneral = null) }
    fun onClaveChange(v: String) = _state.update { it.copy(clave = v, errores = it.errores.copy(clave = null, confirmacion = null), errorGeneral = null) }
    fun onPerfilChange(v: String) = _state.update { it.copy(perfil = v, errorGeneral = null) }
    fun onConfirmacionChange(v: String) = _state.update { it.copy(confirmacion = v, errores = it.errores.copy(confirmacion = null), errorGeneral = null) }

    fun registrar() {
        val s = _state.value
        if (s.cargando) return

        val errores = validarRegistro(s.nombre, s.rut, s.correo, s.usuario, s.clave, s.confirmacion)
        if (errores.hayErrores) {
            _state.update { it.copy(errores = errores) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(cargando = true, errorGeneral = null) }
            repository.registrar(RegistroRequestDto(s.nombre, s.rut, s.correo, s.usuario, s.clave, s.perfil))
                .onSuccess {
                    // La sesión queda abierta y la navegación pasa sola a la app.
                    _state.value = RegistroUiState()
                }
                .onFailure { causa ->
                    _state.update {
                        it.copy(cargando = false, clave = "", confirmacion = "", errorGeneral = causa.comoAppError().mensaje)
                    }
                }
        }
    }

    /** Limpia el formulario al volver al inicio de sesión. */
    fun reiniciar() {
        _state.value = RegistroUiState()
    }
}
