package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.*
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.etiqueta
import kotlinx.coroutines.launch

/** instrumentoId == 0 -> crear material nuevo. Otro valor -> ver / modificar ese material. */
@Composable
fun MaterialEditorScreen(vm: MainViewModel, instrumentoId: Int, onVolver: () -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    val cargador = rememberCargador(instrumentoId, version) {
        if (instrumentoId == 0) null else vm.instrumento(instrumentoId)
    }

    PantallaBase {
        Titulo(if (instrumentoId == 0) "Nuevo material" else "Material")
        ConCarga(cargador, Modifier.weight(1f)) { detalle: InstrumentoDetalle? ->
            Editor(vm, detalle, onVolver, recargar = { version++ })
        }
        TextButton(onClick = onVolver) { Text("Volver") }
    }
}

@Composable
private fun ColumnScope.Editor(
    vm: MainViewModel,
    inicial: InstrumentoDetalle?,
    onVolver: () -> Unit,
    recargar: () -> Unit
) {
    val esNuevo = inicial == null
    val editable = esNuevo || inicial!!.esPropio
    val aplicado = (inicial?.nAplicaciones ?: 0) > 0

    var nombre by remember(inicial) { mutableStateOf(inicial?.nombre ?: "") }
    var tipo by remember(inicial) { mutableStateOf(inicial?.tipo ?: TipoInstrumento.CUESTIONARIO_EDUCATIVO) }
    var descripcion by remember(inicial) { mutableStateOf(inicial?.descripcion ?: "") }
    var rangoEdad by remember(inicial) { mutableStateOf(inicial?.rangoEdad ?: "") }
    var instrucciones by remember(inicial) { mutableStateOf(inicial?.instrucciones ?: "") }
    var tiempo by remember(inicial) { mutableStateOf((inicial?.tiempoEstimadoMin ?: 10).toString()) }
    var opciones by remember(inicial) {
        mutableStateOf(inicial?.opciones?.joinToString("\n") ?: "Nunca\nA veces\nCasi siempre\nSiempre")
    }
    var permitePuntaje by remember(inicial) { mutableStateOf(inicial?.permitePuntaje ?: true) }
    var estado by remember(inicial) { mutableStateOf(inicial?.estado ?: EstadoInstrumento.DISPONIBLE) }
    var preguntasNuevas by remember { mutableStateOf("") }

    var error by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var preguntaEditando by remember { mutableStateOf<Pregunta?>(null) }
    var textoPregunta by remember { mutableStateOf("") }
    var agregando by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun formulario(): InstrumentoForm? {
        val minutos = tiempo.trim().toIntOrNull()
        if (minutos == null) { error = "El tiempo estimado debe ser un número."; return null }
        return InstrumentoForm(
            nombre = nombre.trim(),
            tipo = tipo,
            descripcion = descripcion.trim(),
            rangoEdad = rangoEdad.trim(),
            instrucciones = instrucciones.trim(),
            tiempoEstimadoMin = minutos,
            opciones = opciones.lines().map { it.trim() }.filter { it.isNotEmpty() },
            permitePuntaje = permitePuntaje,
            estado = estado
        )
    }

    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        if (!editable) Text("Este material es de otro profesional: solo puedes verlo o duplicarlo.", style = MaterialTheme.typography.bodySmall)
        if (aplicado) Text(
            "Ya fue aplicado ${inicial!!.nAplicaciones} vez/veces: no se pueden cambiar las opciones de respuesta ni agregar o quitar preguntas. Puedes duplicarlo para crear una versión nueva.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(nombre, { nombre = it; error = null }, label = { Text("Nombre") }, enabled = editable,
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))

        Text("Tipo", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoInstrumento.entries.forEach { t ->
                FilterChip(selected = tipo == t, onClick = { if (editable) tipo = t }, label = { Text(t.etiqueta()) })
            }
        }
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(descripcion, { descripcion = it; error = null }, label = { Text("Descripción") }, enabled = editable,
            minLines = 2, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(rangoEdad, { rangoEdad = it; error = null }, label = { Text("Rango de edad (ej: 9 a 14 años)") },
            enabled = editable, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(instrucciones, { instrucciones = it; error = null }, label = { Text("Instrucciones para el alumno") },
            enabled = editable, minLines = 3, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(tiempo, { tiempo = it.filter(Char::isDigit); error = null }, label = { Text("Tiempo estimado (minutos)") },
            enabled = editable, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(opciones, { opciones = it; error = null }, label = { Text("Opciones de respuesta (una por línea)") },
            enabled = editable && !aplicado, minLines = 3, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = permitePuntaje, onCheckedChange = { permitePuntaje = it }, enabled = editable && !aplicado)
            Spacer(Modifier.width(8.dp))
            Text("Calcular puntaje de apoyo")
        }
        Spacer(Modifier.height(8.dp))

        Text("Estado", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(EstadoInstrumento.DISPONIBLE, EstadoInstrumento.NO_DISPONIBLE).forEach { e ->
                FilterChip(selected = estado == e, onClick = { if (editable) estado = e }, label = { Text(e.etiqueta()) })
            }
        }

        if (esNuevo) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(preguntasNuevas, { preguntasNuevas = it; error = null },
                label = { Text("Preguntas (una por línea)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        }

        MensajeError(error)
        mensaje?.let { Text(it, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(12.dp))

        if (editable) {
            Button(onClick = {
                error = null; mensaje = null
                val f = formulario() ?: return@Button
                scope.launch {
                    if (esNuevo) {
                        val lista = preguntasNuevas.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        val id = intentar({ error = it }) { vm.crearInstrumento(f, lista) }
                        if (id != null) onVolver()
                    } else {
                        val ok = intentar({ error = it }) { vm.modificarInstrumento(inicial!!.id, f) }
                        if (ok != null) { mensaje = "Cambios guardados."; recargar() }
                    }
                }
            }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(if (esNuevo) "Crear material" else "Guardar cambios") }
        }

        // ----- Preguntas (solo materiales ya creados) -----
        if (!esNuevo) {
            Spacer(Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            Text("Preguntas (${inicial!!.preguntas.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            inicial.preguntas.forEach { p ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${p.orden}. ${p.texto}")
                        if (editable) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { preguntaEditando = p; textoPregunta = p.texto; agregando = false }) { Text("Editar") }
                                if (!aplicado) {
                                    TextButton(onClick = {
                                        error = null
                                        scope.launch {
                                            val ok = intentar({ error = it }) { vm.eliminarPregunta(inicial.id, p.id) }
                                            if (ok != null) recargar()
                                        }
                                    }) { Text("Eliminar") }
                                }
                            }
                        }
                    }
                }
            }
            if (editable && !aplicado) {
                OutlinedButton(onClick = { agregando = true; preguntaEditando = null; textoPregunta = "" }) { Text("Agregar pregunta") }
            }

            if (editable && !aplicado) {
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = { confirmarEliminar = true }) {
                    Text("Eliminar material", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    // Diálogo para agregar / editar una pregunta
    if (agregando || preguntaEditando != null) {
        AlertDialog(
            onDismissRequest = { agregando = false; preguntaEditando = null },
            title = { Text(if (agregando) "Nueva pregunta" else "Editar pregunta") },
            text = {
                OutlinedTextField(textoPregunta, { textoPregunta = it }, label = { Text("Texto de la pregunta") }, minLines = 2,
                    modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = inicial!!.id
                    val editando = preguntaEditando
                    scope.launch {
                        val ok = intentar({ error = it }) {
                            if (editando == null) vm.agregarPregunta(id, textoPregunta) else vm.modificarPregunta(id, editando.id, textoPregunta)
                        }
                        agregando = false; preguntaEditando = null
                        if (ok != null) recargar()
                    }
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { agregando = false; preguntaEditando = null }) { Text("Cancelar") } }
        )
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("¿Eliminar material?") },
            text = { Text("Se eliminará el material y sus preguntas. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    scope.launch {
                        val ok = intentar({ error = it }) { vm.eliminarInstrumento(inicial!!.id) }
                        if (ok != null) onVolver()
                    }
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } }
        )
    }
}
