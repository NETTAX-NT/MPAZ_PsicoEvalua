package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.RegistroAuditoria
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.formatearFecha

@Composable
fun HistorialScreen(vm: MainViewModel, onVolver: () -> Unit) {
    val cargador = rememberCargador { vm.auditoria() }

    PantallaBase {
        Titulo("Historial de acciones")

        ConCarga(cargador, Modifier.weight(1f)) { registros: List<RegistroAuditoria> ->
            if (registros.isEmpty()) Text("Sin registros todavía.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(registros, key = { it.id }) { r ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(r.accion.replace("_", " "), fontWeight = FontWeight.Bold)
                            Text(r.detalle)
                            Text(formatearFecha(r.fecha), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        TextButton(onClick = onVolver) { Text("Volver") }
    }
}
