package cl.duoc.cappucare.repository

import cl.duoc.cappucare.data.remote.LoginRequestDto
import cl.duoc.cappucare.data.remote.LoginResponseDto
import cl.duoc.cappucare.data.remote.RegistroRequestDto
import cl.duoc.cappucare.data.remote.UsuariosApi
import cl.duoc.cappucare.model.Sesion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Inicio y cierre de sesión contra usuarios-service. Mantiene la sesión activa en memoria. */
class AuthRepository(private val api: UsuariosApi) {

    private val _sesion = MutableStateFlow<Sesion?>(null)
    val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()

    /** Pregunta al servidor si está encendido (se muestra en la pantalla de login). */
    suspend fun servidorDisponible(): Boolean = try {
        api.estado()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun iniciarSesion(usuario: String, clave: String): Result<Sesion> =
        abrirSesion { api.login(LoginRequestDto(usuario.trim(), clave)) }

    /** Crea la cuenta (perfil Administrador) y deja la sesión iniciada. */
    suspend fun registrar(datos: RegistroRequestDto): Result<Sesion> =
        abrirSesion {
            api.registrar(
                datos.copy(
                    nombre = datos.nombre.trim(),
                    rut = datos.rut.trim(),
                    correo = datos.correo.trim(),
                    usuario = datos.usuario.trim()
                )
            )
        }

    private suspend fun abrirSesion(llamada: suspend () -> LoginResponseDto): Result<Sesion> = try {
        val respuesta = llamada()
        val nueva = Sesion(respuesta.usuario, respuesta.nombre, respuesta.perfil, respuesta.token)
        _sesion.value = nueva
        Result.success(nueva)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.comoErrorDeRed())
    }

    /** Cierra la sesión local de inmediato y avisa al servidor sin bloquear al usuario si este no responde. */
    suspend fun cerrarSesion() {
        val token = _sesion.value?.token
        _sesion.value = null
        if (token != null) {
            try {
                api.logout("Bearer $token")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Si el servidor no está disponible la sesión local igual queda cerrada.
            }
        }
    }
}
