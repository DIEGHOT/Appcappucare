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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import cl.duoc.cappucare.ui.components.BotonAnimado
import cl.duoc.cappucare.ui.components.CappucareTextField
import cl.duoc.cappucare.ui.utils.anchoMaximoFormulario
import cl.duoc.cappucare.ui.utils.tipoPantalla
import cl.duoc.cappucare.viewmodel.AppViewModelProvider
import cl.duoc.cappucare.viewmodel.RecuperarUiState
import cl.duoc.cappucare.viewmodel.RecuperarViewModel

/** STATEFUL: recuperar la contraseña en 2 pasos (correo -> código y contraseña nueva). */
@Composable
fun RecuperarScreen(
    windowSizeClass: WindowSizeClass,
    onVolver: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RecuperarContent(
        state = state,
        anchoMaximo = windowSizeClass.tipoPantalla().anchoMaximoFormulario(),
        onCorreo = viewModel::onCorreoChange,
        onCodigo = viewModel::onCodigoChange,
        onNuevaClave = viewModel::onNuevaClaveChange,
        onConfirmacion = viewModel::onConfirmacionChange,
        onSolicitar = viewModel::solicitarCodigo,
        onRestablecer = viewModel::restablecer,
        onVolver = {
            viewModel.reiniciar()
            onVolver()
        }
    )
}

/** STATELESS */
@Composable
fun RecuperarContent(
    state: RecuperarUiState,
    anchoMaximo: Dp,
    onCorreo: (String) -> Unit,
    onCodigo: (String) -> Unit,
    onNuevaClave: (String) -> Unit,
    onConfirmacion: (String) -> Unit,
    onSolicitar: () -> Unit,
    onRestablecer: () -> Unit,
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
                "Recuperar contraseña",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (state.completado) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(
                        "Contraseña actualizada. Ya puedes iniciar sesión con la nueva contraseña.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                BotonAnimado(texto = "Ir a iniciar sesión", icono = Icons.Filled.Check, onClick = onVolver)
            } else {
                Text(
                    if (state.codigoGenerado == null) {
                        "Ingresa el correo de tu cuenta y te entregaremos un código de 6 dígitos."
                    } else {
                        "Escribe el código y elige tu nueva contraseña."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                CappucareTextField(
                    value = state.correo, onValueChange = onCorreo, label = "Correo electrónico",
                    leadingIcon = Icons.Filled.Email, keyboardType = KeyboardType.Email,
                    error = state.errores.correo, enabled = !state.cargando && state.codigoGenerado == null
                )

                if (state.codigoGenerado == null) {
                    BotonAnimado(texto = "Enviar código", icono = Icons.Filled.Email, onClick = onSolicitar, cargando = state.cargando)
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Código de recuperación (simulado)", style = MaterialTheme.typography.labelLarge)
                            Text(
                                state.codigoGenerado,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Como el prototipo no envía correos reales, el código se muestra aquí. Vence en 10 minutos.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    CappucareTextField(
                        value = state.codigo, onValueChange = onCodigo, label = "Código de 6 dígitos",
                        leadingIcon = Icons.Filled.Check, keyboardType = KeyboardType.Number,
                        error = state.errores.codigo, enabled = !state.cargando
                    )
                    CappucareTextField(
                        value = state.nuevaClave, onValueChange = onNuevaClave, label = "Contraseña nueva",
                        ayuda = "Mínimo 6 caracteres",
                        leadingIcon = Icons.Filled.Lock, keyboardType = KeyboardType.Password,
                        visualTransformation = PasswordVisualTransformation(),
                        error = state.errores.nuevaClave, enabled = !state.cargando
                    )
                    CappucareTextField(
                        value = state.confirmacion, onValueChange = onConfirmacion, label = "Repetir contraseña nueva",
                        leadingIcon = Icons.Filled.Lock, keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        visualTransformation = PasswordVisualTransformation(),
                        error = state.errores.confirmacion, enabled = !state.cargando
                    )
                    BotonAnimado(texto = "Cambiar contraseña", icono = Icons.Filled.Lock, onClick = onRestablecer, cargando = state.cargando)
                }

                state.errorGeneral?.let { mensaje ->
                    Text(
                        mensaje,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                TextButton(onClick = onVolver, enabled = !state.cargando) {
                    Text("Volver al inicio de sesión")
                }
            }
        }
    }
}
