package cl.duoc.evaluacion2.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.evaluacion2.remote.ContenidoRequest
import cl.duoc.evaluacion2.remote.PreguntaRequest
import cl.duoc.evaluacion2.viewmodel.DocenteMaterialViewModel
import cl.duoc.evaluacion2.viewmodel.nombreDeArchivo

private val ASIGNATURAS_MATERIAL = listOf(
    "lenguaje" to "Lenguaje y Comunicación",
    "matematica" to "Matemática",
    "ciencias" to "Ciencias Naturales",
    "historia" to "Historia, Geografía y Cs. Sociales"
)

private const val MAX_PREGUNTAS = 10

private fun etiquetaEstado(estado: String): String = when (estado) {
    "BORRADOR" -> "Borrador"
    "EN_REVISION" -> "En revisión de UTP"
    "AUTORIZADO" -> "Autorizado"
    "RECHAZADO" -> "Rechazado"
    "PUBLICADO" -> "Publicado"
    "DESHABILITADO" -> "Deshabilitado"
    else -> estado
}

// Datos de una pregunta mientras el docente la escribe
private class PreguntaForm {
    var texto by mutableStateOf("")
    var opcionA by mutableStateOf("")
    var opcionB by mutableStateOf("")
    var opcionC by mutableStateOf("")
    var correcta by mutableStateOf("")
    var explicacion by mutableStateOf("")
}

