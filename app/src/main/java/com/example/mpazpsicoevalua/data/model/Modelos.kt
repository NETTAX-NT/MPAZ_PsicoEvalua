package com.example.mpazpsicoevalua.data.model

enum class TipoInstrumento { CUESTIONARIO_EDUCATIVO, PRUEBA_SIMULADA }

enum class EstadoInstrumento { DISPONIBLE, NO_DISPONIBLE, PENDIENTE_AUTORIZACION }

enum class EstadoAplicacion { PENDIENTE, EN_DESARROLLO, FINALIZADA, REVISADA }

// ---------------- Perfiles ----------------

data class Perfil(
    val id: Int,
    val rol: String,
    val nombreUsuario: String,
    val nombreCompleto: String,
    val email: String?,
    val telefono: String?,
    val especialidad: String?,
    val curso: String?,
    val fechaNacimiento: String?
)

data class Alumno(
    val id: Int,
    val nombreUsuario: String,
    val nombreCompleto: String,
    val curso: String,
    val fechaNacimiento: String?,
    val activo: Boolean
)

// ---------------- Materiales ----------------

data class InstrumentoResumen(
    val id: Int,
    val nombre: String,
    val tipo: TipoInstrumento,
    val descripcion: String,
    val rangoEdad: String,
    val tiempoEstimadoMin: Int,
    val estado: EstadoInstrumento,
    val esPropio: Boolean,
    val autor: String,
    val nPreguntas: Int,
    val nAplicaciones: Int
)

data class Pregunta(val id: Int, val orden: Int, val texto: String)

data class InstrumentoDetalle(
    val id: Int,
    val nombre: String,
    val tipo: TipoInstrumento,
    val descripcion: String,
    val rangoEdad: String,
    val instrucciones: String,
    val tiempoEstimadoMin: Int,
    val opciones: List<String>,
    val permitePuntaje: Boolean,
    val estado: EstadoInstrumento,
    val esPropio: Boolean,
    val nAplicaciones: Int,
    val preguntas: List<Pregunta>
)

/** Datos que el psicólogo escribe al crear o modificar un material. */
data class InstrumentoForm(
    val nombre: String,
    val tipo: TipoInstrumento,
    val descripcion: String,
    val rangoEdad: String,
    val instrucciones: String,
    val tiempoEstimadoMin: Int,
    val opciones: List<String>,
    val permitePuntaje: Boolean,
    val estado: EstadoInstrumento
)

// ---------------- Aplicaciones ----------------

data class AplicacionResumen(
    val id: Int,
    val estado: EstadoAplicacion,
    val fechaCreacion: Long,
    val fechaFin: Long?,
    val instrumentoNombre: String,
    val alumnoUsuario: String,
    val alumnoNombre: String,
    val curso: String
)

data class RespuestaDetalle(val orden: Int, val texto: String, val valor: Int)

data class DetalleAplicacion(
    val id: Int,
    val estado: EstadoAplicacion,
    val instrumentoNombre: String,
    val opciones: List<String>,
    val alumnoUsuario: String,
    val alumnoNombre: String,
    val curso: String,
    val codigoAcceso: String?,
    val codigoExpiraEn: Long?,
    val fechaCreacion: Long,
    val fechaInicio: Long?,
    val fechaFin: Long?,
    val puntajePrueba: Int?,
    val observacion: String?,
    val respuestas: List<RespuestaDetalle>
)

data class CodigoGenerado(val id: Int, val codigo: String, val expiraEn: Long)

data class RegistroAuditoria(val id: Int, val accion: String, val detalle: String, val fecha: Long)

// ---------------- Resultados y análisis ----------------

data class TotalesResultados(val pendientes: Int, val enDesarrollo: Int, val finalizadas: Int, val revisadas: Int)

data class AnalisisPregunta(val orden: Int, val texto: String, val promedio: Double?, val distribucion: List<Int>)

data class ResultadoAlumno(
    val aplicacionId: Int,
    val alumnoUsuario: String,
    val alumnoNombre: String,
    val curso: String,
    val puntaje: Int?,
    val porcentaje: Double?,
    val diferenciaConPromedio: Double?,
    val fechaFin: Long?
)

data class ResultadoInstrumento(
    val instrumentoId: Int,
    val nombre: String,
    val opciones: List<String>,
    val nPreguntas: Int,
    val permitePuntaje: Boolean,
    val puntajeMax: Int?,
    val finalizadas: Int,
    val promedio: Double?,
    val minimo: Int?,
    val maximo: Int?,
    val preguntas: List<AnalisisPregunta>,
    val alumnos: List<ResultadoAlumno>
)

data class Resultados(val totales: TotalesResultados, val instrumentos: List<ResultadoInstrumento>)

// ---------------- Alumno ----------------

data class IngresoAlumno(val aplicacionId: Int, val nombreCompleto: String)

data class AplicacionAsignada(
    val id: Int,
    val estado: EstadoAplicacion,
    val instrumentoNombre: String,
    val instrucciones: String,
    val tiempoEstimadoMin: Int,
    val nPreguntas: Int
)

data class SesionAlumno(val alumno: Perfil, val aplicacion: AplicacionAsignada)

data class PruebaCargada(
    val aplicacionId: Int,
    val instrumentoNombre: String,
    val instrucciones: String,
    val tiempoEstimadoMin: Int,
    val opciones: List<String>,
    val preguntas: List<Pregunta>
)
