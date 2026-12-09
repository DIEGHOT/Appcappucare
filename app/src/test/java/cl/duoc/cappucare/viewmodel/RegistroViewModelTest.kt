package cl.duoc.cappucare.viewmodel

import cl.duoc.cappucare.DatosDePrueba
import cl.duoc.cappucare.MainDispatcherRule
import cl.duoc.cappucare.data.remote.LoginResponseDto
import cl.duoc.cappucare.data.remote.RegistroRequestDto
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

class RegistroViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val api = mockk<UsuariosApi>()
    private val repositorio = AuthRepository(api)
    private val vm = RegistroViewModel(repositorio)

    private fun llenarFormularioValido() {
        vm.onNombreChange("Ana Pérez")
        vm.onRutChange("12.345.678-9")
        vm.onCorreoChange("ana@correo.cl")
        vm.onUsuarioChange("ana_01")
        vm.onClaveChange("secreta1")
        vm.onConfirmacionChange("secreta1")
    }

    @Test
    fun formularioVacio_muestraTodosLosErroresYNoLlamaAlServidor() = runTest {
        vm.registrar()

        val e = vm.state.value.errores
        assertNotNull(e.nombre); assertNotNull(e.rut); assertNotNull(e.correo)
        assertNotNull(e.usuario); assertNotNull(e.clave)
        coVerify(exactly = 0) { api.registrar(any()) }
    }

    @Test
    fun validarRegistro_detectaFormatosInvalidos() {
        val e = validarRegistro("An", "123", "sin-arroba", "a b", "123", "456")
        assertTrue(e.hayErrores)
        assertNotNull(e.nombre); assertNotNull(e.rut); assertNotNull(e.correo)
        assertNotNull(e.usuario); assertNotNull(e.clave); assertNotNull(e.confirmacion)
    }

    @Test
    fun validarRegistro_aceptaRutConYSinPuntos() {
        assertFalse(validarRegistro("Ana Pérez", "12.345.678-9", "a@b.cl", "ana", "secreta", "secreta").hayErrores)
        assertFalse(validarRegistro("Ana Pérez", "12345678-k", "a@b.cl", "ana", "secreta", "secreta").hayErrores)
    }

    @Test
    fun clavesDistintas_seMarcanComoErrorDeConfirmacion() = runTest {
        llenarFormularioValido()
        vm.onConfirmacionChange("otra-cosa")

        vm.registrar()

        assertEquals("Las contraseñas no coinciden", vm.state.value.errores.confirmacion)
        coVerify(exactly = 0) { api.registrar(any()) }
    }

    @Test
    fun registroCorrecto_abreSesionComoAdministradorYLimpiaElFormulario() = runTest {
        coEvery { api.registrar(any()) } returns LoginResponseDto("ana_01", "Ana Pérez", "Administrador", "tok")
        llenarFormularioValido()

        vm.registrar()

        assertEquals("Administrador", repositorio.sesion.value?.perfil)
        assertEquals("", vm.state.value.clave)
        assertFalse(vm.state.value.cargando)
        coVerify(exactly = 1) {
            api.registrar(RegistroRequestDto("Ana Pérez", "12.345.678-9", "ana@correo.cl", "ana_01", "secreta1"))
        }
    }

    @Test
    fun usuarioRepetido_muestraElMensajeDelServidorYNoAbreSesion() = runTest {
        coEvery { api.registrar(any()) } throws DatosDePrueba.errorHttp(409, "El usuario «ana_01» ya está en uso")
        llenarFormularioValido()

        vm.registrar()

        assertEquals("El usuario «ana_01» ya está en uso", vm.state.value.errorGeneral)
        assertNull(repositorio.sesion.value)
        assertEquals("ana_01", vm.state.value.usuario)
        assertEquals("", vm.state.value.clave)
    }

    @Test
    fun sinConexion_muestraUnErrorGeneral() = runTest {
        coEvery { api.registrar(any()) } throws IOException("sin red")
        llenarFormularioValido()

        vm.registrar()

        assertNotNull(vm.state.value.errorGeneral)
        assertNull(repositorio.sesion.value)
    }
}