@Composable
fun DocenteMaterialScreen(
    onVolver: () -> Unit,
    viewModel: DocenteMaterialViewModel = viewModel()
) {

    val context = LocalContext.current

    var asignatura by remember { mutableStateOf("matematica") }
    var unidad by remember { mutableStateOf("") }
    var codigoOA by remember { mutableStateOf("") }
    var descripcionOA by remember { mutableStateOf("") }
    var explicacion by remember { mutableStateOf("") }
    var tituloActividad by remember { mutableStateOf("") }

    val preguntas = remember { mutableStateListOf(PreguntaForm()) }

    var archivoUri by remember { mutableStateOf<Uri?>(null) }
    var archivoNombre by remember { mutableStateOf("") }

    val selectorImagen = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            archivoUri = uri
            archivoNombre = nombreDeArchivo(context.contentResolver, uri)
        }
    }

    val selectorAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            archivoUri = uri
            archivoNombre = nombreDeArchivo(context.contentResolver, uri)
        }
    }

    LaunchedEffect(Unit) { viewModel.cargar() }

    fun limpiarFormulario() {
        unidad = ""
        codigoOA = ""
        descripcionOA = ""
        explicacion = ""
        tituloActividad = ""
        preguntas.clear()
        preguntas.add(PreguntaForm())
        archivoUri = null
        archivoNombre = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {

        Text(
            text = "Crear lección",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "La lección que envíes quedará en revisión " +
                    "hasta que la Jefatura de UTP la autorice.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(20.dp))

        Text("Asignatura", style = MaterialTheme.typography.titleMedium)

        ASIGNATURAS_MATERIAL.forEach { (id, nombre) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = asignatura == id,
                    onClick = { asignatura = id }
                )
                Text(nombre)
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = tituloActividad,
            onValueChange = { tituloActividad = it },
            label = { Text("Título de la lección") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = unidad,
            onValueChange = { unidad = it },
            label = { Text("Unidad") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = codigoOA,
            onValueChange = { codigoOA = it },
            label = { Text("Código del OA (opcional)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = descripcionOA,
            onValueChange = { descripcionOA = it },
            label = { Text("Objetivo de aprendizaje") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = explicacion,
            onValueChange = { explicacion = it },
            label = { Text("Explicación breve (lo que aprende)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Recurso de apoyo (opcional)",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { selectorImagen.launch("image/*") },
                modifier = Modifier.weight(1f)
            ) {
                Text("🖼️ Imagen")
            }

            OutlinedButton(
                onClick = { selectorAudio.launch("audio/*") },
                modifier = Modifier.weight(1f)
            ) {
                Text("🔊 Audio")
            }
        }

        if (archivoUri != null) {
            Spacer(Modifier.height(8.dp))
            Text("Archivo elegido: $archivoNombre")

            TextButton(
                onClick = {
                    archivoUri = null
                    archivoNombre = ""
                }
            ) {
                Text("Quitar archivo")
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Preguntas de la lección (${preguntas.size} de $MAX_PREGUNTAS)",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Cada pregunta lleva tres alternativas, la correcta " +
                    "y una explicación que verá el estudiante al responder.",
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(Modifier.height(8.dp))

        preguntas.forEachIndexed { indice, p ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Text(
                        text = "Pregunta ${indice + 1}",
                        style = MaterialTheme.typography.titleSmall
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = p.texto,
                        onValueChange = { p.texto = it },
                        label = { Text("Escribe la pregunta") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Spacer(Modifier.height(8.dp))

                    listOf("A", "B", "C").forEach { letra ->

                        val valor = when (letra) {
                            "A" -> p.opcionA
                            "B" -> p.opcionB
                            else -> p.opcionC
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = p.correcta == letra,
                                onClick = { p.correcta = letra }
                            )
                            OutlinedTextField(
                                value = valor,
                                onValueChange = { nuevo ->
                                    if (letra == "A") {
                                        p.opcionA = nuevo
                                    } else if (letra == "B") {
                                        p.opcionB = nuevo
                                    } else {
                                        p.opcionC = nuevo
                                    }
                                },
                                label = { Text("Alternativa $letra") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                    }

                    Text(
                        text = if (p.correcta.isEmpty()) {
                            "Correcta: sin marcar (toca el círculo)"
                        } else {
                            "Correcta: ${p.correcta}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = p.explicacion,
                        onValueChange = { p.explicacion = it },
                        label = { Text("Explicación de la respuesta correcta") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    if (preguntas.size > 1) {
                        TextButton(
                            onClick = { preguntas.removeAt(indice) }
                        ) {
                            Text("🗑️ Quitar esta pregunta")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                if (preguntas.size < MAX_PREGUNTAS) {
                    preguntas.add(PreguntaForm())
                }
            },
            enabled = preguntas.size < MAX_PREGUNTAS,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("➕ Agregar otra pregunta")
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                val lista = preguntas.map {
                    PreguntaRequest(
                        texto = it.texto,
                        opcionA = it.opcionA,
                        opcionB = it.opcionB,
                        opcionC = it.opcionC,
                        respuestaCorrecta = it.correcta,
                        explicacion = it.explicacion.ifBlank { null }
                    )
                }

                viewModel.enviar(
                    resolver = context.contentResolver,
                    datos = ContenidoRequest(
                        asignaturaId = asignatura,
                        unidad = unidad,
                        codigoOA = codigoOA,
                        descripcionOA = descripcionOA,
                        explicacion = explicacion,
                        tituloActividad = tituloActividad,
                        pregunta = lista.firstOrNull()?.texto ?: "",
                        preguntas = lista
                    ),
                    archivo = archivoUri,
                    onListo = { limpiarFormulario() }
                )
            },
            enabled = !viewModel.enviando,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                if (viewModel.enviando) "Enviando..."
                else "Enviar lección a revisión de UTP"
            )
        }

        if (viewModel.mensaje.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(viewModel.mensaje)
        }

        Spacer(Modifier.height(28.dp))

        HorizontalDivider()

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Lecciones enviadas y autorizadas",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(8.dp))

        if (viewModel.materiales.isEmpty()) {
            Text("Todavía no has enviado lecciones.")
        }

        viewModel.materiales.forEach { material ->

            val cantidad = material.preguntas?.size
                ?: if (!material.opcionA.isNullOrBlank()) 1 else 0

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Text(
                        text = material.tituloActividad,
                        style = MaterialTheme.typography.titleSmall
                    )

                    Text("Unidad: ${material.unidad}")
                    Text("Estado: ${etiquetaEstado(material.estado)}")

                    if (cantidad > 0) {
                        Text("Preguntas: $cantidad")
                    }

                    if (!material.archivoNombre.isNullOrBlank()) {
                        Text("Archivo: ${material.archivoNombre}")
                    }

                    if (material.estado == "RECHAZADO" &&
                        !material.observacion.isNullOrBlank()
                    ) {
                        Spacer(Modifier.height(4.dp))
                        Text("Observación de UTP: ${material.observacion}")
                    }

                    if (material.autorPerfil == "utp") {
                        Text("Creada por: Jefatura UTP")
                    }

                    if (material.estado == "AUTORIZADO" ||
                        material.estado == "PUBLICADO"
                    ) {
                        val asignacion = viewModel.asignaciones[material.id]

                        Spacer(Modifier.height(8.dp))

                        if (asignacion != null) {
                            Text("Asignada: disponible desde ${asignacion.disponibleDesde}")
                        }

                        Button(
                            onClick = { viewModel.asignar(material.id) }
                        ) {
                            Text(
                                if (asignacion == null)
                                    "Asignar a estudiantes"
                                else
                                    "Actualizar fecha a hoy"
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        OutlinedButton(
            onClick = onVolver,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver")
        }

        Spacer(Modifier.height(16.dp))
    }
}