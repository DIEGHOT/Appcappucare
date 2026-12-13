package cl.duoc.cappucare.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RolTest {

    @Test
    fun hayCuatroRolesConPrivilegiosDistintos() {
        assertEquals(4, Rol.values().size)
        val combinaciones = Rol.values().map { Triple(it.puedeEditarInsumos, it.puedeEliminarInsumos, it.tiposPermitidos) }
        assertEquals(4, combinaciones.toSet().size)
    }

    @Test
    fun administrador_puedeTodo() {
        val rol = Rol.ADMINISTRADOR
        assertTrue(rol.puedeEditarInsumos)
        assertTrue(rol.puedeEliminarInsumos)
        assertEquals(TipoMovimiento.values().toList(), rol.tiposPermitidos)
    }

    @Test
    fun bodeguero_editaPeroNoEliminaNiVende() {
        val rol = Rol.BODEGUERO
        assertTrue(rol.puedeEditarInsumos)
        assertFalse(rol.puedeEliminarInsumos)
        assertEquals(listOf(TipoMovimiento.INGRESO, TipoMovimiento.SALIDA_MERMA), rol.tiposPermitidos)
    }

    @Test
    fun vendedor_soloRegistraVentas() {
        val rol = Rol.VENDEDOR
        assertFalse(rol.puedeEditarInsumos)
        assertEquals(listOf(TipoMovimiento.SALIDA_VENTA), rol.tiposPermitidos)
        assertTrue(rol.puedeRegistrarMovimientos)
    }

    @Test
    fun auditor_esSoloLectura() {
        val rol = Rol.AUDITOR
        assertFalse(rol.puedeEditarInsumos)
        assertFalse(rol.puedeEliminarInsumos)
        assertFalse(rol.puedeRegistrarMovimientos)
    }

    @Test
    fun desde_reconoceElPerfilSinImportarMayusculasNiEspacios() {
        assertEquals(Rol.VENDEDOR, Rol.desde("vendedor"))
        assertEquals(Rol.ADMINISTRADOR, Rol.desde("  Administrador "))
    }

    @Test
    fun desde_conPerfilDesconocidoOVacio_aplicaElMenorPrivilegio() {
        assertEquals(Rol.AUDITOR, Rol.desde("Jefe"))
        assertEquals(Rol.AUDITOR, Rol.desde(null))
    }

    @Test
    fun sesion_derivaSuRolDelPerfil() {
        assertEquals(Rol.BODEGUERO, Sesion("bodega", "Bodeguero Cappucare", "Bodeguero", "tok").rol)
    }
}
