package cl.duoc.evaluacion2.screens

import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.duoc.evaluacion2.local.ContenidoLocal
import cl.duoc.evaluacion2.local.PreguntaLocal
import cl.duoc.evaluacion2.local.listaPreguntas
import cl.duoc.evaluacion2.local.mapaResultados
import cl.duoc.evaluacion2.viewmodel.EstudianteContenidosViewModel
import cl.duoc.evaluacion2.viewmodel.ResultadoRespuesta
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val NOMBRES_ASIGNATURA = listOf(
    "lenguaje" to "📖 Lenguaje y Comunicación",
    "matematica" to "🔢 Matemática",
    "ciencias" to "🌱 Ciencias Naturales",
    "historia" to "🌎 Historia, Geografía y Cs. Sociales"
)

@Composable
fun EstudianteContenidosScreen(
    viewModel: EstudianteContenidosViewModel,
    onVolver: () -> Unit
) {

    var seleccionadoId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) { viewModel.cargar() }

    val seleccionado = viewModel.contenidos
        .firstOrNull { it.id == seleccionadoId }

    if (seleccionado != null) {
        LeccionPasoAPaso(
            c = seleccionado,
            viewModel = viewModel,
            onCerrar = {
                seleccionadoId = null
                viewModel.limpiarAvisos()
            }
        )
    } else {
        ListaContenidos(
            viewModel = viewModel,
            onAbrir = { seleccionadoId = it },
            onVolver = onVolver
        )
    }
}

// ---------------------------------------------------------------
// LISTA DE LECCIONES CON BARRA DE AVANCE
// ---------------------------------------------------------------

