package com.apkinves.toolbox.features.ocr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.core.util.DatosEnTexto
import com.apkinves.toolbox.core.util.IdentifierDetector
import com.apkinves.toolbox.core.util.MensajesError
import com.apkinves.toolbox.core.util.NavPrefill
import com.apkinves.toolbox.data.CaseRepository
import com.apkinves.toolbox.ui.theme.FuenteDatos
import com.apkinves.toolbox.ui.theme.Radar
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * «Datos de una captura»: lee el texto de una captura o foto en el propio
 * móvil (ML Kit con el modelo dentro del APK: sin conexión y sin enviar la
 * imagen a ningún sitio) y saca los datos que reconoce «¿Qué tienes?».
 *
 * El texto leído es editable: si el OCR confunde un carácter (0/O, 1/l, 5/S),
 * se corrige mirando la imagen y la lista se recalcula. Nada se guarda salvo
 * que se pulse «Guardar en el caso».
 */
@Composable
fun OcrScreen(textoInicial: String = "", onAbrir: (ruta: String) -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var imagen by remember { mutableStateOf<Uri?>(NavPrefill.tomar("ocr")?.let(Uri::parse)) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var texto by remember { mutableStateOf(textoInicial) }
    var leyendo by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var guardado by remember { mutableStateOf(false) }

    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imagen = uri
    }

    LaunchedEffect(imagen) {
        val uri = imagen ?: return@LaunchedEffect
        leyendo = true; error = null; texto = ""; guardado = false
        miniatura = withContext(Dispatchers.IO) { runCatching { cargarMiniatura(context, uri, 1200) }.getOrNull() }
        runCatching { leerTexto(context, uri) }
            .onSuccess { texto = it; if (it.isBlank()) error = "No se ha encontrado texto en la imagen." }
            .onFailure {
                error = if (it is com.google.mlkit.common.MlKitException && it.errorCode == com.google.mlkit.common.MlKitException.UNAVAILABLE) {
                    "El lector de texto aún se está descargando (lo hace Google Play Services una sola vez). " +
                        "Con conexión, prueba de nuevo en un minuto."
                } else {
                    "No se ha podido leer la imagen: " + MensajesError.de(it)
                }
            }
        leyendo = false
    }

    val datos = remember(texto) { DatosEnTexto.extraer(texto) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Saca IBAN, wallets, teléfonos, correos y enlaces de una captura (justificante, Bizum, chat…). " +
                "Se lee en el propio móvil: la imagen no sale de aquí.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { elegir.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            enabled = !leyendo,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (imagen == null) "Elegir captura o foto" else "Elegir otra imagen") }
        Text(
            "También puedes compartir una captura con INDAGA desde la galería y elegir «Sacar datos de la imagen».",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        miniatura?.let {
            Image(
                it.asImageBitmap(),
                contentDescription = "Imagen que se está leyendo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
            )
        }
        if (leyendo) Text("Leyendo el texto…", style = MaterialTheme.typography.bodyMedium, color = Radar.senal)
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Radar.peligro) }

        if (texto.isNotBlank()) {
            Text(
                if (datos.isEmpty()) "No se ha reconocido ningún dato" else "Datos encontrados (${datos.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Compáralos con la imagen antes de usarlos: el OCR puede confundir 0 y O, 1 y l, 5 y S. " +
                    "Si ves un error, corrígelo en el texto leído de abajo.",
                style = MaterialTheme.typography.bodySmall,
                color = Radar.aviso,
            )
            datos.forEach { d -> TarjetaDato(d, onAbrir) }

            TextButton(
                onClick = {
                    val resumen = datos.joinToString("\n") { "${it.tipo}: ${it.valor}" }
                    scope.launch {
                        CaseRepository(context).add(
                            "Datos de una captura",
                            datos.firstOrNull()?.valor ?: "Texto de una imagen",
                            if (datos.isEmpty()) "Sin datos reconocidos" else "${datos.size} dato(s): " + datos.take(3).joinToString(", ") { it.tipo },
                            "DATOS RECONOCIDOS\n" + resumen.ifBlank { "(ninguno)" } + "\n\nTEXTO LEÍDO (OCR, sin revisar)\n" + texto,
                        )
                    }
                    guardado = true
                },
                enabled = !guardado,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (guardado) "Guardado en el caso" else "Guardar en el caso") }

            Text("Texto leído", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it; guardado = false },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FuenteDatos),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TarjetaDato(d: IdentifierDetector.Deteccion, onAbrir: (String) -> Unit) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(d.tipo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SelectionContainer {
                Text(d.valor, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FuenteDatos))
            }
            when (d.estado) {
                IdentifierDetector.Estado.VALIDO -> Text("Comprobación correcta", style = MaterialTheme.typography.bodySmall, color = Radar.ok)
                IdentifierDetector.Estado.INVALIDO -> Text(
                    "No pasa la comprobación: puede ser un error de lectura. Míralo en la imagen.",
                    style = MaterialTheme.typography.bodySmall, color = Radar.peligro,
                )
                else -> {}
            }
            d.datos.forEach { (k, v) ->
                Text("$k: $v", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                d.acciones.firstOrNull()?.let { a ->
                    TextButton(onClick = {
                        when {
                            a.url != null -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.url))) }
                            a.ruta != null -> {
                                a.prefill?.let { NavPrefill.dejar(a.ruta, it) }
                                onAbrir(a.ruta)
                            }
                        }
                    }, modifier = Modifier.weight(1f)) { Text(a.texto, modifier = Modifier.fillMaxWidth()) }
                }
                TextButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(d.tipo, d.valor.replace(" ", "")))
                }) { Text("Copiar") }
            }
        }
    }
}

/**
 * OCR con ML Kit vía Play Services. El modelo se descarga una vez (al instalar);
 * el reconocimiento se hace en el móvil, la imagen no se envía a ningún sitio.
 */
private suspend fun leerTexto(context: Context, uri: Uri): String {
    val imagen = withContext(Dispatchers.IO) { InputImage.fromFilePath(context, uri) }
    val lector = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    return try {
        suspendCancellableCoroutine { cont ->
            lector.process(imagen)
                .addOnSuccessListener { cont.resume(it.text) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    } finally {
        lector.close()
    }
}

private fun cargarMiniatura(context: Context, uri: Uri, lado: Int): Bitmap? {
    val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
    var muestra = 1
    while (opciones.outWidth / (muestra * 2) >= lado || opciones.outHeight / (muestra * 2) >= lado) muestra *= 2
    return context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = muestra })
    }
}
