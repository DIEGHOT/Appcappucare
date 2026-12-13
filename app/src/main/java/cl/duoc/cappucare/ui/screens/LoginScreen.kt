package cl.duoc.cappucare.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cappucare.ui.components.BotonAnimado
import cl.duoc.cappucare.ui.components.CappucareTextField
import cl.duoc.cappucare.ui.components.MensajeError
import cl.duoc.cappucare.ui.utils.anchoMaximoFormulario
import cl.duoc.cappucare.ui.utils.tipoPantalla
import cl.duoc.cappucare.viewmodel.AppViewModelProvider
import cl.duoc.cappucare.viewmodel.LoginUiState
import cl.duoc.cappucare.viewmodel.LoginViewModel

/** STATEFUL: pantalla de inicio de sesión. Mientras no haya sesión es lo único que se muestra. */
@Composable
fun LoginScreen(
    windowSizeClass: WindowSizeClass,
    onRegistrar: () -> Unit,
    onRecuperar: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        anchoMaximo = windowSizeClass.tipoPantalla().anchoMaximoFormulario(),
        onUsuario = viewModel::onUsuarioChange,
        onClave = viewModel::onClaveChange,
        onIngresar = viewModel::iniciarSesion,
        onReintentarServidor = viewModel::verificarServidor,
        onRegistrar = onRegistrar,
        onRecuperar = onRecuperar
    )
}

/** STATELESS */
@Composable
fun LoginContent(
    state: LoginUiState,
    anchoMaximo: androidx.compose.ui.unit.Dp,
    onUsuario: (String) -> Unit,
    onClave: (String) -> Unit,
    onIngresar: () -> Unit,
    onReintentarServidor: () -> Unit,
    onRegistrar: () -> Unit,
    onRecuperar: () -> Unit
) {
    var verClave by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.MedicalServices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Text(
                "Cappucare",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Control de existencias de insumos médicos",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))

            EstadoServidor(state.servidorActivo, onReintentarServidor)

            CappucareTextField(
                value = state.usuario,
                onValueChange = onUsuario,
                label = "Usuario",
                leadingIcon = Icons.Filled.Person,
                error = state.errores.usuario,
                enabled = !state.cargando
            )

            OutlinedTextField(
                value = state.clave,
                onValueChange = onClave,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Contraseña") },
                singleLine = true,
                enabled = !state.cargando,
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { verClave = !verClave }) {
                        Icon(
                            if (verClave) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (verClave) "Ocultar contraseña" else "Mostrar contraseña"
                        )
                    }
                },
                visualTransformation = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
                isError = state.errores.clave != null,
                supportingText = state.errores.clave?.let { mensaje -> { MensajeError(mensaje) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onIngresar() })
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
                texto = "Ingresar",
                icono = Icons.Filled.Lock,
                onClick = onIngresar,
                cargando = state.cargando
            )

            TextButton(onClick = onRecuperar, enabled = !state.cargando) {
                Text("¿Olvidaste tu contraseña?")
            }

            TextButton(onClick = onRegistrar, enabled = !state.cargando) {
                Text("¿No tienes cuenta? Regístrate")
            }

            CredencialesDePrueba()
        }
    }
}

@Composable
private fun EstadoServidor(activo: Boolean?, onReintentar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (activo) {
            null -> {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text("Comprobando servidor…", style = MaterialTheme.typography.labelLarge)
            }
            true -> Text(
                "Servidor conectado",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            false -> {
                Text(
                    "Servidor sin respuesta. Ejecuta iniciar-backend en el computador.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(onClick = onReintentar) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reintentar conexión")
                }
            }
        }
    }
}

@Composable
private fun CredencialesDePrueba() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Usuarios de prueba (datos ficticios)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("admin / admin123 · Administrador", style = MaterialTheme.typography.bodySmall)
            Text("bodega / bodega123 · Bodeguero", style = MaterialTheme.typography.bodySmall)
            Text("ventas / ventas123 · Vendedor", style = MaterialTheme.typography.bodySmall)
            Text("auditor / auditor123 · Auditor (solo lectura)", style = MaterialTheme.typography.bodySmall)
        }
    }
}
