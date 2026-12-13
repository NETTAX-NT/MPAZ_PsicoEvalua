package com.example.mpazpsicoevalua.util

import com.example.mpazpsicoevalua.data.model.EstadoAplicacion
import com.example.mpazpsicoevalua.data.model.EstadoInstrumento
import com.example.mpazpsicoevalua.data.model.TipoInstrumento
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatearFecha(millis: Long?): String {
    if (millis == null) return "—"
    return SimpleDateFormat("dd-MM-yyyy HH:mm", Locale("es", "CL")).format(Date(millis))
}

fun EstadoAplicacion.etiqueta(): String = when (this) {
    EstadoAplicacion.PENDIENTE -> "Pendiente"
    EstadoAplicacion.EN_DESARROLLO -> "En desarrollo"
    EstadoAplicacion.FINALIZADA -> "Finalizada"
    EstadoAplicacion.REVISADA -> "Revisada"
}

fun EstadoInstrumento.etiqueta(): String = when (this) {
    EstadoInstrumento.DISPONIBLE -> "Disponible"
    EstadoInstrumento.NO_DISPONIBLE -> "No disponible"
    EstadoInstrumento.PENDIENTE_AUTORIZACION -> "Pendiente de autorización"
}

fun TipoInstrumento.etiqueta(): String = when (this) {
    TipoInstrumento.CUESTIONARIO_EDUCATIVO -> "Cuestionario educativo"
    TipoInstrumento.PRUEBA_SIMULADA -> "Prueba simulada"
}

/** 83.3 -> "83,3" (formato chileno) */
fun formatearDecimal(valor: Double?, decimales: Int = 1): String {
    if (valor == null) return "—"
    return String.format(Locale("es", "CL"), "%.${decimales}f", valor)
}
