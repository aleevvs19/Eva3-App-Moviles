package cl.duoc.evaluacion2.screens

import android.graphics.BitmapFactory
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cl.duoc.evaluacion2.local.ContenidoLocal
import cl.duoc.evaluacion2.viewmodel.EstudianteContenidosViewModel
import java.io.File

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

    BackHandler(enabled = seleccionado != null) {
        seleccionadoId = null
        viewModel.limpiarAvisos()
    }

    if (seleccionado != null) {
        DetalleContenido(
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
            text = "📚 Mis contenidos",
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

        // BARRA DE AVANCE
        Text(
            text = "Mi avance: $hechos de $total " +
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
            Text("Todavía no hay contenidos publicados.")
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
                                if (c.completado) "✅ Completado"
                                else "⬜ Pendiente"
                            )

                            if (c.archivoTipo != null) {
                                Text(
                                    if (c.rutaLocal != null)
                                        "📥 Guardado sin conexión"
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

@Composable
private fun DetalleContenido(
    c: ContenidoLocal,
    viewModel: EstudianteContenidosViewModel,
    onCerrar: () -> Unit
) {

    var elegida by remember(c.id) { mutableStateOf("") }

    val resultado = viewModel.ultimoResultado
        ?.takeIf { it.contenidoId == c.id }

    val hayEvaluacion = !c.opcionA.isNullOrBlank()
    val archivoLocal = c.rutaLocal?.takeIf { File(it).exists() }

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

        Spacer(Modifier.height(4.dp))

        Text("Unidad: ${c.unidad}")

        Spacer(Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Objetivo",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(c.descripcionOA)
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = c.explicacion,
            style = MaterialTheme.typography.bodyLarge
        )

        // ---------- RECURSO (imagen o audio) ----------
        if (c.archivoTipo != null) {

            Spacer(Modifier.height(20.dp))

            if (archivoLocal != null) {

                if (c.archivoTipo.startsWith("image/")) {
                    val imagen = remember(archivoLocal) {
                        BitmapFactory.decodeFile(archivoLocal)
                            ?.asImageBitmap()
                    }
                    if (imagen != null) {
                        Image(
                            bitmap = imagen,
                            contentDescription = "Imagen del contenido",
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
                        if (viewModel.descargandoId == c.id)
                            "Descargando..."
                        else "⬇️ Descargar recurso"
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))

        // ---------- EVALUACION ----------
        Text(
            text = c.pregunta,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        if (hayEvaluacion) {

            listOf(
                "A" to c.opcionA,
                "B" to c.opcionB,
                "C" to c.opcionC
            ).forEach { (letra, texto) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { elegida = letra }
                        .padding(vertical = 4.dp)
                ) {
                    RadioButton(
                        selected = elegida == letra,
                        onClick = { elegida = letra }
                    )
                    Text(
                        text = "$letra) ${texto ?: ""}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { viewModel.responder(c, elegida) },
                enabled = elegida.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Responder")
            }

            Spacer(Modifier.height(12.dp))

            if (resultado != null) {
                if (resultado.correcta) {
                    Text(
                        text = "✅ ¡Muy bien! Respuesta correcta.",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Text(
                        text = "❌ No es correcta. La respuesta era " +
                                "${resultado.letraCorrecta}.",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else if (c.completado) {
                Text(
                    if (c.acerto == true) "✅ Ya respondiste bien este desafío"
                    else "Ya respondiste este desafío"
                )
            }

        } else {

            Button(
                onClick = { viewModel.marcarRevisado(c) },
                enabled = !c.completado,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    if (c.completado) "✅ Revisado"
                    else "Ya lo revisé"
                )
            }
        }

        if (viewModel.mensaje.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(viewModel.mensaje)
        }

        Spacer(Modifier.height(24.dp))

        OutlinedButton(
            onClick = onCerrar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver a la lista")
        }

        Spacer(Modifier.height(16.dp))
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
        Text(if (sonando) "⏹ Detener" else "▶ Escuchar")
    }
}