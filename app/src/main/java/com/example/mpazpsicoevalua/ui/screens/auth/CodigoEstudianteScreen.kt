package com.example.mpazpsicoevalua.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import kotlinx.coroutines.launch

@Composable
fun CodigoEstudianteScreen(vm: MainViewModel, onIngreso: () -> Unit, onVolver: () -> Unit) {
    var codigo by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    PantallaBase {
        Titulo("Ingreso de estudiante")
        Text("Escribe el código de 6 dígitos que te entregó el profesional.")
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = codigo,
            onValueChange = {
                if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                    codigo = it
                    error = null
                }
            },
            label = { Text("Código de acceso") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        MensajeError(error)

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (codigo.length != 6) {
                    error = "El código tiene 6 dígitos."
                } else {
                    enviando = true
                    scope.launch {
                        val ok = intentar({ error = it }) { vm.ingresarAlumno(codigo) }
                        enviando = false
                        if (ok != null) onIngreso()
                    }
                }
            },
            enabled = !enviando,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (enviando) "Verificando…" else "Entrar") }

        TextButton(onClick = onVolver) { Text("Volver") }
    }
}
