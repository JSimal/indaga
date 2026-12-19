package com.apkinves.toolbox.features.reverseimg

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.apkinves.toolbox.core.net.BusquedaImagen
import com.apkinves.toolbox.core.net.NetClient
import com.apkinves.toolbox.core.util.MensajesError
import com.apkinves.toolbox.ui.theme.Radar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder

/**
 * Búsqueda inversa con una imagen del móvil o con la URL de una imagen.
 * Con imagen se trabaja siempre sobre una copia limpia (sin EXIF): ver [BusquedaImagen].
 */
@Composable
fun ReverseImageScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var original by remember { mutableStateOf<Uri?>(null) }
    var limpia by remember { mutableStateOf<File?>(null) }
    var preparando by remember { mutableStateOf(false) }
    var subiendo by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var url by remember { mutableStateOf("") }

    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) original = uri
    }

    LaunchedEffect(original) {
        val uri = original ?: return@LaunchedEffect
        preparando = true; error = null; limpia = null
        withContext(Dispatchers.IO) { runCatching { BusquedaImagen.limpiar(context, uri) } }
            .onSuccess { limpia = it }
            .onFailure { error = "No se ha podido preparar la imagen: " + MensajesError.de(it) }
        preparando = false
    }

    fun abrir(destino: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(destino))) }
            .onFailure { error = "No hay navegador para abrir los resultados." }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Busca dónde más aparece una foto: perfiles falsos, anuncios, fotos robadas a otra persona.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ── Con una imagen del móvil ──
        Text("Con una imagen del móvil", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        AvisoImagen()
        Button(
            onClick = { elegir.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            enabled = !preparando && !subiendo,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (original == null) "Elegir imagen" else "Elegir otra imagen") }

        if (preparando) Text("Preparando una copia sin metadatos…", style = MaterialTheme.typography.bodyMedium, color = Radar.senal)
        limpia?.let { f ->
            val miniatura = remember(f) { BitmapFactory.decodeFile(f.absolutePath) }
            miniatura?.let {
                Image(
                    it.asImageBitmap(),
                    contentDescription = "Imagen que se va a buscar",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                )
            }
            Text(
                "Lista: copia sin GPS, sin modelo del móvil y sin fecha.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    scope.launch {
                        subiendo = true; error = null
                        BusquedaImagen.subirAYandex(f)
                            .onSuccess { abrir(it) }
                            .onFailure { error = MensajesError.de(it) }
                        subiendo = false
                    }
                },
                enabled = !subiendo,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (subiendo) "Subiendo a Yandex…" else "Buscar en Yandex") }
            OutlinedButton(onClick = { compartir(context, f) }, enabled = !subiendo, modifier = Modifier.fillMaxWidth()) {
                Text("Buscar con Google Lens u otra app")
            }
            Text(
                "Yandex suele ser el mejor para caras y perfiles. «Google Lens u otra app» abre el menú Compartir: elige " +
                    "«Buscar con Google» o Lens.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Radar.peligro) }

        HorizontalDivider(color = Radar.linea, modifier = Modifier.padding(vertical = 8.dp))

        // ── Con la URL de una imagen ──
        Text("Con la URL de una imagen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(
            "Si la imagen ya está en Internet (foto de perfil, anuncio), pega su dirección: no sube nada desde el móvil.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL de la imagen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        val codificada = remember(url) { runCatching { URLEncoder.encode(url.trim(), "UTF-8") }.getOrDefault("") }
        val hayUrl = url.isNotBlank()
        OutlinedButton(onClick = { abrir("https://lens.google.com/uploadbyurl?url=$codificada") }, enabled = hayUrl, modifier = Modifier.fillMaxWidth()) {
            Text("Buscar en Google Lens")
        }
        OutlinedButton(onClick = { abrir("https://yandex.com/images/search?rpt=imageview&url=$codificada") }, enabled = hayUrl, modifier = Modifier.fillMaxWidth()) {
            Text("Buscar en Yandex")
        }
        OutlinedButton(onClick = { abrir("https://tineye.com/search?url=$codificada") }, enabled = hayUrl, modifier = Modifier.fillMaxWidth()) {
            Text("Buscar en TinEye")
        }
    }
}

@Composable
private fun AvisoImagen() {
    val texto = buildString {
        append("La imagen sale del móvil hacia Yandex (empresa rusa) o hacia la app que elijas. Se envía una copia sin GPS ni datos del móvil, ")
        append("pero lo que se ve en ella sí sale: no la uses con fotos de víctimas, menores o documentos del caso.")
        if (NetClient.proxyActivo) append(" La subida a Yandex va por el proxy de Ajustes; la de Compartir, no.")
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Radar.aviso.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, Radar.aviso.copy(alpha = 0.4f)),
    ) {
        Text(texto, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(10.dp))
    }
}

/** Menú Compartir con la copia limpia (Google Lens, «Buscar con Google», Bing…). */
private fun compartir(context: Context, imagen: File) {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", imagen)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("imagen", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(envio, "Buscar la imagen con…"))
}
