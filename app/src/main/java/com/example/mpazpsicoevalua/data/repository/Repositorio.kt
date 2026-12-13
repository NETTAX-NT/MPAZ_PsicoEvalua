package com.example.mpazpsicoevalua.data.repository

import com.example.mpazpsicoevalua.data.model.*
import com.example.mpazpsicoevalua.data.remote.ApiClient
import com.example.mpazpsicoevalua.data.remote.decimalONull
import com.example.mpazpsicoevalua.data.remote.enteroONull
import com.example.mpazpsicoevalua.data.remote.enteros
import com.example.mpazpsicoevalua.data.remote.largoONull
import com.example.mpazpsicoevalua.data.remote.objetos
import com.example.mpazpsicoevalua.data.remote.textoONull
import com.example.mpazpsicoevalua.data.remote.textos
import org.json.JSONArray
import org.json.JSONObject

/** Todas las operaciones pasan por la API, que es la única que habla con MySQL. */
class Repositorio {

    // ---------- Sesión ----------

    /** Devuelve el perfil del psicólogo y deja el token listo para las siguientes llamadas. */
    suspend fun loginPsicologo(usuario: String, password: String): Perfil {
        val cuerpo = JSONObject().put("usuario", usuario.trim()).put("password", password)
        val r = JSONObject(ApiClient.crear("/api/auth/psicologo/login", cuerpo))
        ApiClient.token = r.getString("token")
        return perfil()
    }

    suspend fun ingresarAlumno(codigo: String): IngresoAlumno {
        val cuerpo = JSONObject().put("codigo", codigo.trim())
        val r = JSONObject(ApiClient.crear("/api/auth/alumno/ingresar", cuerpo))
        ApiClient.token = r.getString("token")
        return IngresoAlumno(
            aplicacionId = r.getInt("aplicacionId"),
            nombreCompleto = r.getJSONObject("alumno").getString("nombreCompleto")
        )
    }

    // ---------- Perfil ----------

    suspend fun perfil(): Perfil = leerPerfil(JSONObject(ApiClient.obtener("/api/perfil")))

    suspend fun guardarPerfil(nombreCompleto: String, email: String, telefono: String, especialidad: String): Perfil {
        val cuerpo = JSONObject()
            .put("nombreCompleto", nombreCompleto)
            .put("email", email)
            .put("telefono", telefono)
            .put("especialidad", especialidad)
        return leerPerfil(JSONObject(ApiClient.actualizar("/api/perfil", cuerpo)))
    }

    suspend fun cambiarPassword(actual: String, nueva: String) {
        ApiClient.actualizar("/api/perfil/password", JSONObject().put("actual", actual).put("nueva", nueva))
    }

    // ---------- Alumnos ----------

    suspend fun alumnos(): List<Alumno> =
        JSONArray(ApiClient.obtener("/api/alumnos")).objetos().map { leerAlumno(it) }

    suspend fun crearAlumno(nombreUsuario: String, nombreCompleto: String, curso: String, fechaNacimiento: String) {
        val cuerpo = JSONObject()
            .put("nombreUsuario", nombreUsuario)
            .put("nombreCompleto", nombreCompleto)
            .put("curso", curso)
            .put("fechaNacimiento", fechaNacimiento)
        ApiClient.crear("/api/alumnos", cuerpo)
    }

    suspend fun modificarAlumno(id: Int, nombreCompleto: String, curso: String, fechaNacimiento: String, activo: Boolean) {
        val cuerpo = JSONObject()
            .put("nombreCompleto", nombreCompleto)
            .put("curso", curso)
            .put("fechaNacimiento", fechaNacimiento)
            .put("activo", activo)
        ApiClient.actualizar("/api/alumnos/$id", cuerpo)
    }

    // ---------- Materiales (instrumentos) ----------

