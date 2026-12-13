package cl.duoc.cappucare.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cappucare.model.Sesion
import cl.duoc.cappucare.ui.screens.LoginScreen
import cl.duoc.cappucare.ui.screens.RecuperarScreen
import cl.duoc.cappucare.ui.screens.RegistroScreen
import cl.duoc.cappucare.ui.utils.TipoPantalla
import cl.duoc.cappucare.ui.utils.tipoPantalla
import cl.duoc.cappucare.viewmodel.AppViewModelProvider
import cl.duoc.cappucare.viewmodel.LoginViewModel
import kotlinx.coroutines.launch

/**
 * Punto de entrada de la interfaz: sin sesión muestra el login; con sesión, la app completa.
 * Al cerrar sesión se descarta el contenido (y su navegación), así que al volver a entrar se parte desde Inventario.
 */
@Composable
fun CappucareApp(
    windowSizeClass: WindowSizeClass,
    loginViewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val sesion by loginViewModel.sesion.collectAsStateWithLifecycle()
    // Pantalla de acceso mostrada sin sesión: "login", "registro" o "recuperar"
    var pantallaAcceso by rememberSaveable { mutableStateOf("login") }
    // Al abrirse una sesión, la próxima vez que se cierre se vuelve al login
    LaunchedEffect(sesion) {
        if (sesion != null) pantallaAcceso = "login"
    }
    // El fundido depende solo de si hay sesión: así editar el perfil no reinicia la navegación
    Crossfade(targetState = sesion != null, label = "sesion") { haySesion ->
        val actual = sesion
        if (!haySesion || actual == null) {
            when (pantallaAcceso) {
                "registro" -> RegistroScreen(windowSizeClass = windowSizeClass, onVolver = { pantallaAcceso = "login" })
                "recuperar" -> RecuperarScreen(windowSizeClass = windowSizeClass, onVolver = { pantallaAcceso = "login" })
                else -> LoginScreen(
                    windowSizeClass = windowSizeClass,
                    onRegistrar = { pantallaAcceso = "registro" },
                    onRecuperar = { pantallaAcceso = "recuperar" },
                    viewModel = loginViewModel
                )
            }
        } else {
            ContenidoAutenticado(
                windowSizeClass = windowSizeClass,
                sesion = actual,
                onCerrarSesion = loginViewModel::cerrarSesion
            )
        }
    }
}

/**
 * Marco de la app adaptable al tamaño de pantalla:
 * compacta -> NavigationBar inferior, media -> ModalNavigationDrawer, expandida -> PermanentNavigationDrawer.
 */
@Composable
private fun ContenidoAutenticado(
    windowSizeClass: WindowSizeClass,
    sesion: Sesion,
    onCerrarSesion: () -> Unit
) {
    val navController = rememberNavController()
    val entrada by navController.currentBackStackEntryAsState()
    val destino = entrada?.destination
    val tipo = windowSizeClass.tipoPantalla()

    val itemActual = itemsNavegacion.firstOrNull { item ->
        destino?.hierarchy?.any { it.route == item.screen.route } == true
    }
    val esPrincipal = itemActual != null
    val titulo = when {
        itemActual != null -> itemActual.titulo
        destino?.route == Screen.Perfil.route -> "Mi perfil"
        destino?.route?.startsWith("producto_form") == true ->
            if (entrada?.arguments?.getString(Screen.ProductoForm.ARG_CODIGO) == null) "Nuevo insumo" else "Editar insumo"
        else -> "Cappucare"
    }
    val irA: (Screen) -> Unit = { navegarPrincipal(navController, it) }

    when (tipo) {
        TipoPantalla.COMPACTA -> MarcoPrincipal(
            titulo = titulo,
            esPrincipal = esPrincipal,
            mostrarBottomBar = esPrincipal,
            itemActual = itemActual,
            onMenu = null,
            onIrA = irA,
            navController = navController,
            windowSizeClass = windowSizeClass,
            sesion = sesion,
            onCerrarSesion = onCerrarSesion
        )

        TipoPantalla.MEDIA -> {
            val estadoDrawer = rememberDrawerState(DrawerValue.Closed)
            val alcance = rememberCoroutineScope()
            ModalNavigationDrawer(
                drawerState = estadoDrawer,
                gesturesEnabled = esPrincipal,
                drawerContent = {
                    ModalDrawerSheet {
                        ContenidoDrawer(itemActual) { screen ->
                            irA(screen)
                            alcance.launch { estadoDrawer.close() }
                        }
                    }
                }
            ) {
                MarcoPrincipal(
                    titulo = titulo,
                    esPrincipal = esPrincipal,
                    mostrarBottomBar = false,
                    itemActual = itemActual,
                    onMenu = { alcance.launch { estadoDrawer.open() } },
                    onIrA = irA,
                    navController = navController,
                    windowSizeClass = windowSizeClass,
                    sesion = sesion,
                    onCerrarSesion = onCerrarSesion
                )
            }
        }

        TipoPantalla.EXPANDIDA -> PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(Modifier.width(260.dp)) {
                    ContenidoDrawer(itemActual, irA)
                }
            }
        ) {
            MarcoPrincipal(
                titulo = titulo,
                esPrincipal = esPrincipal,
                mostrarBottomBar = false,
                itemActual = itemActual,
                onMenu = null,
                onIrA = irA,
                navController = navController,
                windowSizeClass = windowSizeClass,
                sesion = sesion,
                onCerrarSesion = onCerrarSesion
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarcoPrincipal(
    titulo: String,
    esPrincipal: Boolean,
    mostrarBottomBar: Boolean,
    itemActual: ItemNavegacion?,
    onMenu: (() -> Unit)?,
    onIrA: (Screen) -> Unit,
    navController: NavHostController,
    windowSizeClass: WindowSizeClass,
    sesion: Sesion,
    onCerrarSesion: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    if (!esPrincipal) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    } else if (onMenu != null) {
                        IconButton(onClick = onMenu) {
                            Icon(Icons.Filled.Menu, contentDescription = "Abrir menú")
                        }
                    }
                },
                actions = {
                    Text(
                        sesion.perfil,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    IconButton(onClick = {
                        navController.navigate(Screen.Perfil.route) { launchSingleTop = true }
                    }) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = "Mi perfil")
                    }
                    IconButton(onClick = onCerrarSesion) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = mostrarBottomBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                NavigationBar {
                    itemsNavegacion.forEach { item ->
                        NavigationBarItem(
                            selected = item == itemActual,
                            onClick = { onIrA(item.screen) },
                            icon = { Icon(item.icono, contentDescription = item.titulo) },
                            label = { Text(item.titulo) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        AppNavHost(
            navController = navController,
            windowSizeClass = windowSizeClass,
            rol = sesion.rol,
            modifier = Modifier.padding(padding)
        )
    }
}

@Composable
private fun ContenidoDrawer(itemActual: ItemNavegacion?, onSeleccion: (Screen) -> Unit) {
    Column(Modifier.padding(12.dp)) {
        Text(
            "Cappucare",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(16.dp)
        )
        itemsNavegacion.forEach { item ->
            NavigationDrawerItem(
                label = { Text(item.titulo) },
                icon = { Icon(item.icono, contentDescription = null) },
                selected = item == itemActual,
                onClick = { onSeleccion(item.screen) }
            )
        }
    }
}

private fun navegarPrincipal(navController: NavHostController, screen: Screen) {
    navController.navigate(screen.route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
