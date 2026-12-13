package com.example.mpazpsicoevalua.ui.screens.psicologo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.model.Alumno
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.components.ConCarga
import com.example.mpazpsicoevalua.ui.components.FiltroCursos
import com.example.mpazpsicoevalua.ui.components.MensajeError
import com.example.mpazpsicoevalua.ui.components.PantallaBase
import com.example.mpazpsicoevalua.ui.components.Titulo
import com.example.mpazpsicoevalua.ui.components.intentar
import com.example.mpazpsicoevalua.ui.components.rememberCargador
import kotlinx.coroutines.launch

/** El psicólogo administra los perfiles de los alumnos (crear / modificar / desactivar). */
@Composable
fun AlumnosScreen(vm: MainViewModel, onVolver: () -> Unit) {
    val cargador = rememberCargador { vm.alumnos() }
    var cursoFiltro by remember { mutableStateOf<String?>(null) }
    var dialogo by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf<Alumno?>(null) }
    val scope = rememberCoroutineScope()

    PantallaBase {
        Titulo("Alumnos")
        Button(onClick = { editando = null; dialogo = true }, modifier = Modifier.fillMaxWidth()) { Text("Agregar alumno") }
        Spacer(Modifier.height(12.dp))

        ConCarga(cargador, Modifier.weight(1f)) { lista: List<Alumno> ->
            if (lista.isEmpty()) Text("Aún no hay alumnos.")
            FiltroCursos(lista.map { it.curso }, cursoFiltro) { cursoFiltro = it }
            val visibles = lista.filter { cursoFiltro == null || it.curso == cursoFiltro }
            Text("${visibles.size} alumnos")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibles, key = { it.id }) { a ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(a.nombreCompleto, fontWeight = FontWeight.Bold)
                            Text("Usuario: ${a.nombreUsuario} · ${a.curso}")
                            a.fechaNacimiento?.let { Text("Nacimiento: $it") }
                            if (!a.activo) Text("Desactivado", color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { editando = a; dialogo = true }) { Text("Editar") }
                        }
                    }
                }
            }
        }

        TextButton(onClick = onVolver) { Text("Volver") }
    }

    if (dialogo) {
        val a = editando
        var usuario by remember(a) { mutableStateOf(a?.nombreUsuario ?: "") }
        var nombre by remember(a) { mutableStateOf(a?.nombreCompleto ?: "") }
        var curso by remember(a) { mutableStateOf(a?.curso ?: "") }
        var nacimiento by remember(a) { mutableStateOf(a?.fechaNacimiento ?: "") }
        var activo by remember(a) { mutableStateOf(a?.activo ?: true) }
        var error by remember(a) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { dialogo = false },
            title = { Text(if (a == null) "Nuevo alumno" else "Editar alumno") },
            text = {
                Column {
                    OutlinedTextField(usuario, { usuario = it }, label = { Text("Usuario (para ingresar)") },
                        enabled = a == null, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre completo") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(curso, { curso = it }, label = { Text("Curso") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(nacimiento, { nacimiento = it }, label = { Text("Nacimiento (AAAA-MM-DD)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (a != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = activo, onCheckedChange = { activo = it })
                            Spacer(Modifier.width(8.dp))
                            Text("Activo")
                        }
                    }
                    MensajeError(error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    error = null
                    scope.launch {
                        val ok = intentar({ error = it }) {
                            if (a == null) vm.crearAlumno(usuario.trim(), nombre.trim(), curso.trim(), nacimiento.trim())
                            else vm.modificarAlumno(a.id, nombre.trim(), curso.trim(), nacimiento.trim(), activo)
                        }
                        if (ok != null) { dialogo = false; cargador.cargar() }
                    }
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { dialogo = false }) { Text("Cancelar") } }
        )
    }
}
