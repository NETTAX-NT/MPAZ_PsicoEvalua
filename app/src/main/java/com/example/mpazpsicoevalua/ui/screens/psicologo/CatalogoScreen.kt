package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.EstadoInstrumento
import com.example.mpazpsicoevalua.data.model.InstrumentoResumen
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.etiqueta

/** Paso 1 de asignar una evaluación: elegir el material. */
@Composable
fun CatalogoScreen(vm: MainViewModel, onElegir: (Int) -> Unit, onVolver: () -> Unit) {
    val cargador = rememberCargador { vm.instrumentos() }

    PantallaBase {
        Titulo("Elige el material a aplicar")

        ConCarga(cargador, Modifier.weight(1f)) { lista: List<InstrumentoResumen> ->
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lista, key = { it.id }) { i ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(i.nombre, fontWeight = FontWeight.Bold)
                            Text(i.tipo.etiqueta())
                            Text("Edad: ${i.rangoEdad} · ${i.tiempoEstimadoMin} min · ${i.nPreguntas} preguntas")
                            Spacer(Modifier.height(4.dp))
                            Text(i.descripcion)
                            Spacer(Modifier.height(4.dp))
                            Text("Estado: ${i.estado.etiqueta()}")
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { onElegir(i.id) },
                                enabled = i.estado == EstadoInstrumento.DISPONIBLE && i.nPreguntas > 0
                            ) { Text("Aplicar") }
                        }
                    }
                }
            }
        }

        TextButton(onClick = onVolver) { Text("Volver") }
    }
}