    suspend fun instrumentos(): List<InstrumentoResumen> =
        JSONArray(ApiClient.obtener("/api/instrumentos")).objetos().map {
            InstrumentoResumen(
                id = it.getInt("id"),
                nombre = it.getString("nombre"),
                tipo = TipoInstrumento.valueOf(it.getString("tipo")),
                descripcion = it.getString("descripcion"),
                rangoEdad = it.getString("rangoEdad"),
                tiempoEstimadoMin = it.getInt("tiempoEstimadoMin"),
                estado = EstadoInstrumento.valueOf(it.getString("estado")),
                esPropio = it.getBoolean("esPropio"),
                autor = it.getString("autor"),
                nPreguntas = it.getInt("nPreguntas"),
                nAplicaciones = it.getInt("nAplicaciones")
            )
        }

    suspend fun instrumento(id: Int): InstrumentoDetalle {
        val o = JSONObject(ApiClient.obtener("/api/instrumentos/$id"))
        return InstrumentoDetalle(
            id = o.getInt("id"),
            nombre = o.getString("nombre"),
            tipo = TipoInstrumento.valueOf(o.getString("tipo")),
            descripcion = o.getString("descripcion"),
            rangoEdad = o.getString("rangoEdad"),
            instrucciones = o.getString("instrucciones"),
            tiempoEstimadoMin = o.getInt("tiempoEstimadoMin"),
            opciones = o.getJSONArray("opciones").textos(),
            permitePuntaje = o.getBoolean("permitePuntaje"),
            estado = EstadoInstrumento.valueOf(o.getString("estado")),
            esPropio = o.getBoolean("esPropio"),
            nAplicaciones = o.getInt("nAplicaciones"),
            preguntas = o.getJSONArray("preguntas").objetos().map { leerPregunta(it) }
        )
    }

    private fun formJson(f: InstrumentoForm): JSONObject = JSONObject()
        .put("nombre", f.nombre)
        .put("tipo", f.tipo.name)
        .put("descripcion", f.descripcion)
        .put("rangoEdad", f.rangoEdad)
        .put("instrucciones", f.instrucciones)
        .put("tiempoEstimadoMin", f.tiempoEstimadoMin)
        .put("opciones", JSONArray(f.opciones))
        .put("permitePuntaje", f.permitePuntaje)
        .put("estado", f.estado.name)

    suspend fun crearInstrumento(form: InstrumentoForm, preguntas: List<String>): Int {
        val cuerpo = formJson(form).put("preguntas", JSONArray(preguntas))
        return JSONObject(ApiClient.crear("/api/instrumentos", cuerpo)).getInt("id")
    }

    suspend fun modificarInstrumento(id: Int, form: InstrumentoForm) {
        ApiClient.actualizar("/api/instrumentos/$id", formJson(form))
    }

    suspend fun eliminarInstrumento(id: Int) {
        ApiClient.eliminar("/api/instrumentos/$id")
    }

    suspend fun duplicarInstrumento(id: Int): Int =
        JSONObject(ApiClient.crear("/api/instrumentos/$id/duplicar")).getInt("id")

    suspend fun agregarPregunta(instrumentoId: Int, texto: String) {
        ApiClient.crear("/api/instrumentos/$instrumentoId/preguntas", JSONObject().put("texto", texto))
    }

    suspend fun modificarPregunta(instrumentoId: Int, preguntaId: Int, texto: String) {
        ApiClient.actualizar("/api/instrumentos/$instrumentoId/preguntas/$preguntaId", JSONObject().put("texto", texto))
    }

    suspend fun eliminarPregunta(instrumentoId: Int, preguntaId: Int) {
        ApiClient.eliminar("/api/instrumentos/$instrumentoId/preguntas/$preguntaId")
    }

    // ---------- Aplicaciones (evaluaciones asignadas) ----------

    suspend fun aplicaciones(): List<AplicacionResumen> =
        JSONArray(ApiClient.obtener("/api/aplicaciones")).objetos().map {
            AplicacionResumen(
                id = it.getInt("id"),
                estado = EstadoAplicacion.valueOf(it.getString("estado")),
                fechaCreacion = it.getLong("fechaCreacion"),
                fechaFin = it.largoONull("fechaFin"),
                instrumentoNombre = it.getString("instrumentoNombre"),
                alumnoUsuario = it.getString("alumnoUsuario"),
                alumnoNombre = it.getString("alumnoNombre"),
                curso = it.getString("curso")
            )
        }

