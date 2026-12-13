package com.example.mpazpsicoevalua.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ApiException(val codigo: Int, mensaje: String) : Exception(mensaje)

/**
 * Cliente HTTP mínimo hacia la API REST. La app NUNCA se conecta directo a MySQL:
 * las credenciales de la base de datos viven solo en el servidor.
 */
object ApiClient {

    /** Token de la sesión actual (psicólogo o alumno). */
    @Volatile
    var token: String? = null

    /** Se invoca cuando el servidor rechaza el token (sesión vencida o usuario desactivado). */
    @Volatile
    var alExpirarSesion: (() -> Unit)? = null

    suspend fun obtener(ruta: String): String = llamar("GET", ruta, null)
    suspend fun crear(ruta: String, cuerpo: JSONObject? = null): String = llamar("POST", ruta, cuerpo ?: JSONObject())
    suspend fun actualizar(ruta: String, cuerpo: JSONObject): String = llamar("PUT", ruta, cuerpo)
    suspend fun eliminar(ruta: String): String = llamar("DELETE", ruta, null)

    private suspend fun llamar(metodo: String, ruta: String, cuerpo: JSONObject?): String =
        withContext(Dispatchers.IO) {
            val conexion = URL(Config.API_BASE_URL + ruta).openConnection() as HttpURLConnection
            try {
                conexion.requestMethod = metodo
                conexion.connectTimeout = 10_000
                conexion.readTimeout = 15_000
                conexion.setRequestProperty("Accept", "application/json")
                token?.let { conexion.setRequestProperty("Authorization", "Bearer $it") }

                if (cuerpo != null) {
                    conexion.doOutput = true
                    conexion.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    conexion.outputStream.use { it.write(cuerpo.toString().toByteArray(Charsets.UTF_8)) }
                }

                val codigo = conexion.responseCode
                val flujo = if (codigo in 200..299) conexion.inputStream else conexion.errorStream
                val texto = flujo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

                if (codigo !in 200..299) {
                    val mensaje = try {
                        JSONObject(texto).optString("error", "")
                    } catch (e: Exception) {
                        ""
                    }
                    // Token rechazado estando con sesión: se cierra la sesión local
                    if (codigo == 401 && token != null) {
                        token = null
                        alExpirarSesion?.invoke()
                    }
                    throw ApiException(codigo, mensaje.ifBlank { "Error del servidor ($codigo)." })
                }
                texto
            } catch (e: ApiException) {
                throw e
            } catch (e: IOException) {
                throw ApiException(0, "No se pudo conectar con el servidor. Revisa tu conexión a internet.")
            } finally {
                conexion.disconnect()
            }
        }
}

// ---------- Utilidades para leer JSON (distinguen null de "null") ----------

fun JSONObject.textoONull(clave: String): String? = if (isNull(clave)) null else getString(clave)
fun JSONObject.enteroONull(clave: String): Int? = if (isNull(clave)) null else getInt(clave)
fun JSONObject.largoONull(clave: String): Long? = if (isNull(clave)) null else getLong(clave)
fun JSONObject.decimalONull(clave: String): Double? = if (isNull(clave)) null else getDouble(clave)

fun JSONArray.objetos(): List<JSONObject> = List(length()) { getJSONObject(it) }
fun JSONArray.textos(): List<String> = List(length()) { getString(it) }
fun JSONArray.enteros(): List<Int> = List(length()) { getInt(it) }
