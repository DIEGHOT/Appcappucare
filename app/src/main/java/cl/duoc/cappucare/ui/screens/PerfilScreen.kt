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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import cl.duoc.cappucare.model.Sesion
import cl.duoc.cappucare.ui.components.BotonAnimado
import cl.duoc.cappucare.ui.components.CappucareTextField
import cl.duoc.cappucare.ui.utils.anchoMaximoFormulario
import cl.duoc.cappucare.ui.utils.tipoPantalla
import cl.duoc.cappucare.viewmodel.AppViewModelProvider
import cl.duoc.cappucare.viewmodel.PerfilUiState
import cl.duoc.cappucare.viewmodel.PerfilViewModel

/** STATEFUL: modificación del perfil de la persona que inició sesión. */
@Composable
fun PerfilScreen(
    windowSizeClass: WindowSizeClass,
    viewModel: PerfilViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sesion by viewModel.sesion.collectAsStateWithLifecycle()
    PerfilContent(
        state = state,
        sesion = sesion,
        anchoMaximo = windowSizeClass.tipoPantalla().anchoMaximoFormulario(),
        onNombre = viewModel::onNombreChange,
        onCorreo = viewModel::onCorreoChange,
        onClaveActual = viewModel::onClaveActualChange,
        onClaveNueva = viewModel::onClaveNuevaChange,
        onConfirmacion = viewModel::onConfirmacionChange,
        onGuardar = viewModel::guardar
    )
}

/** STATELESS */
@Composable
fun PerfilContent(
    state: PerfilUiState,
    sesion: Sesion?,
    anchoMaximo: Dp,
    onNombre: (String) -> Unit,
    onCorreo: (String) -> Unit,
    onClaveActual: (String) -> Unit,
    onClaveNueva: (String) -> Unit,
    onConfirmacion: (String) -> Unit,
    onGuardar: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = anchoMaximo)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (sesion != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Usuario: ${sesion.usuario}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Perfil: ${sesion.rol.etiqueta}", style = MaterialTheme.typography.bodyMedium)
                        Text(sesion.rol.descripcion, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text("Datos personales", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            CappucareTextField(
                value = state.nombre, onValueChange = onNombre, label = "Nombre completo",
                leadingIcon = Icons.Filled.Person, error = state.errores.nombre, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.correo, onValueChange = onCorreo, label = "Correo electrónico",
                leadingIcon = Icons.Filled.Email, keyboardType = KeyboardType.Email,
                error = state.errores.correo, enabled = !state.cargando
            )

            Text("Cambiar contraseña (opcional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            CappucareTextField(
                value = state.claveActual, onValueChange = onClaveActual, label = "Contraseña actual",
                leadingIcon = Icons.Filled.Lock, keyboardType = KeyboardType.Password,
                visualTransformation = PasswordVisualTransformation(),
                error = state.errores.claveActual, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.claveNueva, onValueChange = onClaveNueva, label = "Contraseña nueva",
                ayuda = "Mínimo 6 caracteres",
                leadingIcon = Icons.Filled.Lock, keyboardType = KeyboardType.Password,
                visualTransformation = PasswordVisualTransformation(),
                error = state.errores.claveNueva, enabled = !state.cargando
            )
            CappucareTextField(
                value = state.confirmacion, onValueChange = onConfirmacion, label = "Repetir contraseña nueva",
                leadingIcon = Icons.Filled.Lock, keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                visualTransformation = PasswordVisualTransformation(),
                error = state.errores.confirmacion, enabled = !state.cargando
            )

            state.errorGeneral?.let { mensaje ->
                Text(
                    mensaje,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            state.mensajeExito?.let { mensaje ->
                Text(
                    mensaje,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BotonAnimado(
                texto = "Guardar cambios",
                icono = Icons.Filled.AccountCircle,
                onClick = onGuardar,
                cargando = state.cargando,
                exito = state.mensajeExito != null
            )
        }
    }
}
