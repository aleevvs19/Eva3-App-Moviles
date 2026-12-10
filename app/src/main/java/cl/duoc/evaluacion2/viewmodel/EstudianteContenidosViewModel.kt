package cl.duoc.evaluacion2.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.evaluacion2.local.AppDatabase
import cl.duoc.evaluacion2.local.ContenidoLocal
import cl.duoc.evaluacion2.local.PreguntaLocal
import cl.duoc.evaluacion2.local.listaPreguntas
import cl.duoc.evaluacion2.local.mapaResultados
import cl.duoc.evaluacion2.local.serializarPreguntas
import cl.duoc.evaluacion2.remote.ApiClient
import cl.duoc.evaluacion2.remote.ContenidoDto
import cl.duoc.evaluacion2.remote.RespuestaRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.io.IOException

data class ResultadoRespuesta(
    val contenidoId: Long,
    val preguntaId: Long,
    val correcta: Boolean,
    val letraCorrecta: String,
    val explicacion: String
)

class EstudianteContenidosViewModel(
    contexto: Context
) : ViewModel() {

    private val dao = AppDatabase
        .obtenerBaseDatos(contexto)
        .contenidoLocalDao()

    private val carpeta = File(contexto.filesDir, "recursos")

    var contenidos by mutableStateOf<List<ContenidoLocal>>(emptyList())
        private set

    var cargando by mutableStateOf(false)
        private set

    var sinConexion by mutableStateOf(false)
        private set

    var mensaje by mutableStateOf("")
        private set

    var descargandoId by mutableStateOf<Long?>(null)
        private set

    var ultimoResultado by mutableStateOf<ResultadoRespuesta?>(null)
        private set

    // ---------- Carga: servidor si hay conexión, Room si no ----------

    fun cargar() {
        viewModelScope.launch {
            cargando = true
            try {
                val remotos = ApiClient.api.contenidos()
                sincronizar(remotos)
                sinConexion = false
                mensaje = ""
            } catch (e: IOException) {
                sinConexion = true
                mensaje = "Sin conexión: se muestra lo guardado en el teléfono"
            } catch (e: HttpException) {
                mensaje = "Error del servidor (${e.code()})"
            } catch (e: Exception) {
                mensaje = "No se pudo cargar el contenido"
            } finally {
                contenidos = dao.todos()
                cargando = false
            }
        }
    }

    private suspend fun sincronizar(remotos: List<ContenidoDto>) {
        val locales = dao.todos().associateBy { it.id }
        val idsRemotos = remotos.map { it.id }.toSet()

        // Lecciones que ya no están publicadas
        locales.values.filter { it.id !in idsRemotos }.forEach {
            borrarArchivo(it.rutaLocal)
            dao.borrar(it.id)
        }

        remotos.forEach { r ->
            val previo = locales[r.id]
            var ruta = previo?.rutaLocal

            // Si cambió el archivo en el servidor, se descarta la copia vieja
            if (previo != null && previo.archivoVersion != r.archivoRuta) {
                borrarArchivo(ruta)
                ruta = null
            }

            val preguntas = (r.preguntas ?: emptyList()).mapNotNull { p ->
                val id = p.id ?: return@mapNotNull null
                PreguntaLocal(id, p.texto, p.opcionA, p.opcionB, p.opcionC)
            }

            val resultados = previo?.resultados ?: ""
            val respondidas = ContenidoLocal(
                id = r.id,
                asignaturaId = r.asignaturaId,
                unidad = r.unidad,
                descripcionOA = r.descripcionOA,
                explicacion = r.explicacion,
                tituloActividad = r.tituloActividad,
                archivoNombre = r.archivoNombre,
                archivoTipo = r.archivoTipo,
                archivoVersion = r.archivoRuta,
                rutaLocal = ruta,
                preguntasJson = serializarPreguntas(preguntas),
                resultados = resultados,
                completado = false
            ).mapaResultados()

            val completado = if (preguntas.isEmpty()) {
                previo?.completado ?: false
            } else {
                preguntas.all { it.id in respondidas }
            }

            dao.guardar(
                ContenidoLocal(
                    id = r.id,
                    asignaturaId = r.asignaturaId,
                    unidad = r.unidad,
                    descripcionOA = r.descripcionOA,
                    explicacion = r.explicacion,
                    tituloActividad = r.tituloActividad,
                    archivoNombre = r.archivoNombre,
                    archivoTipo = r.archivoTipo,
                    archivoVersion = r.archivoRuta,
                    rutaLocal = ruta,
                    preguntasJson = serializarPreguntas(preguntas),
                    resultados = resultados,
                    completado = completado
                )
            )
        }
    }

    private suspend fun borrarArchivo(ruta: String?) {
        if (ruta != null) {
            withContext(Dispatchers.IO) { File(ruta).delete() }
        }
    }

    // ---------- Descarga offline ----------

    fun descargarRecurso(c: ContenidoLocal) {
        if (descargandoId != null) return

        viewModelScope.launch {
            descargandoId = c.id
            try {
                val cuerpo = ApiClient.api.descargarArchivo(c.id)

                val destino = withContext(Dispatchers.IO) {
                    carpeta.mkdirs()
                    val extension = c.archivoNombre
                        ?.substringAfterLast('.', "")
                        ?.takeIf { it.length in 1..5 } ?: "bin"
                    val archivo = File(carpeta, "recurso_${c.id}.$extension")

                    cuerpo.byteStream().use { entrada ->
                        archivo.outputStream().use { salida ->
                            entrada.copyTo(salida)
                        }
                    }
                    archivo
                }

                dao.guardar(c.copy(rutaLocal = destino.absolutePath))
                mensaje = "Recurso guardado: ya puedes verlo sin conexión"

            } catch (e: IOException) {
                mensaje = "No se pudo descargar: sin conexión"
            } catch (e: HttpException) {
                mensaje = "No se pudo descargar (${e.code()})"
            } catch (e: Exception) {
                mensaje = "No se pudo descargar el recurso"
            } finally {
                descargandoId = null
                contenidos = dao.todos()
            }
        }
    }

    // ---------- Evaluación: la corrige el servidor, pregunta por pregunta ----------

    fun responder(c: ContenidoLocal, pregunta: PreguntaLocal, opcion: String) {
        viewModelScope.launch {
            try {
                val r = ApiClient.api.responder(
                    c.id,
                    RespuestaRequest(opcion, pregunta.id)
                )

                val actuales = c.mapaResultados().toMutableMap()
                actuales[pregunta.id] = r.correcta

                val texto = actuales.entries.joinToString(",") {
                    "${it.key}:${if (it.value) 1 else 0}"
                }
                val completo = c.listaPreguntas().all { it.id in actuales }

                dao.guardar(c.copy(resultados = texto, completado = completo))

                ultimoResultado = ResultadoRespuesta(
                    contenidoId = c.id,
                    preguntaId = pregunta.id,
                    correcta = r.correcta,
                    letraCorrecta = r.respuestaCorrecta,
                    explicacion = r.explicacion ?: ""
                )
                mensaje = ""

            } catch (e: IOException) {
                mensaje = "Necesitas conexión para responder la evaluación"
            } catch (e: HttpException) {
                mensaje = "No se pudo corregir (${e.code()})"
            } catch (e: Exception) {
                mensaje = "No se pudo corregir la respuesta"
            } finally {
                contenidos = dao.todos()
            }
        }
    }

    fun marcarRevisado(c: ContenidoLocal) {
        viewModelScope.launch {
            dao.guardar(c.copy(completado = true))
            contenidos = dao.todos()
        }
    }

    fun reiniciarLeccion(c: ContenidoLocal) {
        viewModelScope.launch {
            dao.guardar(c.copy(resultados = "", completado = false))
            ultimoResultado = null
            contenidos = dao.todos()
        }
    }

    fun limpiarAvisos() {
        ultimoResultado = null
        mensaje = ""
    }
}

class EstudianteContenidosViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(
                EstudianteContenidosViewModel::class.java
            )
        ) {
            throw IllegalArgumentException("ViewModel desconocido")
        }
        return EstudianteContenidosViewModel(context) as T
    }
}