@Composable
private fun ListaContenidos(
    viewModel: EstudianteContenidosViewModel,
    onAbrir: (Long) -> Unit,
    onVolver: () -> Unit
) {

    val contenidos = viewModel.contenidos
    val total = contenidos.size
    val hechos = contenidos.count { it.completado }
    val fraccion = if (total == 0) 0f else hechos.toFloat() / total

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Text(
            text = "📚 Mis lecciones",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(Modifier.height(12.dp))

        if (viewModel.sinConexion) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📴 Sin conexión. Estás viendo lo que " +
                            "guardaste en el teléfono.",
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        Text(
            text = "Mi avance: $hechos de $total lecciones " +
                    "(${(fraccion * 100).toInt()}%)",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { fraccion },
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        )

        Spacer(Modifier.height(20.dp))

        if (viewModel.cargando) {
            Text("Cargando...")
        } else if (contenidos.isEmpty()) {
            Text("Todavía no hay lecciones publicadas.")
        }

        if (viewModel.mensaje.isNotEmpty() && !viewModel.sinConexion) {
            Text(viewModel.mensaje)
            Spacer(Modifier.height(8.dp))
        }

        NOMBRES_ASIGNATURA.forEach { (id, nombre) ->

            val lista = contenidos.filter { it.asignaturaId == id }

            if (lista.isNotEmpty()) {

                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                lista.forEach { c ->

                    val preguntas = c.listaPreguntas()
                    val respondidas = c.mapaResultados().keys
                        .count { clave -> preguntas.any { it.id == clave } }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onAbrir(c.id) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {

                            Text(
                                text = c.tituloActividad,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("Unidad: ${c.unidad}")

                            Text(
                                if (c.completado) "✅ Completada"
                                else "⬜ Pendiente"
                            )

                            if (preguntas.isNotEmpty()) {
                                Text("📝 $respondidas de ${preguntas.size} preguntas")
                            }

                            if (c.archivoTipo != null) {
                                Text(
                                    if (c.rutaLocal != null)
                                        "📥 Guardada sin conexión"
                                    else "☁️ Recurso por descargar"
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = { viewModel.cargar() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("🔄 Actualizar")
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onVolver,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver al menú")
        }

        Spacer(Modifier.height(16.dp))
    }
}

// ---------------------------------------------------------------
// LECCION PASO A PASO: APRENDE -> PREGUNTAS -> RESULTADO
// ---------------------------------------------------------------

@Composable
private fun LeccionPasoAPaso(
    c: ContenidoLocal,
    viewModel: EstudianteContenidosViewModel,
    onCerrar: () -> Unit
) {

    val preguntas = remember(c.preguntasJson) { c.listaPreguntas() }
    val resultados = c.mapaResultados()
    val n = preguntas.size

    var paso by remember(c.id) { mutableStateOf(0) }

    BackHandler {
        if (paso > 0) paso -= 1 else onCerrar()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Text(
            text = c.tituloActividad,
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(8.dp))

        val fraccion = if (n == 0) 0f else paso.toFloat() / (n + 1)

        LinearProgressIndicator(
            progress = { fraccion },
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = when {
                paso == 0 -> "Paso 1: Aprende"
                paso <= n -> "Pregunta $paso de $n"
                else -> "¡Resultado!"
            },
            style = MaterialTheme.typography.labelLarge
        )

        Spacer(Modifier.height(16.dp))

        when {
            paso == 0 -> PasoAprende(
                c = c,
                hayPreguntas = n > 0,
                viewModel = viewModel,
                onComenzar = { paso = 1 }
            )

            paso <= n -> {
                val pregunta = preguntas[paso - 1]
                PasoPregunta(
                    c = c,
                    pregunta = pregunta,
                    numero = paso,
                    total = n,
                    previo = resultados[pregunta.id],
                    fresco = viewModel.ultimoResultado?.takeIf {
                        it.contenidoId == c.id && it.preguntaId == pregunta.id
                    },
                    viewModel = viewModel,
                    onSiguiente = { paso += 1 }
                )
            }

            else -> PasoResultado(
                c = c,
                preguntas = preguntas,
                resultados = resultados,
                viewModel = viewModel,
                onRepetir = {
                    viewModel.reiniciarLeccion(c)
                    paso = 0
                },
                onCerrar = onCerrar
            )
        }

        if (viewModel.mensaje.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(viewModel.mensaje)
        }

        Spacer(Modifier.height(24.dp))

        OutlinedButton(
            onClick = {
                if (paso > 0) paso -= 1 else onCerrar()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (paso > 0) "◀ Atrás" else "Volver a la lista")
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PasoAprende(
    c: ContenidoLocal,
    hayPreguntas: Boolean,
    viewModel: EstudianteContenidosViewModel,
    onComenzar: () -> Unit
) {

    Text("Unidad: ${c.unidad}")

    Spacer(Modifier.height(12.dp))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🎯 Hoy aprenderemos",
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = c.descripcionOA,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }

    Spacer(Modifier.height(16.dp))

    Text(
        text = c.explicacion,
        style = MaterialTheme.typography.titleMedium
    )

    Spacer(Modifier.height(12.dp))

    BotonEscuchar(c.explicacion)

    RecursoContenido(c, viewModel)

    Spacer(Modifier.height(24.dp))

    if (hayPreguntas) {
        Button(
            onClick = onComenzar,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Text(
                text = "Comenzar las preguntas ▶",
                style = MaterialTheme.typography.titleMedium
            )
        }
    } else {
        Button(
            onClick = { viewModel.marcarRevisado(c) },
            enabled = !c.completado,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Text(
                if (c.completado) "✅ Lección revisada"
                else "Ya la revisé"
            )
        }
    }
}

@Composable
private fun PasoPregunta(
    c: ContenidoLocal,
    pregunta: PreguntaLocal,
    numero: Int,
    total: Int,
    previo: Boolean?,
    fresco: ResultadoRespuesta?,
    viewModel: EstudianteContenidosViewModel,
    onSiguiente: () -> Unit
) {

    var elegida by remember(pregunta.id) { mutableStateOf("") }

    val respondida = previo != null || fresco != null
    val acerto = fresco?.correcta ?: previo ?: false

    Text(
        text = pregunta.texto,
        style = MaterialTheme.typography.headlineSmall
    )

    Spacer(Modifier.height(8.dp))

    BotonEscuchar(
        "${pregunta.texto}. A, ${pregunta.opcionA}. " +
                "B, ${pregunta.opcionB}. C, ${pregunta.opcionC}."
    )

    Spacer(Modifier.height(16.dp))

    listOf(
        "A" to pregunta.opcionA,
        "B" to pregunta.opcionB,
        "C" to pregunta.opcionC
    ).forEach { (letra, texto) ->

        val seleccionada = elegida == letra

        if (seleccionada) {
            Button(
                onClick = { elegida = letra },
                enabled = !respondida,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(
                    text = "$letra)  $texto",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            OutlinedButton(
                onClick = { elegida = letra },
                enabled = !respondida,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(
                    text = "$letra)  $texto",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }

    Spacer(Modifier.height(8.dp))

    if (!respondida) {

        Button(
            onClick = { viewModel.responder(c, pregunta, elegida) },
            enabled = elegida.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Text(
                text = "Responder",
                style = MaterialTheme.typography.titleMedium
            )
        }

    } else {

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (acerto)
                    MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.errorContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {

                Text(
                    text = if (acerto) "✅ ¡Muy bien!"
                    else "❌ Casi. La respuesta correcta era " +
                            (fresco?.letraCorrecta ?: ""),
                    style = MaterialTheme.typography.titleMedium
                )

                if (fresco != null && fresco.explicacion.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("💡 ${fresco.explicacion}")
                } else if (fresco == null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Ya respondiste esta pregunta antes.")
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onSiguiente,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Text(
                text = if (numero == total) "Ver mi resultado ⭐"
                else "Siguiente ▶",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun PasoResultado(
    c: ContenidoLocal,
    preguntas: List<PreguntaLocal>,
    resultados: Map<Long, Boolean>,
    viewModel: EstudianteContenidosViewModel,
    onRepetir: () -> Unit,
    onCerrar: () -> Unit
) {

    val n = preguntas.size
    val aciertos = preguntas.count { resultados[it.id] == true }
    val estrellas = if (n == 0) 0 else (3f * aciertos / n).roundToInt()

    Text(
        text = "⭐".repeat(estrellas) + "☆".repeat(3 - estrellas),
        style = MaterialTheme.typography.displaySmall
    )

    Spacer(Modifier.height(8.dp))

    Text(
        text = "Acertaste $aciertos de $n",
        style = MaterialTheme.typography.headlineSmall
    )

    Text(
        text = if (aciertos == n) "¡Excelente trabajo!"
        else "¡Buen intento! Puedes practicar otra vez.",
        style = MaterialTheme.typography.titleMedium
    )

    Spacer(Modifier.height(16.dp))

    preguntas.forEach { p ->
        val estado = resultados[p.id]
        Text(
            text = when (estado) {
                true -> "✅ ${p.texto}"
                false -> "❌ ${p.texto}"
                null -> "⬜ ${p.texto}"
            },
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(6.dp))
    }

    Spacer(Modifier.height(20.dp))

    Button(
        onClick = onRepetir,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text("🔄 Hacer la lección otra vez")
    }

    Spacer(Modifier.height(8.dp))

    OutlinedButton(
        onClick = onCerrar,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text("Volver a mis lecciones")
    }
}

// ---------------------------------------------------------------
// RECURSO (IMAGEN O AUDIO) CON DESCARGA OFFLINE
// ---------------------------------------------------------------

@Composable
private fun RecursoContenido(
    c: ContenidoLocal,
    viewModel: EstudianteContenidosViewModel
) {

    if (c.archivoTipo == null) return

    val archivoLocal = c.rutaLocal?.takeIf { File(it).exists() }

    Spacer(Modifier.height(16.dp))

    if (archivoLocal != null) {

        if (c.archivoTipo.startsWith("image/")) {
            val imagen = remember(archivoLocal) {
                BitmapFactory.decodeFile(archivoLocal)?.asImageBitmap()
            }
            if (imagen != null) {
                Image(
                    bitmap = imagen,
                    contentDescription = "Imagen de la lección",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                )
            }
        } else if (c.archivoTipo.startsWith("audio/")) {
            ReproductorAudio(archivoLocal)
        }

        Spacer(Modifier.height(4.dp))
        Text("📥 Disponible sin conexión")

    } else {

        Button(
            onClick = { viewModel.descargarRecurso(c) },
            enabled = viewModel.descargandoId == null,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                if (viewModel.descargandoId == c.id) "Descargando..."
                else "⬇️ Descargar recurso"
            )
        }
    }
}

@Composable
private fun ReproductorAudio(ruta: String) {

    val reproductor = remember(ruta) { MediaPlayer() }
    var sonando by remember(ruta) { mutableStateOf(false) }

    DisposableEffect(reproductor) {
        onDispose { reproductor.release() }
    }

    Button(
        onClick = {
            try {
                if (sonando) {
                    reproductor.stop()
                    reproductor.reset()
                    sonando = false
                } else {
                    reproductor.reset()
                    reproductor.setDataSource(ruta)
                    reproductor.prepare()
                    reproductor.setOnCompletionListener { sonando = false }
                    reproductor.start()
                    sonando = true
                }
            } catch (e: Exception) {
                sonando = false
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text(if (sonando) "⏹ Detener" else "▶ Escuchar audio")
    }
}

// Lee el texto en voz alta con la voz de Android (no usa micrófono)
@Composable
private fun BotonEscuchar(texto: String) {

    val context = LocalContext.current
    var listo by remember { mutableStateOf(false) }

    val tts = remember {
        var instancia: TextToSpeech? = null
        instancia = TextToSpeech(context) { estado ->
            if (estado == TextToSpeech.SUCCESS) {
                instancia?.language = Locale.forLanguageTag("es-CL")
                listo = true
            }
        }
        instancia
    }

    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    OutlinedButton(
        onClick = {
            tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "leccion")
        },
        enabled = listo,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text("🔊 Escuchar en voz alta")
    }
}