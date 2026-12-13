package cl.duoc.cappucare.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT

/** Cliente de usuarios-service (puerto 8083). */
interface UsuariosApi {

    @GET("api/auth/estado")
    suspend fun estado(): EstadoDto

    @POST("api/auth/login")
    suspend fun login(@Body credenciales: LoginRequestDto): LoginResponseDto

    @POST("api/auth/registro")
    suspend fun registrar(@Body datos: RegistroRequestDto): LoginResponseDto

    @POST("api/auth/logout")
    suspend fun logout(@Header("Authorization") autorizacion: String)

    @POST("api/auth/recuperar")
    suspend fun recuperar(@Body datos: RecuperarRequestDto): RecuperarResponseDto

    @POST("api/auth/restablecer")
    suspend fun restablecer(@Body datos: RestablecerRequestDto)

    @PUT("api/auth/perfil")
    suspend fun actualizarPerfil(
        @Header("Authorization") autorizacion: String,
        @Body datos: ActualizarPerfilRequestDto
    ): LoginResponseDto
}
