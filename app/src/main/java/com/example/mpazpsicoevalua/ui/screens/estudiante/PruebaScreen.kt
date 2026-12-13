package com.example.mpazpsicoevalua.ui.screens.estudiante

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.PruebaCargada
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.intentar
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import kotlinx.coroutines.launch

@Composable
fun PruebaScreen(vm: MainViewModel, onTerminar: () -> Unit) {
    val cargador = rememberCargador { vm.cargarPrueba() }
    var indice by remember { mutableIntStateOf(0) }
    val respuestas = remember { mutableStateMapOf<Int, Int>() }
    var enviando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // El estudiante no puede salir de la prueba con el botón atrás
    BackHandler { }

    PantallaBase {
        ConCarga(cargador, Modifier.weight(1f)) { p: PruebaCargada ->
            if (p.preguntas.isEmpty()) {
                Text("Esta actividad no tiene preguntas. Avisa al profesional.")
            } else {
                val pregunta = p.preguntas[indice]
                val esUltima = indice == p.preguntas.size - 1

                Text("Pregunta ${indice + 1} de ${p.preguntas.size}", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { (indice + 1f) / p.preguntas.size },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(pregunta.texto, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))

                p.opciones.forEachIndexed { pos, texto ->
                    val valor = pos + 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { respuestas[pregunta.id] = valor }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = respuestas[pregunta.id] == valor,
                            onClick = { respuestas[pregunta.id] = valor }
                        )
                        Text(texto, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                MensajeError(error)
                Spacer(Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { indice-- },
                        enabled = indice > 0 && !enviando,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) { Text("Anterior") }

                    Button(
                        onClick = {
                            if (esUltima) {
                                enviando = true
                                error = null
                                scope.launch {
                                    // Si falla (sin internet), las respuestas siguen en pantalla para reintentar
                                    val ok = intentar({ error = it }) { vm.enviarRespuestas(respuestas.toMap()) }
                                    enviando = false
                                    if (ok != null) onTerminar()
                                }
                            } else {
                                indice++
                            }
                        },
                        enabled = respuestas.containsKey(pregunta.id) && !enviando,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) { Text(if (esUltima) (if (enviando) "Enviando…" else "Finalizar") else "Siguiente") }
                }
            }
        }
    }
}
