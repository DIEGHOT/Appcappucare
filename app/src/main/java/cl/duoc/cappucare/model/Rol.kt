package cl.duoc.cappucare.model

/**
 * Los 4 roles de la app, cada uno con privilegios distintos.
 *
 * Es una clase abstracta (enum) con propiedades abstractas que cada rol sobrescribe:
 * al usar `rol.puedeEditarInsumos` se ejecuta la versión de ese rol (polimorfismo).
 */
enum class Rol(val etiqueta: String, val descripcion: String) {

    ADMINISTRADOR("Administrador", "Acceso total: insumos, movimientos, historial y mercado") {
        override val puedeEditarInsumos = true
        override val puedeEliminarInsumos = true
        override val tiposPermitidos = TipoMovimiento.values().toList()
    },

    BODEGUERO("Bodeguero", "Crea y edita insumos; registra ingresos y mermas") {
        override val puedeEditarInsumos = true
        override val puedeEliminarInsumos = false
        override val tiposPermitidos = listOf(TipoMovimiento.INGRESO, TipoMovimiento.SALIDA_MERMA)
    },

    VENDEDOR("Vendedor", "Consulta el inventario y registra ventas") {
        override val puedeEditarInsumos = false
        override val puedeEliminarInsumos = false
        override val tiposPermitidos = listOf(TipoMovimiento.SALIDA_VENTA)
    },

    AUDITOR("Auditor", "Solo lectura: consulta inventario, historial y mercado") {
        override val puedeEditarInsumos = false
        override val puedeEliminarInsumos = false
        override val tiposPermitidos = emptyList<TipoMovimiento>()
    };

    abstract val puedeEditarInsumos: Boolean
    abstract val puedeEliminarInsumos: Boolean
    abstract val tiposPermitidos: List<TipoMovimiento>

    val puedeRegistrarMovimientos: Boolean get() = tiposPermitidos.isNotEmpty()

    companion object {
        /** Si el nombre no se reconoce se aplica el rol de menor privilegio (principio de mínimo privilegio). */
        fun desde(nombre: String?): Rol =
            values().firstOrNull { it.etiqueta.equals(nombre?.trim(), ignoreCase = true) } ?: AUDITOR
    }
}
