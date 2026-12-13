package com.example.mpazpsicoevalua.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpazpsicoevalua.data.remote.ApiException
import kotlinx.coroutines.launch

@Composable
fun PantallaBase(contenido: @Composable ColumnScope.() -> Unit) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            content = contenido
        )
    }
}

@Composable
fun Titulo(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun MensajeError(texto: String?) {
    if (texto != null) {
        Text(texto, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
    }
}

/** Ejecuta una llamada a la API y entrega el mensaje de error en vez de cerrar la app. */
suspend fun <T> intentar(alError: (String) -> Unit, bloque: suspend () -> T): T? =
    try {
        bloque()
    } catch (e: ApiException) {
        alError(e.message ?: "Ocurrió un error.")
        null
    }

// ---------- Carga de datos con estados (cargando / error / listo) ----------

sealed interface Carga<out T> {
    data object Cargando : Carga<Nothing>
    data class Ok<T>(val datos: T) : Carga<T>
    data class Error(val mensaje: String) : Carga<Nothing>
}

class Cargador<T>(private val bloque: suspend () -> T) {
    var estado by mutableStateOf<Carga<T>>(Carga.Cargando)
        private set

    suspend fun cargar() {
        estado = Carga.Cargando
        estado = try {
            Carga.Ok(bloque())
        } catch (e: ApiException) {
            Carga.Error(e.message ?: "Ocurrió un error.")
        }
    }
}

@Composable
fun <T> rememberCargador(vararg claves: Any?, bloque: suspend () -> T): Cargador<T> {
    val cargador = remember(*claves) { Cargador(bloque) }
    LaunchedEffect(cargador) { cargador.cargar() }
    return cargador
}

@Composable
fun <T> ConCarga(
    cargador: Cargador<T>,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.(T) -> Unit
) {
    val scope = rememberCoroutineScope()
    when (val e = cargador.estado) {
        is Carga.Cargando -> Box(modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is Carga.Error -> Column(modifier) {
            Text(e.mensaje, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { scope.launch { cargador.cargar() } }) { Text("Reintentar") }
        }
        is Carga.Ok -> Column(modifier) { contenido(e.datos) }
    }
}