    suspend fun asignarEvaluacion(instrumentoId: Int, alumnoId: Int): CodigoGenerado {
        val cuerpo = JSONObject().put("instrumentoId", instrumentoId).put("alumnoId", alumnoId)
        return leerCodigo(JSONObject(ApiClient.crear("/api/aplicaciones", cuerpo)))
    }

    suspend fun regenerarCodigo(aplicacionId: Int): CodigoGenerado =
        leerCodigo(JSONObject(ApiClient.crear("/api/aplicaciones/$aplicacionId/codigo")))

    suspend fun detalle(aplicacionId: Int, registrar: Boolean): DetalleAplicacion {
        val o = JSONObject(ApiClient.obtener("/api/aplicaciones/$aplicacionId?registrar=$registrar"))
        return DetalleAplicacion(
            id = o.getInt("id"),
            estado = EstadoAplicacion.valueOf(o.getString("estado")),
            instrumentoNombre = o.getString("instrumentoNombre"),
            opciones = o.getJSONArray("opciones").textos(),
            alumnoUsuario = o.getString("alumnoUsuario"),
            alumnoNombre = o.getString("alumnoNombre"),
            curso = o.getString("curso"),
            codigoAcceso = o.textoONull("codigoAcceso"),
            codigoExpiraEn = o.largoONull("codigoExpiraEn"),
            fechaCreacion = o.getLong("fechaCreacion"),
            fechaInicio = o.largoONull("fechaInicio"),
            fechaFin = o.largoONull("fechaFin"),
            puntajePrueba = o.enteroONull("puntajePrueba"),
            observacion = o.textoONull("observacion"),
            respuestas = o.getJSONArray("respuestas").objetos().map {
                RespuestaDetalle(it.getInt("orden"), it.getString("texto"), it.getInt("valor"))
            }
        )
    }

    suspend fun guardarObservacion(aplicacionId: Int, observacion: String) {
        ApiClient.actualizar("/api/aplicaciones/$aplicacionId/observacion", JSONObject().put("observacion", observacion))
    }

    suspend fun auditoria(): List<RegistroAuditoria> =
        JSONArray(ApiClient.obtener("/api/auditoria")).objetos().map {
            RegistroAuditoria(it.getInt("id"), it.getString("accion"), it.getString("detalle"), it.getLong("fecha"))
        }

    // ---------- Resultados y análisis ----------

    suspend fun resultados(): Resultados {
        val o = JSONObject(ApiClient.obtener("/api/resultados"))
        val t = o.getJSONObject("totales")
        return Resultados(
            totales = TotalesResultados(
                pendientes = t.getInt("pendientes"),
                enDesarrollo = t.getInt("enDesarrollo"),
                finalizadas = t.getInt("finalizadas"),
                revisadas = t.getInt("revisadas")
            ),
            instrumentos = o.getJSONArray("instrumentos").objetos().map { i ->
                ResultadoInstrumento(
                    instrumentoId = i.getInt("instrumentoId"),
                    nombre = i.getString("nombre"),
                    opciones = i.getJSONArray("opciones").textos(),
                    nPreguntas = i.getInt("nPreguntas"),
                    permitePuntaje = i.getBoolean("permitePuntaje"),
                    puntajeMax = i.enteroONull("puntajeMax"),
                    finalizadas = i.getInt("finalizadas"),
                    promedio = i.decimalONull("promedio"),
                    minimo = i.enteroONull("minimo"),
                    maximo = i.enteroONull("maximo"),
                    preguntas = i.getJSONArray("preguntas").objetos().map { p ->
                        AnalisisPregunta(
                            orden = p.getInt("orden"),
                            texto = p.getString("texto"),
                            promedio = p.decimalONull("promedio"),
                            distribucion = p.getJSONArray("distribucion").enteros()
                        )
                    },
                    alumnos = i.getJSONArray("alumnos").objetos().map { a ->
                        ResultadoAlumno(
                            aplicacionId = a.getInt("aplicacionId"),
                            alumnoUsuario = a.getString("alumnoUsuario"),
                            alumnoNombre = a.getString("alumnoNombre"),
                            curso = a.getString("curso"),
                            puntaje = a.enteroONull("puntaje"),
                            porcentaje = a.decimalONull("porcentaje"),
                            diferenciaConPromedio = a.decimalONull("diferenciaConPromedio"),
                            fechaFin = a.largoONull("fechaFin")
                        )
                    }
                )
            }
        )
    }

