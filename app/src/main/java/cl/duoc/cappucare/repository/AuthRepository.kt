package cl.duoc.cappucare.repository

import cl.duoc.cappucare.data.remote.ActualizarPerfilRequestDto
import cl.duoc.cappucare.data.remote.LoginRequestDto
import cl.duoc.cappucare.data.remote.LoginResponseDto
import cl.duoc.cappucare.data.remote.RecuperarRequestDto
import cl.duoc.cappucare.data.remote.RegistroRequestDto
import cl.duoc.cappucare.data.remote.RestablecerRequestDto
import cl.duoc.cappucare.data.remote.UsuariosApi
import cl.duoc.cappucare.model.AppError
import cl.duoc.cappucare.model.Sesion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException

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
        val nueva = Sesion(respuesta.usuario, respuesta.nombre, respuesta.perfil, respuesta.token, respuesta.correo.orEmpty())
        _sesion.value = nueva
        Result.success(nueva)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.comoErrorDeRed())
    }

    /** Paso 1 de recuperar la contraseña: devuelve el código (simulado, sin envío real de correo). */
    suspend fun solicitarRecuperacion(correo: String): Result<String> = try {
        Result.success(api.recuperar(RecuperarRequestDto(correo.trim())).codigoSimulado)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.comoErrorDeUsuarios())
    }

    /** Paso 2: cambia la contraseña con el código recibido. No abre sesión: se vuelve al login. */
    suspend fun restablecerClave(correo: String, codigo: String, nuevaClave: String): Result<Unit> = try {
        api.restablecer(RestablecerRequestDto(correo.trim(), codigo.trim(), nuevaClave))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.comoErrorDeUsuarios())
    }

    /** Modifica nombre y correo (y opcionalmente la contraseña) de la sesión activa. */
    suspend fun actualizarPerfil(
        nombre: String,
        correo: String,
        claveActual: String? = null,
        claveNueva: String? = null
    ): Result<Sesion> {
        val actual = _sesion.value ?: return Result.failure(AppError.Servidor("No hay una sesión activa"))
        return try {
            val respuesta = api.actualizarPerfil(
                "Bearer ${actual.token}",
                ActualizarPerfilRequestDto(nombre.trim(), correo.trim(), claveActual, claveNueva)
            )
            val nueva = actual.copy(nombre = respuesta.nombre, correo = respuesta.correo.orEmpty())
            _sesion.value = nueva
            Result.success(nueva)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e.comoErrorDeUsuarios())
        }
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

/** El 404 de usuarios-service significa "cuenta inexistente", no "insumo inexistente". */
private fun Exception.comoErrorDeUsuarios(): AppError =
    if (this is HttpException && code() == 404) {
        AppError.Servidor(mensajeDelServidor() ?: "No se encontró la cuenta")
    } else {
        comoErrorDeRed()
    }
