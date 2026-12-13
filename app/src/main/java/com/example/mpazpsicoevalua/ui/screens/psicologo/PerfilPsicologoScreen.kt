package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.Perfil
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import kotlinx.coroutines.launch

@Composable
fun PerfilPsicologoScreen(vm: MainViewModel, onVolver: () -> Unit) {
    val cargador = rememberCargador { vm.perfil() }

    PantallaBase {
        Titulo("Mi perfil")
        ConCarga(cargador, Modifier.weight(1f)) { p: Perfil ->
            FormularioPerfil(vm, p)
        }
        TextButton(onClick = onVolver) { Text("Volver") }
    }
}

@Composable
private fun ColumnScope.FormularioPerfil(vm: MainViewModel, p: Perfil) {
    var nombre by remember(p) { mutableStateOf(p.nombreCompleto) }
    var email by remember(p) { mutableStateOf(p.email ?: "") }
    var telefono by remember(p) { mutableStateOf(p.telefono ?: "") }
    var especialidad by remember(p) { mutableStateOf(p.especialidad ?: "") }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var msgPass by remember { mutableStateOf<String?>(null) }
    var errPass by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Text("Usuario: ${p.nombreUsuario}", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(nombre, { nombre = it; mensaje = null }, label = { Text("Nombre completo") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(email, { email = it; mensaje = null }, label = { Text("Correo electrónico") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(telefono, { telefono = it; mensaje = null }, label = { Text("Teléfono") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(especialidad, { especialidad = it; mensaje = null }, label = { Text("Especialidad") },
            singleLine = true, modifier = Modifier.fillMaxWidth())

        MensajeError(error)
        mensaje?.let { Text(it, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            error = null
            scope.launch {
                val ok = intentar({ error = it }) { vm.guardarPerfil(nombre, email, telefono, especialidad) }
                if (ok != null) mensaje = "Perfil guardado."
            }
        }) { Text("Guardar perfil") }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))
        Text("Cambiar contraseña", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(actual, { actual = it; msgPass = null }, label = { Text("Contraseña actual") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(nueva, { nueva = it; msgPass = null }, label = { Text("Contraseña nueva (mín. 8, letras y números)") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth())
        MensajeError(errPass)
        msgPass?.let { Text(it, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            errPass = null
            scope.launch {
                val ok = intentar({ errPass = it }) { vm.cambiarPassword(actual, nueva) }
                if (ok != null) { msgPass = "Contraseña actualizada."; actual = ""; nueva = "" }
            }
        }) { Text("Cambiar contraseña") }
    }
}
