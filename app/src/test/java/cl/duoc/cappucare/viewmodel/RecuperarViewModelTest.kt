package cl.duoc.cappucare.viewmodel

import cl.duoc.cappucare.DatosDePrueba
import cl.duoc.cappucare.MainDispatcherRule
import cl.duoc.cappucare.data.remote.RecuperarRequestDto
import cl.duoc.cappucare.data.remote.RecuperarResponseDto
import cl.duoc.cappucare.data.remote.RestablecerRequestDto
import cl.duoc.cappucare.data.remote.UsuariosApi
import cl.duoc.cappucare.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecuperarViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val api = mockk<UsuariosApi>()
    private val vm = RecuperarViewModel(AuthRepository(api))

    @Test
    fun validarCorreoRecuperacion_revisaElFormato() {
        assertNotNull(validarCorreoRecuperacion(""))
        assertNotNull(validarCorreoRecuperacion("sin-arroba"))
        assertNull(validarCorreoRecuperacion("ana@correo.cl"))
    }

    @Test
    fun validarRestablecimiento_exigeCodigoClaveYConfirmacion() {
        val e = validarRestablecimiento("", "123", "456")
        assertNotNull(e.codigo); assertNotNull(e.nuevaClave); assertNotNull(e.confirmacion)
        assertFalse(validarRestablecimiento("123456", "secreta1", "secreta1").hayErrores)
    }

    @Test
    fun solicitarCodigo_conCorreoInvalido_noLlamaAlServidor() = runTest {
        vm.onCorreoChange("mal")

        vm.solicitarCodigo()

        assertNotNull(vm.state.value.errores.correo)
        coVerify(exactly = 0) { api.recuperar(any()) }
    }

    @Test
    fun solicitarCodigo_conCorreoValido_muestraElCodigoYPasaAlPaso2() = runTest {
        coEvery { api.recuperar(RecuperarRequestDto("ana@correo.cl")) } returns RecuperarResponseDto("ok", "123456")
        vm.onCorreoChange("ana@correo.cl")

        vm.solicitarCodigo()

        assertEquals("123456", vm.state.value.codigoGenerado)
        assertFalse(vm.state.value.cargando)
    }

    @Test
    fun solicitarCodigo_conCorreoInexistente_muestraElMensajeDelServidor() = runTest {
        coEvery { api.recuperar(any()) } throws DatosDePrueba.errorHttp(404, "No existe una cuenta con ese correo")
        vm.onCorreoChange("nadie@correo.cl")

        vm.solicitarCodigo()

        assertEquals("No existe una cuenta con ese correo", vm.state.value.errorGeneral)
        assertNull(vm.state.value.codigoGenerado)
    }

    @Test
    fun restablecer_conDatosCorrectos_completaElFlujo() = runTest {
        coEvery { api.recuperar(any()) } returns RecuperarResponseDto("ok", "123456")
        coEvery { api.restablecer(any()) } returns Unit
        vm.onCorreoChange("ana@correo.cl")
        vm.solicitarCodigo()
        vm.onCodigoChange("123456")
        vm.onNuevaClaveChange("secreta1")
        vm.onConfirmacionChange("secreta1")

        vm.restablecer()

        assertTrue(vm.state.value.completado)
        coVerify(exactly = 1) { api.restablecer(RestablecerRequestDto("ana@correo.cl", "123456", "secreta1")) }
    }

    @Test
    fun restablecer_conCodigoIncorrecto_muestraElErrorYBorraLasClaves() = runTest {
        coEvery { api.recuperar(any()) } returns RecuperarResponseDto("ok", "123456")
        coEvery { api.restablecer(any()) } throws DatosDePrueba.errorHttp(400, "El código es incorrecto o ya venció")
        vm.onCorreoChange("ana@correo.cl")
        vm.solicitarCodigo()
        vm.onCodigoChange("000000")
        vm.onNuevaClaveChange("secreta1")
        vm.onConfirmacionChange("secreta1")

        vm.restablecer()

        assertFalse(vm.state.value.completado)
        assertEquals("El código es incorrecto o ya venció", vm.state.value.errorGeneral)
        assertEquals("", vm.state.value.nuevaClave)
    }

    @Test
    fun restablecer_conClavesDistintas_noLlamaAlServidor() = runTest {
        coEvery { api.recuperar(any()) } returns RecuperarResponseDto("ok", "123456")
        vm.onCorreoChange("ana@correo.cl")
        vm.solicitarCodigo()
        vm.onCodigoChange("123456")
        vm.onNuevaClaveChange("secreta1")
        vm.onConfirmacionChange("otra-cosa")

        vm.restablecer()

        assertNotNull(vm.state.value.errores.confirmacion)
        coVerify(exactly = 0) { api.restablecer(any()) }
    }

    @Test
    fun onCodigoChange_soloAceptaDigitosYMaximoSeis() {
        vm.onCodigoChange("12ab34567")

        assertEquals("123456", vm.state.value.codigo)
    }
}
