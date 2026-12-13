package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.Alumno
import com.example.mpazpsicoevalua.data.model.CodigoGenerado
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.FiltroCursos
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import com.example.mpazpsicoevalua.util.formatearFecha
import kotlinx.coroutines.launch

/** Paso 2: elegir el alumno y generar el código de acceso. */
@Composable
fun NuevaAplicacionScreen(
    vm: MainViewModel,
    instrumentoId: Int,
    onListo: () -> Unit,
    onVolver: () -> Unit
) {
    val material = rememberCargador(instrumentoId) { vm.instrumento(instrumentoId) }
    val alumnos = rememberCargador { vm.alumnos().filter { it.activo } }
    var cursoFiltro by remember { mutableStateOf<String?>(null) }
    var seleccionado by remember { mutableStateOf<Int?>(null) }
    var generado by remember { mutableStateOf<CodigoGenerado?>(null) }
    var alumnoElegido by remember { mutableStateOf<Alumno?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    PantallaBase {
        Titulo("Asignar evaluación")
        ConCarga(material) { m -> Text(m.nombre, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(16.dp))

        val codigoActual = generado
        if (codigoActual == null) {
            Text("Selecciona al alumno:")
            Spacer(Modifier.height(8.dp))

            ConCarga(alumnos, Modifier.weight(1f)) { lista: List<Alumno> ->
                if (lista.isEmpty()) Text("No hay alumnos activos. Créalos en la sección \"Alumnos\".")
                FiltroCursos(lista.map { it.curso }, cursoFiltro) { cursoFiltro = it; seleccionado = null }
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    lista.filter { cursoFiltro == null || it.curso == cursoFiltro }.forEach { a ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { seleccionado = a.id; error = null },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = seleccionado == a.id, onClick = { seleccionado = a.id; error = null })
                            Text("${a.nombreCompleto} (${a.nombreUsuario}) · ${a.curso}")
                        }
                    }
                }

                MensajeError(error)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val alumno = lista.firstOrNull { it.id == seleccionado }
                        if (alumno == null) {
                            error = "Selecciona un alumno."
                        } else {
                            scope.launch {
                                val r = intentar({ error = it }) { vm.asignarEvaluacion(instrumentoId, alumno.id) }
                                if (r != null) { generado = r; alumnoElegido = alumno }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Asignar y generar código") }
            }
            TextButton(onClick = onVolver) { Text("Cancelar") }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Código de acceso para ${alumnoElegido?.nombreCompleto ?: ""}")
                    Text("Usuario: ${alumnoElegido?.nombreUsuario ?: ""}")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        codigoActual.codigo,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Vence: ${formatearFecha(codigoActual.expiraEn)}. De un solo uso. El alumno entra solo con este código.")
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onListo,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Volver al panel") }
        }
    }
}
