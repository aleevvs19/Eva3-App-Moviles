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
import cl.duoc.evaluacion2.remote.ContenidoDto
import cl.duoc.evaluacion2.remote.ContenidoRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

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

    var enviando by mutableStateOf(false)
        private set

    var mensaje by mutableStateOf("")
        private set

    fun cargar() {
        viewModelScope.launch {
            try {
                materiales = ApiClient.api.contenidos()
                    .filter { it.autorPerfil == "docente" }
                    .sortedByDescending { it.id }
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
            datos.tituloActividad.isBlank() ||
            datos.pregunta.isBlank()
        ) {
            mensaje = "Completa todos los campos obligatorios"
            return
        }

        val hayAlternativas = !datos.opcionA.isNullOrBlank() ||
                !datos.opcionB.isNullOrBlank() ||
                !datos.opcionC.isNullOrBlank() ||
                !datos.respuestaCorrecta.isNullOrBlank()

        if (hayAlternativas &&
            (datos.opcionA.isNullOrBlank() ||
                    datos.opcionB.isNullOrBlank() ||
                    datos.opcionC.isNullOrBlank() ||
                    datos.respuestaCorrecta.isNullOrBlank())
        ) {
            mensaje = "Completa las tres alternativas y marca la correcta"
            return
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
                        pregunta = datos.pregunta.trim()
                    )
                )

                var aviso = "Material enviado a revisión de UTP"

                if (archivo != null) {
                    try {
                        val parte = withContext(Dispatchers.IO) {
                            construirParte(resolver, archivo)
                        }
                        ApiClient.api.subirArchivo(creado.id, parte)
                    } catch (e: Exception) {
                        aviso = "Material enviado, pero el archivo no se pudo subir: " +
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