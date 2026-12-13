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

data class PerfilErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val claveActual: String? = null,
    val claveNueva: String? = null,
    val confirmacion: String? = null
) {
    val hayErrores: Boolean get() = listOf(nombre, correo, claveActual, claveNueva, confirmacion).any { it != null }
}

data class PerfilUiState(
    val nombre: String = "",
    val correo: String = "",
    val claveActual: String = "",
    val claveNueva: String = "",
    val confirmacion: String = "",
    val errores: PerfilErrores = PerfilErrores(),
    val errorGeneral: String? = null,
    val mensajeExito: String? = null,
    val cargando: Boolean = false
)

/** Validación del formulario de perfil. Las contraseñas solo se revisan si se quiere cambiarla. */
fun validarPerfil(
    nombre: String,
    correo: String,
    claveActual: String,
    claveNueva: String,
    confirmacion: String
): PerfilErrores {
    val cambiaClave = claveNueva.isNotEmpty() || claveActual.isNotEmpty() || confirmacion.isNotEmpty()
    return PerfilErrores(
        nombre = when {
            nombre.isBlank() -> "Ingresa tu nombre"
            nombre.trim().length < 3 -> "El nombre debe tener al menos 3 caracteres"
            else -> null
        },
        correo = when {
            correo.isBlank() -> "Ingresa tu correo"
            !FORMATO_CORREO.matches(correo.trim()) -> "El correo no es válido"
            else -> null
        },
        claveActual = if (cambiaClave && claveActual.isEmpty()) "Ingresa tu contraseña actual" else null,
        claveNueva = when {
            !cambiaClave -> null
            claveNueva.isEmpty() -> "Ingresa la contraseña nueva"
            claveNueva.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
            else -> null
        },
        confirmacion = if (cambiaClave && claveNueva != confirmacion) "Las contraseñas no coinciden" else null
    )
}

class PerfilViewModel(private val repository: AuthRepository) : ViewModel() {

    /** Datos de solo lectura (usuario y rol) que se muestran sobre el formulario. */
    val sesion: StateFlow<Sesion?> = repository.sesion

    private val _state = MutableStateFlow(
        PerfilUiState(
            nombre = repository.sesion.value?.nombre.orEmpty(),
            correo = repository.sesion.value?.correo.orEmpty()
        )
    )
    val state: StateFlow<PerfilUiState> = _state.asStateFlow()

    fun onNombreChange(v: String) =
        _state.update { it.copy(nombre = v, errores = it.errores.copy(nombre = null), errorGeneral = null, mensajeExito = null) }

    fun onCorreoChange(v: String) =
        _state.update { it.copy(correo = v, errores = it.errores.copy(correo = null), errorGeneral = null, mensajeExito = null) }

    fun onClaveActualChange(v: String) =
        _state.update { it.copy(claveActual = v, errores = it.errores.copy(claveActual = null), errorGeneral = null, mensajeExito = null) }

    fun onClaveNuevaChange(v: String) =
        _state.update { it.copy(claveNueva = v, errores = it.errores.copy(claveNueva = null, confirmacion = null), errorGeneral = null, mensajeExito = null) }

    fun onConfirmacionChange(v: String) =
        _state.update { it.copy(confirmacion = v, errores = it.errores.copy(confirmacion = null), errorGeneral = null, mensajeExito = null) }

    fun guardar() {
        val s = _state.value
        if (s.cargando) return
        val errores = validarPerfil(s.nombre, s.correo, s.claveActual, s.claveNueva, s.confirmacion)
        if (errores.hayErrores) {
            _state.update { it.copy(errores = errores) }
            return
        }
        val cambiaClave = s.claveNueva.isNotEmpty()
        viewModelScope.launch {
            _state.update { it.copy(cargando = true, errorGeneral = null, mensajeExito = null) }
            repository.actualizarPerfil(
                nombre = s.nombre,
                correo = s.correo,
                claveActual = if (cambiaClave) s.claveActual else null,
                claveNueva = if (cambiaClave) s.claveNueva else null
            )
                .onSuccess { nueva ->
                    _state.update {
                        it.copy(
                            cargando = false, nombre = nueva.nombre, correo = nueva.correo,
                            claveActual = "", claveNueva = "", confirmacion = "",
                            mensajeExito = "Perfil actualizado correctamente"
                        )
                    }
                }
                .onFailure { causa ->
                    _state.update {
                        it.copy(cargando = false, claveActual = "", claveNueva = "", confirmacion = "",
                            errorGeneral = causa.comoAppError().mensaje)
                    }
                }
        }
    }
}
