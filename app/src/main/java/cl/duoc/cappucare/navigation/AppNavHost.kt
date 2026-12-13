package cl.duoc.cappucare.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import cl.duoc.cappucare.model.Rol
import cl.duoc.cappucare.ui.components.EstadoVacio
import cl.duoc.cappucare.ui.screens.HistorialScreen
import cl.duoc.cappucare.ui.screens.InventarioScreen
import cl.duoc.cappucare.ui.screens.MercadoScreen
import cl.duoc.cappucare.ui.screens.MovimientoScreen
import cl.duoc.cappucare.ui.screens.PerfilScreen
import cl.duoc.cappucare.ui.screens.ProductoFormScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    windowSizeClass: WindowSizeClass,
    rol: Rol,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Inventario.route,
        modifier = modifier,
        // Transiciones por defecto entre pestañas: fundido + leve desplazamiento
        enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 10 } },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(300)) },
        popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { it / 10 } }
    ) {
        composable(Screen.Inventario.route) {
            InventarioScreen(
                windowSizeClass = windowSizeClass,
                onNuevo = { if (rol.puedeEditarInsumos) navController.navigate(Screen.ProductoForm.crearRuta()) },
                onEditar = { codigo ->
                    if (rol.puedeEditarInsumos) navController.navigate(Screen.ProductoForm.crearRuta(codigo))
                },
                puedeEditar = rol.puedeEditarInsumos,
                puedeEliminar = rol.puedeEliminarInsumos
            )
        }

        composable(Screen.Movimiento.route) {
            if (rol.puedeRegistrarMovimientos) {
                MovimientoScreen(
                    windowSizeClass = windowSizeClass,
                    perfilInicial = rol.etiqueta,
                    tiposPermitidos = rol.tiposPermitidos
                )
            } else {
                EstadoVacio(
                    titulo = "Sin permiso",
                    descripcion = "El perfil ${rol.etiqueta} es de solo lectura y no puede registrar movimientos."
                )
            }
        }

        composable(Screen.Perfil.route) {
            PerfilScreen(windowSizeClass = windowSizeClass)
        }

        composable(Screen.Historial.route) {
            HistorialScreen(windowSizeClass = windowSizeClass)
        }

        composable(Screen.Mercado.route) {
            MercadoScreen(windowSizeClass = windowSizeClass)
        }

        composable(
            route = Screen.ProductoForm.route,
            arguments = listOf(
                navArgument(Screen.ProductoForm.ARG_CODIGO) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            // El formulario entra desde abajo como una hoja
            enterTransition = { slideInVertically(tween(350)) { it / 4 } + fadeIn(tween(350)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(300)) },
            popExitTransition = { slideOutVertically(tween(300)) { it / 4 } + fadeOut(tween(300)) }
        ) { entrada ->
            val codigo = entrada.arguments?.getString(Screen.ProductoForm.ARG_CODIGO)
            ProductoFormScreen(
                codigo = codigo,
                windowSizeClass = windowSizeClass,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
