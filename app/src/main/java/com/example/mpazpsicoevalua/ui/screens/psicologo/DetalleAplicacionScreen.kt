package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.CodigoGenerado
import com.example.mpazpsicoevalua.data.model.DetalleAplicacion
import com.example.mpazpsicoevalua.data.model.EstadoAplicacion
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.etiqueta
import com.example.mpazpsicoevalua.util.formatearFecha
import kotlinx.coroutines.launch

@Composable
fun DetalleAplicacionScreen(vm: MainViewModel, aplicacionId: Int, onVolver: () -> Unit) {
    val cargador = rememberCargador(aplicacionId) { vm.detalle(aplicacionId, registrar = true) }

    PantallaBase {
        Titulo("Detalle de la evaluación")
        ConCarga(cargador, Modifier.weight(1f)) { d: DetalleAplicacion ->
            ContenidoDetalle(vm, d) { cargador.cargar() }
        }
        TextButton(onClick = onVolver) { Text("Volver") }
    }
}

@Composable
private fun ColumnScope.ContenidoDetalle(vm: MainViewModel, d: DetalleAplicacion, recargar: suspend () -> Unit) {
    var observacion by remember(d) { mutableStateOf(d.observacion ?: "") }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var nuevoCodigo by remember { mutableStateOf<CodigoGenerado?>(null) }
    val scope = rememberCoroutineScope()
    val finalizada = d.estado == EstadoAplicacion.FINALIZADA || d.estado == EstadoAplicacion.REVISADA

    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Text(d.instrumentoNombre, fontWeight = FontWeight.Bold)
        Text("Alumno: ${d.alumnoNombre} (${d.alumnoUsuario}) · ${d.curso}")
        Text("Estado: ${d.estado.etiqueta()}")
        Text("Creada: ${formatearFecha(d.fechaCreacion)}")
        Text("Inicio: ${formatearFecha(d.fechaInicio)}")
        Text("Fin: ${formatearFecha(d.fechaFin)}")

        if (!finalizada) {
            Spacer(Modifier.height(8.dp))
            val codigo = nuevoCodigo?.codigo ?: d.codigoAcceso
            val vence = nuevoCodigo?.expiraEn ?: d.codigoExpiraEn
            if (codigo != null) Text("Código: $codigo (vence ${formatearFecha(vence)})", fontWeight = FontWeight.Bold)
            else Text("El alumno ya ingresó y está respondiendo.")
            MensajeError(error)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                error = null
                scope.launch {
                    val r = intentar({ error = it }) { vm.regenerarCodigo(d.id) }
                    if (r != null) nuevoCodigo = r
                }
            }) { Text("Generar código nuevo") }
        }
        Spacer(Modifier.height(16.dp))

        if (finalizada) {
            Text("Respuestas", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            d.respuestas.forEach { r ->
                Text("${r.orden}. ${r.texto}")
                Text(
                    "→ ${d.opciones.getOrElse(r.valor - 1) { r.valor.toString() }}",
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
            }

            if (d.puntajePrueba != null) {
                Text("Puntaje de prueba: ${d.puntajePrueba}", fontWeight = FontWeight.Bold)
                Text(
                    "Valor de apoyo. No constituye interpretación ni diagnóstico; la interpretación es responsabilidad exclusiva del profesional.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = observacion,
                onValueChange = { observacion = it; mensaje = null },
                label = { Text("Observación profesional") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            MensajeError(error)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                error = null
                scope.launch {
                    val ok = intentar({ error = it }) { vm.guardarObservacion(d.id, observacion) }
                    if (ok != null) mensaje = "Observación guardada. Evaluación marcada como revisada."
                }
            }) { Text("Guardar y marcar como revisada") }
            mensaje?.let { Text(it) }
        } else {
            Text("Las respuestas estarán disponibles cuando el estudiante finalice la actividad.")
        }
    }
}
