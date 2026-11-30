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
import cl.duoc.evaluacion2.viewmodel.DocenteMaterialViewModel
import cl.duoc.evaluacion2.viewmodel.nombreDeArchivo

private val ASIGNATURAS_MATERIAL = listOf(
    "lenguaje" to "Lenguaje y Comunicación",
    "matematica" to "Matemática",
    "ciencias" to "Ciencias Naturales",
    "historia" to "Historia, Geografía y Cs. Sociales"
)

private fun etiquetaEstado(estado: String): String = when (estado) {
    "BORRADOR" -> "Borrador"
    "EN_REVISION" -> "En revisión de UTP"
    "AUTORIZADO" -> "Autorizado"
    "RECHAZADO" -> "Rechazado"
    "PUBLICADO" -> "Publicado"
    "DESHABILITADO" -> "Deshabilitado"
    else -> estado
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
    var pregunta by remember { mutableStateOf("") }

    var opcionA by remember { mutableStateOf("") }
    var opcionB by remember { mutableStateOf("") }
    var opcionC by remember { mutableStateOf("") }
    var correcta by remember { mutableStateOf("") }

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
        pregunta = ""
        opcionA = ""
        opcionB = ""
        opcionC = ""
        correcta = ""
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
            text = "Cargar material",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "El material que envíes quedará en revisión " +
                    "hasta que la Jefatura de UTP lo autorice.",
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
            label = { Text("Explicación breve") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = tituloActividad,
            onValueChange = { tituloActividad = it },
            label = { Text("Título de la actividad") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = pregunta,
            onValueChange = { pregunta = it },
            label = { Text("Pregunta o desafío") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Evaluación (opcional)",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Escribe las tres alternativas y marca la correcta.",
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(Modifier.height(8.dp))

        listOf(
            Triple("A", opcionA) { texto: String -> opcionA = texto },
            Triple("B", opcionB) { texto: String -> opcionB = texto },
            Triple("C", opcionC) { texto: String -> opcionC = texto }
        ).forEach { (letra, valor, cambiar) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = correcta == letra,
                    onClick = { correcta = letra }
                )
                OutlinedTextField(
                    value = valor,
                    onValueChange = cambiar,
                    label = { Text("Alternativa $letra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        Text(
            text = if (correcta.isEmpty()) "Correcta: sin marcar"
            else "Correcta: $correcta",
            style = MaterialTheme.typography.bodySmall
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

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                viewModel.enviar(
                    resolver = context.contentResolver,
                    datos = ContenidoRequest(
                        asignaturaId = asignatura,
                        unidad = unidad,
                        codigoOA = codigoOA,
                        descripcionOA = descripcionOA,
                        explicacion = explicacion,
                        tituloActividad = tituloActividad,
                        pregunta = pregunta,
                        opcionA = opcionA.ifBlank { null },
                        opcionB = opcionB.ifBlank { null },
                        opcionC = opcionC.ifBlank { null },
                        respuestaCorrecta = correcta.ifBlank { null }
                    ),
                    archivo = archivoUri,
                    onListo = { limpiarFormulario() }
                )
            },
            enabled = !viewModel.enviando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (viewModel.enviando) "Enviando..."
                else "Enviar a revisión de UTP"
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
            text = "Mi material enviado",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(8.dp))

        if (viewModel.materiales.isEmpty()) {
            Text("Todavía no has enviado material.")
        }

        viewModel.materiales.forEach { material ->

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

                    if (!material.opcionA.isNullOrBlank()) {
                        Text("Incluye evaluación de 3 alternativas")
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