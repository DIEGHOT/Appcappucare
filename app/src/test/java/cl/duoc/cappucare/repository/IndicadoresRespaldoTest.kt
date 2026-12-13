package cl.duoc.cappucare.repository

import cl.duoc.cappucare.DatosDePrueba
import cl.duoc.cappucare.data.local.MovimientoDao
import cl.duoc.cappucare.data.local.ProductoDao
import cl.duoc.cappucare.data.remote.IndicadorDto
import cl.duoc.cappucare.data.remote.IndicadoresApi
import cl.duoc.cappucare.data.remote.IndicadoresDto
import cl.duoc.cappucare.data.remote.MovimientosApi
import cl.duoc.cappucare.data.remote.ProductosApi
import cl.duoc.cappucare.data.remote.TiposCambioApi
import cl.duoc.cappucare.data.remote.TiposCambioDto
import cl.duoc.cappucare.model.AppError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Prueba que la pestaña Mercado usa la API de respaldo cuando mindicador.cl no responde. */
class IndicadoresRespaldoTest {

    private val indicadoresApi = mockk<IndicadoresApi>()
    private val tiposCambioApi = mockk<TiposCambioApi>()
    private lateinit var repositorio: CappucareRepository

    @Before
    fun preparar() {
        val productoDao = mockk<ProductoDao>(relaxed = true)
        val movimientoDao = mockk<MovimientoDao>(relaxed = true)
        every { productoDao.observarTodos() } returns flowOf(listOf(DatosDePrueba.entidad))
        every { movimientoDao.observarTodos() } returns flowOf(listOf(DatosDePrueba.movimientoEntidad))
        repositorio = CappucareRepository(
            productoDao, movimientoDao, mockk<ProductosApi>(), mockk<MovimientosApi>(),
            indicadoresApi, tiposCambioApi
        )
    }

    @Test
    fun siLaApiPrincipalResponde_noSeUsaElRespaldo() = runTest {
        val uf = IndicadorDto("uf", "Unidad de fomento", "Pesos", "2026-12-08", 39000.0)
        coEvery { indicadoresApi.obtener() } returns IndicadoresDto(uf = uf, dolar = null, euro = null)

        val resultado = repositorio.obtenerIndicadores().getOrNull()

        assertEquals("uf", resultado?.single()?.codigo)
        coVerify(exactly = 0) { tiposCambioApi.obtener() }
    }

    @Test
    fun siLaApiPrincipalFalla_usaElRespaldoParaDolarYEuro() = runTest {
        coEvery { indicadoresApi.obtener() } throws IOException("sin respuesta")
        coEvery { tiposCambioApi.obtener() } returns
            TiposCambioDto("success", 1_765_152_000L, mapOf("CLP" to 950.0, "EUR" to 0.5))

        val resultado = repositorio.obtenerIndicadores().getOrNull().orEmpty()

        assertEquals(listOf("dolar", "euro"), resultado.map { it.codigo })
        assertEquals(950.0, resultado[0].valor, 0.001)
        assertEquals(1900.0, resultado[1].valor, 0.001)
        assertTrue(resultado[0].fecha.startsWith("2025-12-08"))
    }

    @Test
    fun siFallanAmbasApis_explicaQueFaltaInternetYNoHablaDeMicroservicios() = runTest {
        coEvery { indicadoresApi.obtener() } throws IOException("sin red")
        coEvery { tiposCambioApi.obtener() } throws IOException("sin red")

        val error = repositorio.obtenerIndicadores().exceptionOrNull()

        assertTrue(error is AppError.SinConexion)
        assertTrue(error!!.message!!.contains("internet"))
        assertFalse(error.message!!.contains("microservicios"))
    }

    @Test
    fun siElRespaldoNoTraeElPesoChileno_sigueFallando() = runTest {
        coEvery { indicadoresApi.obtener() } throws IOException("sin red")
        coEvery { tiposCambioApi.obtener() } returns TiposCambioDto("success", 0L, mapOf("EUR" to 0.9))

        assertTrue(repositorio.obtenerIndicadores().isFailure)
    }
}
