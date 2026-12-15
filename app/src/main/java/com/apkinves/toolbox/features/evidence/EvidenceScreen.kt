package com.apkinves.toolbox.features.evidence

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.core.util.ActaEvidencias
import com.apkinves.toolbox.core.util.Compartido
import com.apkinves.toolbox.core.util.ExportUtils
import com.apkinves.toolbox.core.util.MensajesError
import com.apkinves.toolbox.data.Acta
import com.apkinves.toolbox.data.EvidenceRepository
import com.apkinves.toolbox.data.Evidencia
import com.apkinves.toolbox.data.FirmanteRepository
import com.apkinves.toolbox.ui.common.ResultBlock
import com.apkinves.toolbox.ui.theme.FuenteDatos
import com.apkinves.toolbox.ui.theme.Radar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun fecha(ms: Long) = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("es", "ES")).format(Date(ms))

/**
 * Captura de evidencias con acta. Lista de actas → ficha de un acta: datos de
 * la diligencia, archivos (cámara o del móvil) con su SHA-256 y hora de
 * incorporación, y «Generar acta y paquete» (PDF + ZIP con originales y
 * manifiesto de hashes) para compartir.
 */
@Composable
fun EvidenceScreen(abrir: String? = null, onLeerDatos: (Uri) -> Unit = {}) {
    val context = LocalContext.current
    val repo = remember { EvidenceRepository(context) }
    var actas by remember { mutableStateOf(repo.listar()) }
    var abiertaId by rememberSaveable { mutableStateOf(abrir) }

    fun crearActa(): Acta {
        val f = FirmanteRepository(context).cargar()
        return repo.guardar(repo.nueva().copy(actuante = listOf(f.nombre, f.unidad).filter { it.isNotBlank() }.joinToString(", ")))
    }

    // «Compartir → INDAGA»: primero se elige el acta; hasta entonces no se copia nada.
    val compartidos = Compartido.archivos
    if (compartidos.isNotEmpty()) {
        RecibirCompartidos(
            n = compartidos.size,
            actas = actas,
            repo = repo,
            uris = compartidos.toList(),
            crearActa = ::crearActa,
            onLeerDatos = onLeerDatos,
            onHecho = { id ->
                Compartido.descartarArchivos()
                actas = repo.listar()
                if (id != null) abiertaId = id
            },
        )
        return
    }

    val abierta = abiertaId?.let { id -> repo.leer(id) }
    if (abierta == null) {
        ListaActas(
            actas = actas,
            onNueva = { abiertaId = crearActa().id },
            onAbrir = { abiertaId = it.id },
        )
    } else {
        BackHandler { abiertaId = null; actas = repo.listar() }
        FichaActa(
            inicial = abierta,
            repo = repo,
            onCerrar = { abiertaId = null; actas = repo.listar() },
        )
    }
}

