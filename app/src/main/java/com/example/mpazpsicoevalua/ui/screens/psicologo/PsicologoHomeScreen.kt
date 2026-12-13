package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.AplicacionResumen
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.Sesion
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.etiqueta
import com.example.mpazpsicoevalua.util.formatearFecha

@Composable
fun PsicologoHomeScreen(
    vm: MainViewModel,
    onCatalogo: () -> Unit,
    onMateriales: () -> Unit,
    onAlumnos: () -> Unit,
    onResultados: () -> Unit,
    onPerfil: () -> Unit,
    onHistorial: () -> Unit,
    onDetalle: (Int) -> Unit,
    onSalir: () -> Unit
) {
    val sesion by vm.sesion.collectAsState()
    val nombre = (sesion as? Sesion.Psicologo)?.perfil?.nombreCompleto ?: ""
    val cargador = rememberCargador { vm.aplicaciones() }

    PantallaBase {
        Titulo("Panel del profesional")
        Text(nombre)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onCatalogo, modifier = Modifier.weight(1f)) { Text("Asignar evaluación") }
            OutlinedButton(onClick = onResultados, modifier = Modifier.weight(1f)) { Text("Resultados") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onMateriales, modifier = Modifier.weight(1f)) { Text("Materiales") }
            OutlinedButton(onClick = onAlumnos, modifier = Modifier.weight(1f)) { Text("Alumnos") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onPerfil, modifier = Modifier.weight(1f)) { Text("Mi perfil") }
            OutlinedButton(onClick = onHistorial, modifier = Modifier.weight(1f)) { Text("Historial") }
        }

        Spacer(Modifier.height(16.dp))
        Text("Evaluaciones asignadas", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        ConCarga(cargador, Modifier.weight(1f)) { lista: List<AplicacionResumen> ->
            if (lista.isEmpty()) Text("Aún no hay evaluaciones. Crea una con \"Asignar evaluación\".")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lista, key = { it.id }) { r ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { onDetalle(r.id) }) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(r.instrumentoNombre, fontWeight = FontWeight.Bold)
                            Text("${r.alumnoNombre} (${r.alumnoUsuario}) · ${r.curso}")
                            Text("Estado: ${r.estado.etiqueta()}")
                            Text("Creada: ${formatearFecha(r.fechaCreacion)}")
                        }
                    }
                }
            }
        }

        TextButton(onClick = onSalir) { Text("Cerrar sesión") }
    }
}
