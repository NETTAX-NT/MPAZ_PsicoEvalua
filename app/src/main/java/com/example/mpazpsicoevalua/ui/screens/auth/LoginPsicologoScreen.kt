package com.example.mpazpsicoevalua.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import kotlinx.coroutines.launch

@Composable
fun LoginPsicologoScreen(vm: MainViewModel, onExito: () -> Unit, onVolver: () -> Unit) {
    var usuario by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    PantallaBase {
        Titulo("Acceso profesional")

        OutlinedTextField(
            value = usuario,
            onValueChange = { usuario = it; error = null },
            label = { Text("Usuario") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = null },
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        MensajeError(error)

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (usuario.isBlank() || password.isBlank()) {
                    error = "Completa usuario y contraseña."
                } else {
                    enviando = true
                    scope.launch {
                        val ok = intentar({ error = it }) { vm.loginPsicologo(usuario, password) }
                        enviando = false
                        if (ok != null) onExito()
                    }
                }
            },
            enabled = !enviando,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (enviando) "Ingresando…" else "Ingresar") }

        TextButton(onClick = onVolver) { Text("Volver") }

        Spacer(Modifier.height(24.dp))
        Text(
            "Cuenta de demostración: psicologo / Psico2026!",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