@Composable
private fun RecibirCompartidos(
    n: Int,
    actas: List<Acta>,
    repo: EvidenceRepository,
    uris: List<Uri>,
    crearActa: () -> Acta,
    onLeerDatos: (Uri) -> Unit,
    onHecho: (String?) -> Unit,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Una sola imagen: se puede también sacar sus datos por OCR. Los archivos
    // siguen pendientes aquí, así que al volver se puede añadir además al acta.
    val unaImagen = uris.size == 1 && runCatching { ctx.contentResolver.getType(uris[0]) }.getOrNull()?.startsWith("image/") == true
    val scope = rememberCoroutineScope()
    var copiando by remember { mutableStateOf(false) }
    var fallos by remember { mutableStateOf<List<String>>(emptyList()) }
    var actaHecha by remember { mutableStateOf<String?>(null) }

    fun anadirA(destino: () -> Acta) {
        copiando = true
        scope.launch {
            val malos = mutableListOf<String>()
            val acta = withContext(Dispatchers.IO) {
                var a = destino()
                uris.forEach { u ->
                    runCatching { a = repo.incorporarArchivo(a, u, EvidenceRepository.ORIGEN_COMPARTIDO) }
                        .onFailure { malos += (u.lastPathSegment ?: u.toString()) + ": " + MensajesError.de(it) }
                }
                a
            }
            copiando = false
            actaHecha = acta.id
            fallos = malos
            if (malos.isEmpty()) onHecho(acta.id)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (n == 1) "Has compartido 1 archivo" else "Has compartido $n archivos",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            "Elige el acta a la que se añaden. Se guarda una copia exacta de cada archivo con su huella SHA-256 y la hora de ahora.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (copiando) Text("Copiando y calculando huellas…", style = MaterialTheme.typography.bodyMedium, color = Radar.senal)
        if (fallos.isNotEmpty()) {
            Text(
                "No se ha podido copiar:\n" + fallos.joinToString("\n") +
                    "\nLos demás sí se han añadido. Prueba a compartir esos de nuevo o añádelos desde el acta.",
                style = MaterialTheme.typography.bodyMedium,
                color = Radar.peligro,
            )
            TextButton(onClick = { onHecho(actaHecha) }) { Text("Ver el acta") }
        }
        if (fallos.isEmpty()) Button(onClick = { anadirA(crearActa) }, enabled = !copiando, modifier = Modifier.fillMaxWidth()) {
            Text("Añadir a un acta nueva")
        }
        if (actas.isNotEmpty() && fallos.isEmpty()) {
            Text("O a una que ya tienes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            actas.forEach { a ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = !copiando, onClickLabel = "añadir aquí", role = androidx.compose.ui.semantics.Role.Button) { anadirA { repo.leer(a.id) ?: a } },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(a.referencia.ifBlank { "Sin referencia" }, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${a.evidencias.size} archivo(s) · creada el ${fecha(a.creada).take(10)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (unaImagen && fallos.isEmpty()) {
            Text("¿O solo quieres los datos?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            OutlinedButton(onClick = { onLeerDatos(uris[0]) }, enabled = !copiando, modifier = Modifier.fillMaxWidth()) {
                Text("Sacar datos de la imagen (IBAN, wallets…)")
            }
        }
        TextButton(onClick = { onHecho(null) }, enabled = !copiando) { Text("No añadir nada") }
    }
}

@Composable
private fun ListaActas(actas: List<Acta>, onNueva: () -> Unit, onAbrir: (Acta) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Haz fotos o añade capturas y archivos del móvil. INDAGA guarda una copia sin tocar de cada uno con su " +
                "huella SHA-256 y la hora, y genera un acta en PDF y un paquete ZIP para adjuntar a las diligencias.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onNueva, modifier = Modifier.fillMaxWidth()) { Text("Nueva acta") }
        if (actas.isEmpty()) {
            Text(
                "Todavía no hay actas. Las copias se guardan solo en este móvil, fuera de las copias de seguridad.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text("Actas en este móvil", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            actas.forEach { a ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "abrir", role = androidx.compose.ui.semantics.Role.Button) { onAbrir(a) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(a.referencia.ifBlank { "Sin referencia" }, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${a.evidencias.size} archivo(s) · creada el ${fecha(a.creada).take(10)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        EstadoPaquete(a)
                    }
                }
            }
        }
    }
}

