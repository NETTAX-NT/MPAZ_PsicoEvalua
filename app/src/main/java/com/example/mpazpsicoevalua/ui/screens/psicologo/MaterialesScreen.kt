package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.InstrumentoResumen
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.etiqueta
import kotlinx.coroutines.launch

/** Lista de materiales que el psicólogo puede crear, modificar o duplicar. */
@Composable
fun MaterialesScreen(vm: MainViewModel, onAbrir: (Int) -> Unit, onVolver: () -> Unit) {
    val cargador = rememberCargador { vm.instrumentos() }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    PantallaBase {
        Titulo("Materiales")
        Button(onClick = { onAbrir(0) }, modifier = Modifier.fillMaxWidth()) { Text("Crear material nuevo") }
        MensajeError(error)
        Spacer(Modifier.height(12.dp))

        ConCarga(cargador, Modifier.weight(1f)) { lista: List<InstrumentoResumen> ->
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lista, key = { it.id }) { i ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(i.nombre, fontWeight = FontWeight.Bold)
                            Text("${i.tipo.etiqueta()} · ${i.nPreguntas} preguntas")
                            Text("Estado: ${i.estado.etiqueta()}")
                            Text("Autor: ${i.autor}${if (i.esPropio) " (tú)" else ""} · Aplicado ${i.nAplicaciones} vez/veces")
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (i.esPropio) {
                                    Button(onClick = { onAbrir(i.id) }) { Text("Editar") }
                                } else {
                                    OutlinedButton(onClick = { onAbrir(i.id) }) { Text("Ver") }
                                }
                                OutlinedButton(onClick = {
                                    error = null
                                    scope.launch {
                                        val nuevo = intentar({ error = it }) { vm.duplicarInstrumento(i.id) }
                                        if (nuevo != null) onAbrir(nuevo)
                                    }
                                }) { Text("Duplicar") }
                            }
                        }
                    }
                }
            }
        }

        TextButton(onClick = onVolver) { Text("Volver") }
    }
}
