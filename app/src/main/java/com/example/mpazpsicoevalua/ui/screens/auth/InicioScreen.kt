package com.example.mpazpsicoevalua.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo

@Composable
fun InicioScreen(vm: MainViewModel, onPsicologo: () -> Unit, onEstudiante: () -> Unit) {
    val aviso by vm.aviso.collectAsState()

    PantallaBase {
        Spacer(Modifier.weight(1f))
        Titulo("MPAZ PsicoEvalúa")
        Text("Aplicación supervisada de instrumentos. Todos los datos son de demostración y ficticios.")
        MensajeError(aviso)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { vm.consumirAviso(); onPsicologo() },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Soy psicólogo(a) PIE") }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { vm.consumirAviso(); onEstudiante() },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Soy estudiante") }
        Spacer(Modifier.weight(1f))
    }
}
