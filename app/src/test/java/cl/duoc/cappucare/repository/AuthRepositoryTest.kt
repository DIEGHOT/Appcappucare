package cl.duoc.cappucare.repository

import cl.duoc.cappucare.DatosDePrueba
import cl.duoc.cappucare.data.remote.EstadoDto
import cl.duoc.cappucare.data.remote.LoginRequestDto
import cl.duoc.cappucare.data.remote.LoginResponseDto
import cl.duoc.cappucare.data.remote.UsuariosApi
import cl.duoc.cappucare.model.AppError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repositorio = AuthRepository(api)
    private val respuesta = LoginResponseDto("ventas", "Vendedor Cappucare", "Vendedor", "tok-123")

    @Test
    fun alInicio_noHaySesion() {
        assertNull(repositorio.sesion.value)
    }

    @Test
    fun iniciarSesion_conCredencialesValidas_guardaLaSesion() = runTest {
        coEvery { api.login(LoginRequestDto("ventas", "ventas123")) } returns respuesta

        val resultado = repositorio.iniciarSesion("  ventas ", "ventas123")

        assertTrue(resultado.isSuccess)
        assertEquals("Vendedor", repositorio.sesion.value?.perfil)
        assertEquals("tok-123", repositorio.sesion.value?.token)
    }

    @Test
    fun iniciarSesion_con401_devuelveElMensajeDelServidorYNoGuardaSesion() = runTest {
        coEvery { api.login(any()) } throws DatosDePrueba.errorHttp(401, "Usuario o contraseña incorrectos")

        val resultado = repositorio.iniciarSesion("ventas", "mala")

        val error = resultado.exceptionOrNull() as AppError
        assertEquals("Usuario o contraseña incorrectos", error.mensaje)
        assertNull(repositorio.sesion.value)
    }

    @Test
    fun iniciarSesion_sinRed_devuelveErrorDeConexion() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")

        val resultado = repositorio.iniciarSesion("ventas", "ventas123")

        assertTrue(resultado.exceptionOrNull() is AppError.SinConexion)
        assertNull(repositorio.sesion.value)
    }

    @Test
    fun cerrarSesion_limpiaLaSesionYAvisaAlServidor() = runTest {
        coEvery { api.login(any()) } returns respuesta
        coEvery { api.logout(any()) } returns Unit
        repositorio.iniciarSesion("ventas", "ventas123")

        repositorio.cerrarSesion()

        assertNull(repositorio.sesion.value)
        coVerify(exactly = 1) { api.logout("Bearer tok-123") }
    }

    @Test
    fun cerrarSesion_cierraLocalmenteAunqueElServidorNoResponda() = runTest {
        coEvery { api.login(any()) } returns respuesta
        coEvery { api.logout(any()) } throws IOException("sin red")
        repositorio.iniciarSesion("ventas", "ventas123")

        repositorio.cerrarSesion()

        assertNull(repositorio.sesion.value)
    }

    @Test
    fun servidorDisponible_reflejaSiLaApiResponde() = runTest {
        coEvery { api.estado() } returns EstadoDto("usuarios-service", "ok")
        assertTrue(repositorio.servidorDisponible())

        coEvery { api.estado() } throws IOException("apagado")
        assertFalse(repositorio.servidorDisponible())
    }
}
