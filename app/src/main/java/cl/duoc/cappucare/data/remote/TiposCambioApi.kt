package cl.duoc.cappucare.data.remote

import retrofit2.http.GET

/** API externa de respaldo (https://open.er-api.com): tipos de cambio con base en dólares. */
interface TiposCambioApi {

    @GET("v6/latest/USD")
    suspend fun obtener(): TiposCambioDto
}
