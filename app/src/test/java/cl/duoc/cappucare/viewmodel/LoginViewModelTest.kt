package cl.duoc.cappucare.viewmodel

import cl.duoc.cappucare.DatosDePrueba
import cl.duoc.cappucare.MainDispatcherRule
import cl.duoc.cappucare.data.remote.EstadoDto
import cl.duoc.cappucare.data.remote.LoginResponseDto
import cl.duoc.cappucare.data.remote.UsuariosApi
import cl.duoc.cappucare.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val api = mockk<UsuariosApi>()

    private fun crearViewModel(): LoginViewModel {
        coEvery { api.estado() } returns EstadoDto("usuarios-service", "ok")
        return LoginViewModel(AuthRepository(api))
    }

    private fun LoginViewModel.escribir(usuario: String, clave: String) {
        onUsuarioChange(usuario)
        onClaveChange(clave)
    }

    @Test
    fun alIniciar_comprueba_queElServidorEsteActivo() = runTest {
        val vm = crearViewModel()

        assertEquals(true, vm.state.value.servidorActivo)
    }

    @Test
    fun siElServidorEstaApagado_loIndicaYPermiteReintentar() = runTest {
        coEvery { api.estado() } throws IOException("apagado")
        val vm = LoginViewModel(AuthRepository(api))
        assertEquals(false, vm.state.value.servidorActivo)

        coEvery { api.estado() } returns EstadoDto("usuarios-service", "ok")
        vm.verificarServidor()

        assertEquals(true, vm.state.value.servidorActivo)
    }

    @Test
    fun camposVacios_muestranErroresYNoLlamanAlServidor() = runTest {
        val vm = crearViewModel()

        vm.iniciarSesion()

        assertNotNull(vm.state.value.errores.usuario)
        assertNotNull(vm.state.value.errores.clave)
        coVerify(exactly = 0) { api.login(any()) }
        assertNull(vm.sesion.value)
    }

    @Test
    fun editarUnCampo_limpiaSuError() = runTest {
        val vm = crearViewModel()
        vm.iniciarSesion()

        vm.onUsuarioChange("ventas")

        assertNull(vm.state.value.errores.usuario)
        assertNotNull(vm.state.value.errores.clave)
    }

    @Test
    fun loginCorrecto_abreLaSesionYLimpiaElFormulario() = runTest {
        coEvery { api.login(any()) } returns LoginResponseDto("ventas", "Vendedor Cappucare", "Vendedor", "tok")
        val vm = crearViewModel()
        vm.escribir("ventas", "ventas123")

        vm.iniciarSesion()

        assertEquals("Vendedor", vm.sesion.value?.perfil)
        assertEquals("", vm.state.value.clave)
        assertFalse(vm.state.value.cargando)
    }

    @Test
    fun credencialesIncorrectas_muestranElErrorYBorranLaClave() = runTest {
        coEvery { api.login(any()) } throws DatosDePrueba.errorHttp(401, "Usuario o contraseña incorrectos")
        val vm = crearViewModel()
        vm.escribir("ventas", "equivocada")

        vm.iniciarSesion()

        assertNull(vm.sesion.value)
        assertEquals("Usuario o contraseña incorrectos", vm.state.value.errorGeneral)
        assertEquals("", vm.state.value.clave)
        assertEquals("ventas", vm.state.value.usuario)
        assertFalse(vm.state.value.cargando)
    }

    @Test
    fun sinConexion_explicaQueHayQueEncenderLosMicroservicios() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")
        val vm = crearViewModel()
        vm.escribir("ventas", "ventas123")

        vm.iniciarSesion()

        assertTrue(vm.state.value.errorGeneral!!.contains("microservicios"))
    }

    @Test
    fun cerrarSesion_vuelveAlLoginConElFormularioLimpio() = runTest {
        coEvery { api.login(any()) } returns LoginResponseDto("ventas", "Vendedor Cappucare", "Vendedor", "tok")
        coEvery { api.logout(any()) } returns Unit
        val vm = crearViewModel()
        vm.escribir("ventas", "ventas123")
        vm.iniciarSesion()

        vm.cerrarSesion()

        assertNull(vm.sesion.value)
        assertEquals("", vm.state.value.usuario)
    }

    @Test
    fun validarLogin_exigeUsuarioYUnaClaveDeAlMenosCuatroCaracteres() {
        assertTrue(validarLogin("", "").hayErrores)
        assertTrue(validarLogin("   ", "abcd").hayErrores)
        assertTrue(validarLogin("ventas", "abc").hayErrores)
        assertFalse(validarLogin("ventas", "abcd").hayErrores)
    }
}
