package com.example.mpazpsicoevalua.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Botones para filtrar por curso. null = todos. */
@Composable
fun FiltroCursos(cursos: List<String>, seleccionado: String?, onElegir: (String?) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(selected = seleccionado == null, onClick = { onElegir(null) }, label = { Text("Todos") })
        cursos.filter { it.isNotBlank() }.distinct().sorted().forEach { c ->
            FilterChip(selected = seleccionado == c, onClick = { onElegir(c) }, label = { Text(c) })
        }
    }
}
