package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.ResultadoInstrumento
import com.example.mpazpsicoevalua.data.model.Resultados
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.formatearDecimal
import com.example.mpazpsicoevalua.util.formatearFecha

/** El psicólogo revisa y analiza los resultados de los alumnos, material por material. */
@Composable
fun ResultadosScreen(vm: MainViewModel, onDetalle: (Int) -> Unit, onVolver: () -> Unit) {
    val cargador = rememberCargador { vm.resultados() }

    PantallaBase {
        Titulo("Resultados y análisis")
        ConCarga(cargador, Modifier.weight(1f)) { r: Resultados ->
            ContenidoResultados(r, onDetalle)
        }
        TextButton(onClick = onVolver) { Text("Volver") }
    }
}

@Composable
private fun ColumnScope.ContenidoResultados(r: Resultados, onDetalle: (Int) -> Unit) {
    var elegido by remember(r) { mutableStateOf(r.instrumentos.firstOrNull()?.instrumentoId) }
    val actual = r.instrumentos.firstOrNull { it.instrumentoId == elegido }

    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Resumen general", fontWeight = FontWeight.Bold)
                Text("Finalizadas: ${r.totales.finalizadas} (revisadas: ${r.totales.revisadas})")
                Text("Pendientes: ${r.totales.pendientes} · En desarrollo: ${r.totales.enDesarrollo}")
            }
        }
        Spacer(Modifier.height(12.dp))

        if (r.instrumentos.isEmpty()) {
            Text("Todavía no hay evaluaciones finalizadas para analizar.")
            return@Column
        }

        Text("Material", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        r.instrumentos.forEach { i ->
            FilterChip(
                selected = i.instrumentoId == elegido,
                onClick = { elegido = i.instrumentoId },
                label = { Text("${i.nombre} (${i.finalizadas})") },
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
        Spacer(Modifier.height(12.dp))

        if (actual != null) AnalisisMaterial(actual, onDetalle)

        Spacer(Modifier.height(16.dp))
        Text(
            "Los puntajes y promedios son valores de apoyo. No constituyen interpretación ni diagnóstico; la interpretación es responsabilidad exclusiva del profesional.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun AnalisisMaterial(i: ResultadoInstrumento, onDetalle: (Int) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(i.nombre, fontWeight = FontWeight.Bold)
            Text("Alumnos evaluados: ${i.finalizadas}")
            if (i.permitePuntaje) {
                Text("Puntaje promedio: ${formatearDecimal(i.promedio, 2)} de ${i.puntajeMax ?: "—"}")
                Text("Mínimo: ${i.minimo ?: "—"} · Máximo: ${i.maximo ?: "—"}")
            } else {
                Text("Este material no calcula puntaje.")
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("Análisis por pregunta", style = MaterialTheme.typography.titleMedium)
    Text("Cantidad de alumnos que eligió cada opción", style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(8.dp))

    i.preguntas.forEach { p ->
        val total = p.distribucion.sum()
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("${p.orden}. ${p.texto}", fontWeight = FontWeight.Medium)
                Text("Promedio de respuesta: ${formatearDecimal(p.promedio, 2)} de ${i.opciones.size}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                i.opciones.forEachIndexed { k, opcion ->
                    val n = p.distribucion.getOrElse(k) { 0 }
                    Text("$opcion: $n", style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(
                        progress = { if (total == 0) 0f else n.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("Resultados por alumno", style = MaterialTheme.typography.titleMedium)
    Text("Toca un alumno para ver sus respuestas", style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(8.dp))

    i.alumnos.forEach { a ->
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onDetalle(a.aplicacionId) }) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("${a.alumnoNombre} (${a.alumnoUsuario}) · ${a.curso}", fontWeight = FontWeight.Bold)
                if (a.puntaje != null) {
                    Text("Puntaje: ${a.puntaje} de ${i.puntajeMax ?: "—"}" +
                        (a.porcentaje?.let { " (${formatearDecimal(it, 1)}%)" } ?: ""))
                    a.diferenciaConPromedio?.let {
                        val signo = if (it > 0) "+" else ""
                        Text("Diferencia con el promedio del grupo: $signo${formatearDecimal(it, 2)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Finalizó: ${formatearFecha(a.fechaFin)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
