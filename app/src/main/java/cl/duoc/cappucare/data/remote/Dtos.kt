package cl.duoc.cappucare.data.remote

import com.google.gson.annotations.SerializedName

/** Insumo tal como lo envía y recibe productos-service. */
data class ProductoDto(
    val codigo: String,
    val nombre: String,
    val descripcion: String?,
    val categoria: String,
    val stockActual: Int,
    val stockMinimo: Int,
    val unidadMedida: String,
    val ubicacion: String,
    val fotoUri: String?
)

/** Datos que la app envía para registrar un movimiento (la fecha la asigna el servidor). */
data class MovimientoRequestDto(
    val productoCodigo: String,
    val tipo: String,
    val cantidad: Int,
    val motivo: String,
    val perfilResponsable: String
)

/** Movimiento tal como lo entrega movimientos-service. */
data class MovimientoDto(
    val id: Long,
    val productoCodigo: String,
    val productoNombre: String,
    val unidadMedida: String,
    val tipo: String,
    val cantidad: Int,
    val stockResultante: Int,
    val fecha: Long,
    val motivo: String,
    val perfilResponsable: String
)

/** Un indicador de https://mindicador.cl/api (solo los campos que usa la app). */
data class IndicadorDto(
    val codigo: String,
    val nombre: String,
    @SerializedName("unidad_medida") val unidadMedida: String,
    val fecha: String,
    val valor: Double
)

/** Respuesta de https://mindicador.cl/api: se ignoran los indicadores que la app no usa. */
data class IndicadoresDto(
    val uf: IndicadorDto?,
    val dolar: IndicadorDto?,
    val euro: IndicadorDto?
)

/** Credenciales que la app envía a usuarios-service. */
data class LoginRequestDto(
    val usuario: String,
    val clave: String
)

/** Respuesta de usuarios-service al iniciar sesión (nunca trae la contraseña). */
data class LoginResponseDto(
    val usuario: String,
    val nombre: String,
    val perfil: String,
    val token: String,
    val correo: String? = null
)

/** Respuesta de GET /api/auth/estado: confirma que el servidor está encendido. */
data class EstadoDto(
    val servicio: String,
    val estado: String
)

/** Datos para crear una cuenta en usuarios-service (si no se indica perfil, el servidor la crea como Administrador). */
data class RegistroRequestDto(
    val nombre: String,
    val rut: String,
    val correo: String,
    val usuario: String,
    val clave: String,
    val perfil: String? = "Administrador"
)

/** Datos editables del perfil; claveActual y claveNueva solo se envían si se cambia la contraseña. */
data class ActualizarPerfilRequestDto(
    val nombre: String,
    val correo: String,
    val claveActual: String? = null,
    val claveNueva: String? = null
)

/** Paso 1 de recuperar contraseña: el correo de la cuenta. */
data class RecuperarRequestDto(val correo: String)

/** Respuesta simulada: el servidor no envía correos, devuelve el código para poder probar el flujo. */
data class RecuperarResponseDto(
    val mensaje: String,
    val codigoSimulado: String
)

/** Paso 2: correo + código recibido + nueva contraseña. */
data class RestablecerRequestDto(
    val correo: String,
    val codigo: String,
    val nuevaClave: String
)

/** Respuesta de https://open.er-api.com/v6/latest/USD (API de respaldo para dólar y euro). */
data class TiposCambioDto(
    val result: String?,
    @SerializedName("time_last_update_unix") val actualizadoUnix: Long?,
    val rates: Map<String, Double>?
)
