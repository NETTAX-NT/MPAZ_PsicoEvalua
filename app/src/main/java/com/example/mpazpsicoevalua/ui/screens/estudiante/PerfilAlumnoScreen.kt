package com.example.mpazpsicoevalua.ui.screens.estudiante

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.SesionAlumno
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.rememberCargador

/** Perfil del alumno + la evaluación que se le asignó (instrucciones y botón para comenzar). */
@Composable
fun PerfilAlumnoScreen(vm: MainViewModel, onComenzar: () -> Unit, onSalir: () -> Unit) {
    val cargador = rememberCargador { vm.sesionAlumno() }

    // El estudiante no puede volver atrás desde aquí
    BackHandler { }

    PantallaBase {
        Titulo("Mi perfil")
        ConCarga(cargador, Modifier.weight(1f)) { s: SesionAlumno ->
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(s.alumno.nombreCompleto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Usuario: ${s.alumno.nombreUsuario}")
                        Text("Curso: ${s.alumno.curso ?: "—"}")
                        s.alumno.fechaNacimiento?.let { Text("Fecha de nacimiento: $it") }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Tu actividad", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(s.aplicacion.instrumentoNombre, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Instrucciones", style = MaterialTheme.typography.titleSmall)
                Text(s.aplicacion.instrucciones, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Text("Tiempo estimado: ${s.aplicacion.tiempoEstimadoMin} minutos")
                Text("Cantidad de preguntas: ${s.aplicacion.nPreguntas}")
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onComenzar,
                    enabled = s.aplicacion.nPreguntas > 0,
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) { Text("Comenzar") }
            }
        }
        TextButton(onClick = onSalir) { Text("Salir") }
    }
}
