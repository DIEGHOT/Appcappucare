package cl.duoc.cappucare.viewmodel

import cl.duoc.cappucare.DatosDePrueba
import cl.duoc.cappucare.MainDispatcherRule
import cl.duoc.cappucare.data.remote.ActualizarPerfilRequestDto
import cl.duoc.cappucare.data.remote.LoginResponseDto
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

class PerfilViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val api = mockk<UsuariosApi>()
    private val repositorio = AuthRepository(api)

    private suspend fun crearViewModelConSesion(): PerfilViewModel {
        coEvery { api.login(any()) } returns
            LoginResponseDto("ventas", "Vendedor Cappucare", "Vendedor", "tok", "ventas@cappucare.cl")
        repositorio.iniciarSesion("ventas", "ventas123")
        return PerfilViewModel(repositorio)
    }

    @Test
    fun alAbrir_cargaLosDatosDeLaSesion() = runTest {
        val vm = crearViewModelConSesion()

        assertEquals("Vendedor Cappucare", vm.state.value.nombre)
        assertEquals("ventas@cappucare.cl", vm.state.value.correo)
        assertEquals("Vendedor", vm.sesion.value?.perfil)
    }

    @Test
    fun validarPerfil_sinCambiarClave_soloRevisaNombreYCorreo() {
        assertFalse(validarPerfil("Ana Pérez", "ana@correo.cl", "", "", "").hayErrores)
        val e = validarPerfil("An", "mal", "", "", "")
        assertNotNull(e.nombre); assertNotNull(e.correo)
        assertNull(e.claveActual)
    }

    @Test
    fun validarPerfil_alCambiarClave_exigeActualNuevaYConfirmacion() {
        val e = validarPerfil("Ana Pérez", "ana@correo.cl", "", "abc", "xyz")
        assertNotNull(e.claveActual); assertNotNull(e.claveNueva); assertNotNull(e.confirmacion)
        assertFalse(validarPerfil("Ana Pérez", "ana@correo.cl", "actual1", "nueva123", "nueva123").hayErrores)
    }

    @Test
    fun guardar_conDatosInvalidos_noLlamaAlServidor() = runTest {
        val vm = crearViewModelConSesion()
        vm.onNombreChange("")

        vm.guardar()

        assertNotNull(vm.state.value.errores.nombre)
        coVerify(exactly = 0) { api.actualizarPerfil(any(), any()) }
    }

    @Test
    fun guardar_actualizaLaSesionYMuestraConfirmacion() = runTest {
        val vm = crearViewModelConSesion()
        coEvery { api.actualizarPerfil("Bearer tok", ActualizarPerfilRequestDto("Nombre Nuevo", "nuevo@correo.cl")) } returns
            LoginResponseDto("ventas", "Nombre Nuevo", "Vendedor", "tok", "nuevo@correo.cl")
        vm.onNombreChange("Nombre Nuevo")
        vm.onCorreoChange("nuevo@correo.cl")

        vm.guardar()

        assertEquals("Nombre Nuevo", repositorio.sesion.value?.nombre)
        assertEquals("nuevo@correo.cl", repositorio.sesion.value?.correo)
        assertEquals("Vendedor", repositorio.sesion.value?.perfil)
        assertNotNull(vm.state.value.mensajeExito)
    }

    @Test
    fun guardar_cambiandoLaClave_enviaClaveActualYNueva() = runTest {
        val vm = crearViewModelConSesion()
        coEvery { api.actualizarPerfil(any(), any()) } returns
            LoginResponseDto("ventas", "Vendedor Cappucare", "Vendedor", "tok", "ventas@cappucare.cl")
        vm.onClaveActualChange("ventas123")
        vm.onClaveNuevaChange("nueva456")
        vm.onConfirmacionChange("nueva456")

        vm.guardar()

        coVerify(exactly = 1) {
            api.actualizarPerfil(
                "Bearer tok",
                ActualizarPerfilRequestDto("Vendedor Cappucare", "ventas@cappucare.cl", "ventas123", "nueva456")
            )
        }
        assertEquals("", vm.state.value.claveNueva)
    }

    @Test
    fun guardar_conClaveActualIncorrecta_muestraElMensajeDelServidor() = runTest {
        val vm = crearViewModelConSesion()
        coEvery { api.actualizarPerfil(any(), any()) } throws
            DatosDePrueba.errorHttp(400, "La contraseña actual no es correcta")
        vm.onClaveActualChange("mala")
        vm.onClaveNuevaChange("nueva456")
        vm.onConfirmacionChange("nueva456")

        vm.guardar()

        assertEquals("La contraseña actual no es correcta", vm.state.value.errorGeneral)
        assertNull(vm.state.value.mensajeExito)
        assertTrue(vm.state.value.claveActual.isEmpty())
    }

    @Test
    fun guardar_conCorreoDeOtraCuenta_muestraElConflicto() = runTest {
        val vm = crearViewModelConSesion()
        coEvery { api.actualizarPerfil(any(), any()) } throws
            DatosDePrueba.errorHttp(409, "Ya existe una cuenta con ese correo")
        vm.onCorreoChange("otro@correo.cl")

        vm.guardar()

        assertEquals("Ya existe una cuenta con ese correo", vm.state.value.errorGeneral)
    }
}