    // ---------- Alumno ----------

    suspend fun sesionAlumno(): SesionAlumno {
        val o = JSONObject(ApiClient.obtener("/api/alumno/sesion"))
        val a = o.getJSONObject("alumno")
        val ap = o.getJSONObject("aplicacion")
        return SesionAlumno(
            alumno = Perfil(
                id = a.getInt("id"),
                rol = "ALUMNO",
                nombreUsuario = a.getString("nombreUsuario"),
                nombreCompleto = a.getString("nombreCompleto"),
                email = null,
                telefono = null,
                especialidad = null,
                curso = a.textoONull("curso"),
                fechaNacimiento = a.textoONull("fechaNacimiento")
            ),
            aplicacion = AplicacionAsignada(
                id = ap.getInt("id"),
                estado = EstadoAplicacion.valueOf(ap.getString("estado")),
                instrumentoNombre = ap.getString("instrumentoNombre"),
                instrucciones = ap.getString("instrucciones"),
                tiempoEstimadoMin = ap.getInt("tiempoEstimadoMin"),
                nPreguntas = ap.getInt("nPreguntas")
            )
        )
    }

    suspend fun cargarPrueba(): PruebaCargada {
        val o = JSONObject(ApiClient.obtener("/api/alumno/prueba"))
        return PruebaCargada(
            aplicacionId = o.getInt("aplicacionId"),
            instrumentoNombre = o.getString("instrumentoNombre"),
            instrucciones = o.getString("instrucciones"),
            tiempoEstimadoMin = o.getInt("tiempoEstimadoMin"),
            opciones = o.getJSONArray("opciones").textos(),
            preguntas = o.getJSONArray("preguntas").objetos().map { leerPregunta(it) }
        )
    }

    /** Registra todas las respuestas del alumno en la base de datos y finaliza la actividad. */
    suspend fun enviarRespuestas(respuestas: Map<Int, Int>) {
        val lista = JSONArray()
        respuestas.forEach { (preguntaId, valor) ->
            lista.put(JSONObject().put("preguntaId", preguntaId).put("valor", valor))
        }
        ApiClient.crear("/api/alumno/respuestas", JSONObject().put("respuestas", lista))
    }

    // ---------- Conversión JSON -> modelos ----------

    private fun leerPerfil(o: JSONObject) = Perfil(
        id = o.getInt("id"),
        rol = o.getString("rol"),
        nombreUsuario = o.getString("nombreUsuario"),
        nombreCompleto = o.getString("nombreCompleto"),
        email = o.textoONull("email"),
        telefono = o.textoONull("telefono"),
        especialidad = o.textoONull("especialidad"),
        curso = o.textoONull("curso"),
        fechaNacimiento = o.textoONull("fechaNacimiento")
    )

    private fun leerAlumno(o: JSONObject) = Alumno(
        id = o.getInt("id"),
        nombreUsuario = o.getString("nombreUsuario"),
        nombreCompleto = o.getString("nombreCompleto"),
        curso = o.textoONull("curso") ?: "",
        fechaNacimiento = o.textoONull("fechaNacimiento"),
        activo = o.getBoolean("activo")
    )

    private fun leerPregunta(o: JSONObject) = Pregunta(o.getInt("id"), o.getInt("orden"), o.getString("texto"))

    private fun leerCodigo(o: JSONObject) = CodigoGenerado(o.getInt("id"), o.getString("codigo"), o.getLong("expiraEn"))
}
