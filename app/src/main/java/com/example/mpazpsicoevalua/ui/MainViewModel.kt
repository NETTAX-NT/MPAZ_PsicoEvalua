package com.example.mpazpsicoevalua.ui

import androidx.lifecycle.ViewModel
import com.example.mpazpsicoevalua.data.model.*
import com.example.mpazpsicoevalua.data.remote.ApiClient
import com.example.mpazpsicoevalua.data.repository.Repositorio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Quién tiene la sesión abierta. Las rutas protegidas se deciden a partir de esto. */
sealed interface Sesion {
    data object Ninguna : Sesion
    data class Psicologo(val perfil: Perfil) : Sesion
    data class Alumno(val nombreCompleto: String, val aplicacionId: Int) : Sesion
}

class MainViewModel : ViewModel() {

    private val repo = Repositorio()

    private val _sesion = MutableStateFlow<Sesion>(Sesion.Ninguna)
    val sesion: StateFlow<Sesion> = _sesion.asStateFlow()

    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    init {
        // Si el servidor rechaza el token (vencido / usuario desactivado) se cierra la sesión local
        ApiClient.alExpirarSesion = {
            _sesion.value = Sesion.Ninguna
            _aviso.value = "Tu sesión venció. Vuelve a ingresar."
        }
    }

    fun consumirAviso() { _aviso.value = null }

    // ----- Sesión -----

    suspend fun loginPsicologo(usuario: String, password: String) {
        val perfil = repo.loginPsicologo(usuario, password)
        _aviso.value = null
        _sesion.value = Sesion.Psicologo(perfil)
    }

    suspend fun ingresarAlumno(codigo: String) {
        val ingreso = repo.ingresarAlumno(codigo)
        _aviso.value = null
        _sesion.value = Sesion.Alumno(ingreso.nombreCompleto, ingreso.aplicacionId)
    }

    fun cerrarSesion() {
        ApiClient.token = null
        _sesion.value = Sesion.Ninguna
    }

    // ----- Perfil -----
    suspend fun guardarPerfil(nombre: String, email: String, telefono: String, especialidad: String) {
        val p = repo.guardarPerfil(nombre, email, telefono, especialidad)
        _sesion.value = Sesion.Psicologo(p)
    }
    suspend fun perfil() = repo.perfil()
    suspend fun cambiarPassword(actual: String, nueva: String) = repo.cambiarPassword(actual, nueva)

    // ----- Alumnos -----
    suspend fun alumnos() = repo.alumnos()
    suspend fun crearAlumno(usuario: String, nombre: String, curso: String, nacimiento: String) =
        repo.crearAlumno(usuario, nombre, curso, nacimiento)
    suspend fun modificarAlumno(id: Int, nombre: String, curso: String, nacimiento: String, activo: Boolean) =
        repo.modificarAlumno(id, nombre, curso, nacimiento, activo)

    // ----- Materiales -----
    suspend fun instrumentos() = repo.instrumentos()
    suspend fun instrumento(id: Int) = repo.instrumento(id)
    suspend fun crearInstrumento(form: InstrumentoForm, preguntas: List<String>) = repo.crearInstrumento(form, preguntas)
    suspend fun modificarInstrumento(id: Int, form: InstrumentoForm) = repo.modificarInstrumento(id, form)
    suspend fun eliminarInstrumento(id: Int) = repo.eliminarInstrumento(id)
    suspend fun duplicarInstrumento(id: Int) = repo.duplicarInstrumento(id)
    suspend fun agregarPregunta(instrumentoId: Int, texto: String) = repo.agregarPregunta(instrumentoId, texto)
    suspend fun modificarPregunta(instrumentoId: Int, preguntaId: Int, texto: String) =
        repo.modificarPregunta(instrumentoId, preguntaId, texto)
    suspend fun eliminarPregunta(instrumentoId: Int, preguntaId: Int) = repo.eliminarPregunta(instrumentoId, preguntaId)

    // ----- Aplicaciones -----
    suspend fun aplicaciones() = repo.aplicaciones()
    suspend fun asignarEvaluacion(instrumentoId: Int, alumnoId: Int) = repo.asignarEvaluacion(instrumentoId, alumnoId)
    suspend fun regenerarCodigo(aplicacionId: Int) = repo.regenerarCodigo(aplicacionId)
    suspend fun detalle(aplicacionId: Int, registrar: Boolean) = repo.detalle(aplicacionId, registrar)
    suspend fun guardarObservacion(aplicacionId: Int, observacion: String) = repo.guardarObservacion(aplicacionId, observacion)
    suspend fun auditoria() = repo.auditoria()
    suspend fun resultados() = repo.resultados()

    // ----- Alumno -----
    suspend fun sesionAlumno() = repo.sesionAlumno()
    suspend fun cargarPrueba() = repo.cargarPrueba()
    suspend fun enviarRespuestas(respuestas: Map<Int, Int>) = repo.enviarRespuestas(respuestas)
}