@Composable
private fun EstadoPaquete(a: Acta) {
    val (color, texto) = when {
        a.generada == null -> MaterialTheme.colorScheme.onSurfaceVariant to "Paquete sin generar"
        a.evidencias.size != a.evidenciasEnZip -> Radar.aviso to "Cambiada después de generar el paquete"
        else -> Radar.ok to "Paquete generado el ${fecha(a.generada)}"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun FichaActa(inicial: Acta, repo: EvidenceRepository, onCerrar: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var acta by remember(inicial.id) { mutableStateOf(inicial) }
    var ocupado by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf("") }
    var paquete by remember { mutableStateOf<ActaEvidencias.Paquete?>(null) }
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmarBorrar by remember { mutableStateOf(false) }
    var quitarEvidencia by remember { mutableStateOf<Evidencia?>(null) }
    var mensajeIntegridad by remember { mutableStateOf<String?>(null) }
    var pedirWeb by remember { mutableStateOf(false) }

    // Guardado de los campos de texto con un pequeño retardo (no en cada pulsación).
    LaunchedEffect(acta.referencia, acta.lugar, acta.actuante, acta.descripcion, acta.evidencias.map { it.nota }) {
        delay(400)
        withContext(Dispatchers.IO) {
            val enDisco = repo.leer(acta.id) ?: return@withContext
            repo.guardar(
                enDisco.copy(
                    referencia = acta.referencia, lugar = acta.lugar, actuante = acta.actuante, descripcion = acta.descripcion,
                    evidencias = enDisco.evidencias.map { e -> acta.evidencias.firstOrNull { it.archivo == e.archivo }?.let { e.copy(nota = it.nota) } ?: e },
                ),
            )
        }
    }

    fun trabajo(que: String, bloque: suspend () -> Unit) {
        ocupado = que
        mensaje = ""
        scope.launch {
            runCatching { bloque() }.onFailure { mensaje = MensajesError.de(it) }
            ocupado = null
        }
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { _ ->
        val ruta = fotoPendiente ?: return@rememberLauncherForActivityResult
        fotoPendiente = null
        trabajo("Calculando la huella…") {
            val actual = repo.leer(acta.id) ?: acta
            val r = withContext(Dispatchers.IO) { repo.incorporarFoto(actual, File(ruta)) }
            if (r != null) { acta = r; paquete = null }
        }
    }
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        trabajo("Copiando y calculando huellas…") {
            var actual = repo.leer(acta.id) ?: acta
            withContext(Dispatchers.IO) { uris.forEach { actual = repo.incorporarArchivo(actual, it) } }
            acta = actual
            paquete = null
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onCerrar, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("Todas las actas")
        }
        Text("Datos del acta", style = MaterialTheme.typography.titleMedium)
        Campo("Diligencias / atestado", acta.referencia) { acta = acta.copy(referencia = it) }
        Campo("Lugar", acta.lugar) { acta = acta.copy(lugar = it) }
        Campo("Actuante (nombre, TIP, unidad)", acta.actuante) { acta = acta.copy(actuante = it) }
        Campo("Qué se recoge y por qué (opcional)", acta.descripcion, unaLinea = false) { acta = acta.copy(descripcion = it) }
        Text(
            "Lo que dejes en blanco sale en el acta como [ … ] para completarlo a mano.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Archivos (${acta.evidencias.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
                onClick = {
                    val destino = repo.destinoFoto(acta)
                    fotoPendiente = destino.path
                    camara.launch(ExportUtils.uriFor(context, destino))
                },
                enabled = ocupado == null,
                modifier = Modifier.weight(1f),
            ) { Text("Hacer foto") }
            FilledTonalButton(
                onClick = { selector.launch(arrayOf("*/*")) },
                enabled = ocupado == null,
                modifier = Modifier.weight(1f),
            ) { Text("Añadir archivos") }
        }
        FilledTonalButton(onClick = { pedirWeb = true }, enabled = ocupado == null, modifier = Modifier.fillMaxWidth()) {
            Text("Añadir página web")
        }
        Text(
            "Para una captura de pantalla o un archivo de otra app: compártelo y elige INDAGA. Se copia tal cual, sin recomprimir.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ocupado?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Radar.senal) }
        if (mensaje.isNotBlank()) Text(mensaje, style = MaterialTheme.typography.bodyMedium, color = Radar.peligro)

        acta.evidencias.forEachIndexed { i, e ->
            TarjetaEvidencia(
                n = i + 1,
                e = e,
                archivo = repo.archivo(acta, e),
                onNota = { nota -> acta = acta.copy(evidencias = acta.evidencias.map { if (it.archivo == e.archivo) it.copy(nota = nota) else it }) },
                onQuitar = { quitarEvidencia = e },
            )
        }

        if (acta.evidencias.isNotEmpty()) {
            if (acta.generada != null && acta.evidencias.size != acta.evidenciasEnZip) {
                Text(
                    "Has añadido o quitado archivos después de generar el paquete. Vuelve a generarlo para que el acta los recoja.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Radar.aviso,
                )
            }
            Button(
                onClick = {
                    trabajo("Generando acta y paquete…") {
                        val guardada = repo.leer(acta.id) ?: acta
                        val conTextos = repo.guardar(guardada.copy(referencia = acta.referencia, lugar = acta.lugar, actuante = acta.actuante, descripcion = acta.descripcion))
                        paquete = withContext(Dispatchers.IO) { ActaEvidencias.generar(context, repo, conTextos) }
                        acta = repo.leer(acta.id) ?: acta
                    }
                },
                enabled = ocupado == null,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Generar acta y paquete") }

            paquete?.let { p ->
                ResultBlock(
                    "Paquete: ${p.zip.name} (${ActaEvidencias.tamano(p.zip.length())})\n" +
                        "Contiene acta.pdf, manifiesto.json, SHA256SUMS.txt y las copias originales.\n\n" +
                        "SHA-256 del ZIP (anótalo en la diligencia):\n${p.sha256}",
                )
                FilledTonalButton(
                    onClick = {
                        val envio = Intent(Intent.ACTION_SEND).apply {
                            type = "application/zip"
                            putExtra(Intent.EXTRA_STREAM, ExportUtils.uriFor(context, p.zip))
                            putExtra(Intent.EXTRA_SUBJECT, "Evidencias ${acta.referencia}".trim())
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(envio, "Compartir paquete de evidencias"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Compartir paquete") }
            }

            TextButton(onClick = {
                trabajo("Comprobando copias…") {
                    val malas = withContext(Dispatchers.IO) { acta.evidencias.filterNot { repo.intacta(acta, it) } }
                    mensajeIntegridad = if (malas.isEmpty()) "Las ${acta.evidencias.size} copias siguen intactas: su huella coincide con la del momento de incorporarlas."
                    else "No coincide la huella de: " + malas.joinToString { it.nombreOriginal }
                }
            }) { Text("Comprobar que las copias siguen intactas") }
            mensajeIntegridad?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = if (it.startsWith("Las")) Radar.ok else Radar.peligro)
            }
        }

        Spacer(Modifier.size(8.dp))
        TextButton(onClick = { confirmarBorrar = true }) { Text("Borrar esta acta", color = Radar.peligro) }
    }

    if (pedirWeb) {
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pedirWeb = false },
            title = { Text("Añadir página web") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Se descarga la página tal cual la sirve el servidor, con su huella y la hora. " +
                            "La descarga sale con la IP de este móvil (o por el proxy de Ajustes): quien controle la web puede verla. " +
                            "Haz además una captura de pantalla de cómo se ve.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Dirección (URL)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pedirWeb = false
                    val u = url
                    trabajo("Descargando la página…") {
                        val actual = repo.leer(acta.id) ?: acta
                        acta = withContext(Dispatchers.IO) { repo.incorporarWeb(actual, u) }
                        paquete = null
                    }
                }, enabled = url.isNotBlank()) { Text("Descargar y añadir") }
            },
            dismissButton = { TextButton(onClick = { pedirWeb = false }) { Text("Cancelar") } },
        )
    }

    if (confirmarBorrar) {
        AlertDialog(
            onDismissRequest = { confirmarBorrar = false },
            title = { Text("¿Borrar el acta?") },
            text = { Text("Se borran del móvil el acta y las ${acta.evidencias.size} copias que guarda INDAGA. No se puede deshacer. Los archivos originales de tu galería no se tocan.") },
            confirmButton = {
                TextButton(onClick = { confirmarBorrar = false; repo.borrar(acta); onCerrar() }) { Text("Borrar el acta", color = Radar.peligro) }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrar = false }) { Text("Mantener el acta") } },
        )
    }
    quitarEvidencia?.let { e ->
        AlertDialog(
            onDismissRequest = { quitarEvidencia = null },
            title = { Text("¿Quitar este archivo?") },
            text = { Text("Se borra la copia de «${e.nombreOriginal}» de esta acta. El original de tu galería no se toca.") },
            confirmButton = {
                TextButton(onClick = {
                    acta = repo.quitar(repo.leer(acta.id) ?: acta, e)
                    paquete = null
                    quitarEvidencia = null
                }) { Text("Quitar archivo", color = Radar.peligro) }
            },
            dismissButton = { TextButton(onClick = { quitarEvidencia = null }) { Text("Mantenerlo") } },
        )
    }
}

