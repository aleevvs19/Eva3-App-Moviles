package cl.duoc.evaluacion2.viewmodel

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.evaluacion2.remote.ApiClient
import cl.duoc.evaluacion2.remote.AsignacionDto
import cl.duoc.evaluacion2.remote.AsignacionRequest
import cl.duoc.evaluacion2.remote.ContenidoDto
import cl.duoc.evaluacion2.remote.ContenidoRequest
import cl.duoc.evaluacion2.remote.PreguntaRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val TAMANO_MAXIMO_BYTES = 15 * 1024 * 1024

fun nombreDeArchivo(resolver: ContentResolver, uri: Uri): String {
    resolver.query(uri, null, null, null, null)?.use { cursor ->
        val indice = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (indice >= 0 && cursor.moveToFirst()) {
            return cursor.getString(indice) ?: "archivo"
        }
    }
    return "archivo"
}

class DocenteMaterialViewModel : ViewModel() {

    var materiales by mutableStateOf<List<ContenidoDto>>(emptyList())
        private set

    // Asignaciones ya hechas, por id de contenido
    var asignaciones by mutableStateOf<Map<Long, AsignacionDto>>(emptyMap())
        private set

    var enviando by mutableStateOf(false)
        private set

    var mensaje by mutableStateOf("")
        private set

    fun cargar() {
        viewModelScope.launch {
            try {
                // Las propias del docente y todo lo autorizado o publicado
                // (incluye lo que crea la Jefatura UTP, para poder asignarlo)
                materiales = ApiClient.api.contenidos()
                    .filter {
                        it.autorPerfil == "docente" ||
                                it.estado == "AUTORIZADO" ||
                                it.estado == "PUBLICADO"
                    }
                    .sortedByDescending { it.id }

                asignaciones = ApiClient.api.asignaciones()
                    .associateBy { it.contenidoId }
            } catch (e: Exception) {
                mensaje = textoError(e)
            }
        }
    }

    // Deja la lección disponible para los estudiantes desde hoy
    fun asignar(contenidoId: Long) {
        viewModelScope.launch {
            try {
                // Se usa la hora de Chile, porque el servidor compara con su fecha local
                val formato = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                formato.timeZone = TimeZone.getTimeZone("America/Santiago")
                val hoy = formato.format(Date())

                ApiClient.api.asignar(
                    contenidoId,
                    AsignacionRequest(hoy, 3)
                )

                mensaje = "Lección asignada: los estudiantes la verán cuando esté publicada"
                cargar()
            } catch (e: Exception) {
                mensaje = textoError(e)
            }
        }
    }

    fun enviar(
        resolver: ContentResolver,
        datos: ContenidoRequest,
        archivo: Uri?,
        onListo: () -> Unit
    ) {
        if (enviando) return

        if (datos.unidad.isBlank() ||
            datos.descripcionOA.isBlank() ||
            datos.explicacion.isBlank() ||
            datos.tituloActividad.isBlank()
        ) {
            mensaje = "Completa unidad, objetivo, explicación y título"
            return
        }

        val preguntas = datos.preguntas.orEmpty()

        if (preguntas.isEmpty()) {
            mensaje = "Agrega al menos una pregunta"
            return
        }

        preguntas.forEachIndexed { indice, p ->
            if (p.texto.isBlank() ||
                p.opcionA.isBlank() ||
                p.opcionB.isBlank() ||
                p.opcionC.isBlank() ||
                p.respuestaCorrecta.isBlank()
            ) {
                mensaje = "Completa la pregunta ${indice + 1}: " +
                        "texto, tres alternativas y la correcta"
                return
            }
        }

        val limpias = preguntas.map {
            it.copy(
                texto = it.texto.trim(),
                opcionA = it.opcionA.trim(),
                opcionB = it.opcionB.trim(),
                opcionC = it.opcionC.trim(),
                explicacion = it.explicacion?.trim()?.ifBlank { null }
            )
        }

        viewModelScope.launch {
            enviando = true
            mensaje = ""

            try {
                val creado = ApiClient.api.crearContenido(
                    datos.copy(
                        unidad = datos.unidad.trim(),
                        codigoOA = datos.codigoOA.trim(),
                        descripcionOA = datos.descripcionOA.trim(),
                        explicacion = datos.explicacion.trim(),
                        tituloActividad = datos.tituloActividad.trim(),
                        pregunta = limpias.first().texto,
                        preguntas = limpias
                    )
                )

                var aviso = "Lección enviada a revisión de UTP"

                if (archivo != null) {
                    try {
                        val parte = withContext(Dispatchers.IO) {
                            construirParte(resolver, archivo)
                        }
                        ApiClient.api.subirArchivo(creado.id, parte)
                    } catch (e: Exception) {
                        aviso = "Lección enviada, pero el archivo no se pudo subir: " +
                                textoError(e)
                    }
                }

                mensaje = aviso
                onListo()
                cargar()

            } catch (e: Exception) {
                mensaje = textoError(e)
            } finally {
                enviando = false
            }
        }
    }

    private fun construirParte(
        resolver: ContentResolver,
        uri: Uri
    ): MultipartBody.Part {

        val tipo = resolver.getType(uri) ?: "application/octet-stream"
        val nombre = nombreDeArchivo(resolver, uri)

        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("No se pudo leer el archivo")

        if (bytes.size > TAMANO_MAXIMO_BYTES) {
            throw IOException("El archivo supera los 15 MB")
        }

        val cuerpo = bytes.toRequestBody(tipo.toMediaType())
        return MultipartBody.Part.createFormData("archivo", nombre, cuerpo)
    }

    private fun textoError(e: Exception): String = when (e) {
        is HttpException -> "error del servidor (${e.code()})"
        is IOException -> e.message ?: "sin conexión con el servidor"
        else -> "no se pudo completar la operación"
    }
}