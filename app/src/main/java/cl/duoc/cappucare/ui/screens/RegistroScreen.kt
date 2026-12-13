package cl.duoc.cappucare.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cappucare.model.Rol
import cl.duoc.cappucare.ui.components.BotonAnimado
import cl.duoc.cappucare.ui.components.CappucareDropdown
import cl.duoc.cappucare.ui.components.CappucareTextField
import cl.duoc.cappucare.ui.utils.anchoMaximoFormulario
import cl.duoc.cappucare.ui.utils.tipoPantalla
import cl.duoc.cappucare.viewmodel.AppViewModelProvider
import cl.duoc.cappucare.viewmodel.RegistroUiState
import cl.duoc.cappucare.viewmodel.RegistroViewModel

/** STATEFUL: crear una cuenta nueva. Al terminar bien, la sesión queda abierta y se entra a la app. */
@Composable
fun RegistroScreen(
    windowSizeClass: WindowSizeClass,
    onVolver: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RegistroContent(
        state = state,
        anchoMaximo = windowSizeClass.tipoPantalla().anchoMaximoFormulario(),
        onNombre = viewModel::onNombreChange,
        onRut = viewModel::onRutChange,
        onCorreo = viewModel::onCorreoChange,
        onUsuario = viewModel::onUsuarioChange,
        onClave = viewModel::onClaveChange,
        onConfirmacion = viewModel::onConfirmacionChange,
        onPerfil = viewModel::onPerfilChange,
        onRegistrar = viewModel::registrar,
        onVolver = {
            viewModel.reiniciar()
            onVolver()
        }
    )
}

/** STATELESS */
@Composable
fun RegistroContent(
    state: RegistroUiState,
    anchoMaximo: Dp,
    onNombre: (String) -> Unit,
    onRut: (String) -> Unit,
    onCorreo: (String) -> Unit,
    onUsuario: (String) -> Unit,
    onClave: (String) -> Unit,
    onConfirmacion: (String) -> Unit,
    onPerfil: (String) -> Unit,
    onRegistrar: () -> Unit,
    onVolver: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = anchoMaximo)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Crear cuenta",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Completa tus datos (puedes usar datos inventados) y elige el perfil de la cuenta.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            CappucareTextField(
                value = state.nombre, onValueChange = onNombre, label = "Nombre completo",
                leadingIcon = Icons.Filled.Person, error = state.errores.nombre, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.rut, onValueChange = onRut, label = "RUT",
                ayuda = "Ejemplo: 12.345.678-9 (puede ser inventado)",
                leadingIcon = Icons.Filled.Badge, error = state.errores.rut, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.correo, onValueChange = onCorreo, label = "Correo electrónico",
                leadingIcon = Icons.Filled.Email, keyboardType = KeyboardType.Email,
                error = state.errores.correo, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.usuario, onValueChange = onUsuario, label = "Usuario",
                ayuda = "Letras, números o guion bajo",
                leadingIcon = Icons.Filled.AccountCircle, error = state.errores.usuario, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.clave, onValueChange = onClave, label = "Contraseña",
                ayuda = "Mínimo 6 caracteres",
                leadingIcon = Icons.Filled.Lock, keyboardType = KeyboardType.Password,
                visualTransformation = PasswordVisualTransformation(),
                error = state.errores.clave, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.confirmacion, onValueChange = onConfirmacion, label = "Repetir contraseña",
                leadingIcon = Icons.Filled.Lock, keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                visualTransformation = PasswordVisualTransformation(),
                error = state.errores.confirmacion, enabled = !state.cargando
            )

            CappucareDropdown(
                textoSeleccionado = state.perfil,
                opciones = Rol.values().toList(),
                etiqueta = { it.etiqueta },
                onSeleccion = { onPerfil(it.etiqueta) },
                label = "Perfil (rol)",
                leadingIcon = Icons.Filled.Person
            )
            Text(
                Rol.desde(state.perfil).descripcion,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            state.errorGeneral?.let { mensaje ->
                Text(
                    mensaje,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }

            BotonAnimado(
                texto = "Crear cuenta e ingresar",
                icono = Icons.Filled.PersonAdd,
                onClick = onRegistrar,
                cargando = state.cargando
            )

            TextButton(onClick = onVolver, enabled = !state.cargando) {
                Text("¿Ya tienes cuenta? Inicia sesión")
            }
        }
    }
}