@Composable
private fun Campo(etiqueta: String, valor: String, unaLinea: Boolean = true, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TarjetaEvidencia(n: Int, e: Evidencia, archivo: File, onNota: (String) -> Unit, onQuitar: () -> Unit) {
    val miniatura = remember(archivo.path) {
        if (!e.mime.startsWith("image/")) null else runCatching {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(archivo.path, o)
            var s = 1
            while (o.outWidth / (s * 2) >= 160 && o.outHeight / (s * 2) >= 160) s *= 2
            BitmapFactory.decodeFile(archivo.path, BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
        }.getOrNull()
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (miniatura != null) {
                    Image(
                        bitmap = miniatura,
                        contentDescription = "Miniatura de ${e.nombreOriginal}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(6.dp)),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("$n. ${e.nombreOriginal}", style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${ActaEvidencias.tamano(e.bytes)} · ${e.origen}\nIncorporado el ${fecha(e.incorporada)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SelectionContainer {
                Text("SHA-256 ${e.sha256}", fontFamily = FuenteDatos, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedTextField(
                value = e.nota,
                onValueChange = onNota,
                label = { Text("Contexto (URL, perfil, chat…)") },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onQuitar, modifier = Modifier.align(Alignment.End)) { Text("Quitar") }
        }
    }
}
