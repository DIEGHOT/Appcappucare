package cl.duoc.cappucare.model

/** Persona que inició sesión. Vive solo en memoria: al cerrar la app se vuelve a pedir el login. */
data class Sesion(
    val usuario: String,
    val nombre: String,
    val perfil: String,
    val token: String
)
