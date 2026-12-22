package com.apkinves.toolbox.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.BuildConfig
import com.apkinves.toolbox.R
import com.apkinves.toolbox.core.util.IdentifierDetector
import com.apkinves.toolbox.core.util.IdentifierDetector.Deteccion
import com.apkinves.toolbox.core.util.IdentifierDetector.Estado
import com.apkinves.toolbox.core.util.NavPrefill
import com.apkinves.toolbox.data.FavoritesRepository
import com.apkinves.toolbox.data.RecentToolsRepository
import com.apkinves.toolbox.features.update.ApkDownloader
import com.apkinves.toolbox.features.update.ApkInstaller
import com.apkinves.toolbox.features.update.DownloadState
import com.apkinves.toolbox.features.update.UpdateChecker
import com.apkinves.toolbox.features.update.UpdateResult
import com.apkinves.toolbox.ui.theme.FuenteDatos
import com.apkinves.toolbox.ui.theme.Radar
import kotlinx.coroutines.launch
import java.io.File

/*
 * Portada (tema Radar). Un único campo hace dos cosas: si lo que se escribe
 * o pega es un dato reconocible (teléfono, IBAN, URL, wallet…) se explica
 * qué es y con qué seguir; si no, filtra las herramientas. Debajo, lo que el
 * usuario ya usa (recientes y favoritas) y el catálogo completo por
 * categorías, en filas sobrias en vez de tarjetas de colores.
 */
@Composable
fun HomeScreenContent(
    tools: List<ToolEntry>,
    entradasCaso: List<com.apkinves.toolbox.data.CaseEntry>? = null,
    onToolClick: (String) -> Unit,
) {
    val context = LocalContext.current
    val favoritesRepo = remember { FavoritesRepository(context) }
    val favorites by favoritesRepo.favorites.collectAsState()
    val recentToolsRepo = remember { RecentToolsRepository(context) }
    val recentRoutes by recentToolsRepo.recent.collectAsState()
    // En las capturas se pasan entradas falsas; en la app, las del caso cifrado.
    val casoRepo = remember { if (entradasCaso == null) com.apkinves.toolbox.data.CaseRepository(context) else null }
    val entradasReales = casoRepo?.entries?.collectAsState()?.value
    val caso = entradasCaso ?: entradasReales.orEmpty()

    var updateResult by remember { mutableStateOf<UpdateResult?>(null) }
    val updateScope = rememberCoroutineScope()
    fun buscarActualizaciones(forzar: Boolean) {
        updateResult = null
        updateScope.launch { updateResult = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME, forzar) }
    }
    // Al entrar y cada vez que la app vuelve a primer plano (el checker limita la frecuencia).
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                updateScope.launch {
                    val r = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                    // Un error de red al volver no tapa un aviso que ya se estaba mostrando.
                    if (r !is UpdateResult.Error || updateResult == null) updateResult = r
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Texto compartido desde otra app («Compartir → INDAGA»).
    var query by remember { mutableStateOf(com.apkinves.toolbox.core.util.NavPrefill.tomar(Routes.HOME) ?: "") }
    var abiertas by remember { mutableStateOf(setOf<String>()) }

    val detecciones = remember(query) { IdentifierDetector.detectar(query) }
    val herramientasFiltradas = if (query.isBlank()) emptyList() else tools.filter {
        it.title.contains(query.trim(), ignoreCase = true) || it.description.contains(query.trim(), ignoreCase = true)
    }
    val favoritas = tools.filter { it.route in favorites }
    val recientes = recentRoutes.mapNotNull { r -> tools.firstOrNull { it.route == r } }.take(6)

    fun abrir(a: IdentifierDetector.Accion) {
        when {
            a.url != null -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.url))) }
            a.ruta != null -> {
                a.prefill?.let { NavPrefill.dejar(a.ruta, it) }
                onToolClick(a.ruta)
            }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        item {
            QueTienes(
                query = query,
                onQuery = { query = it },
                hayDeteccion = detecciones.isNotEmpty(),
            )
        }

        if (detecciones.isNotEmpty()) {
            items(detecciones) { d ->
                // Primera acción: la ficha, que consulta todo lo que tiene sentido y lo guarda en el caso.
                val ficha = IdentifierDetector.Accion("Abrir ficha: consultar y guardar en el caso", com.apkinves.toolbox.features.ficha.rutaFicha(d.valor))
                TarjetaDeteccion(d.copy(acciones = listOf(ficha) + d.acciones), onAccion = ::abrir)
            }
        }

        if (query.isNotBlank()) {
            if (herramientasFiltradas.isNotEmpty()) {
                item { RotuloSeccion(if (detecciones.isEmpty()) "Herramientas" else "Herramientas que coinciden") }
                items(herramientasFiltradas) { t ->
                    FilaHerramienta(t, t.route in favorites, onToolClick) { favoritesRepo.toggle(t.route) }
                }
            } else if (detecciones.isEmpty()) {
                item {
                    Text(
                        "No reconozco «${query.trim()}» como dato ni hay una herramienta con ese nombre. " +
                            "Prueba con un teléfono con prefijo, un IBAN completo, un enlace o el nombre de una herramienta.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }
        }

        (updateResult as? UpdateResult.UpdateAvailable)?.let { update ->
            item { UpdateBanner(update) }
        }

        if (query.isBlank()) {
            if (caso.isNotEmpty()) {
                item {
                    CasoActivo(
                        caso,
                        onAbrirCaso = { onToolClick(Routes.HISTORY) },
                        onAbrirEntrada = { e ->
                            onToolClick(
                                if (IdentifierDetector.detectar(e.target).isNotEmpty()) com.apkinves.toolbox.features.ficha.rutaFicha(e.target)
                                else Routes.HISTORY,
                            )
                        },
                    )
                }
            }
            if (recientes.isNotEmpty()) {
                item {
                    RotuloSeccion("Seguir donde lo dejaste")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        recientes.forEach { t ->
                            AssistChip(onClick = { onToolClick(t.route) }, label = { Text(t.title) })
                        }
                    }
                }
            }

            if (favoritas.isNotEmpty()) {
                item { RotuloSeccion("Tus favoritas") }
                items(favoritas) { t -> FilaHerramienta(t, true, onToolClick) { favoritesRepo.toggle(t.route) } }
            }

            item { Spacer(Modifier.height(16.dp)) }

            CATEGORIAS.forEach { (categoria, subtitulo) ->
                val enCategoria = tools.filter { it.category == categoria }
                if (enCategoria.isEmpty()) return@forEach
                val abierta = categoria in abiertas
                item(key = "cat-$categoria") {
                    CabeceraCategoria(categoria, subtitulo, enCategoria.size, abierta) {
                        abiertas = if (abierta) abiertas - categoria else abiertas + categoria
                    }
                }
                if (abierta) {
                    items(enCategoria, key = { "t-${it.route}" }) { t ->
                        FilaHerramienta(t, t.route in favorites, onToolClick, dentro = true, ultima = t == enCategoria.last()) { favoritesRepo.toggle(t.route) }
                    }
                }
            }
        }

        item { Pie(updateResult) { buscarActualizaciones(forzar = true) } }
    }
}

// ───────────────────────── «¿Qué tienes?» ─────────────────────────

@Composable
private fun QueTienes(query: String, onQuery: (String) -> Unit, hayDeteccion: Boolean) {
    val clipboard = LocalClipboardManager.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
            .border(1.dp, Radar.linea, MaterialTheme.shapes.large)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BarridoRadar(activo = hayDeteccion, modifier = Modifier.size(40.dp))
            Text("¿Qué tienes?", style = MaterialTheme.typography.headlineMedium)
        }
        Text(
            "Pega un teléfono, IBAN, enlace, email, IP, wallet o usuario y te digo qué es y con qué seguir. " +
                "También sirve para buscar una herramienta por su nombre.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Dato o herramienta") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FuenteDatos),
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            trailingIcon = {
                if (query.isNotEmpty()) {
                    TextButton(onClick = { onQuery("") }) { Text("Borrar") }
                } else {
                    TextButton(onClick = { clipboard.getText()?.text?.let { onQuery(it.trim()) } }) { Text("Pegar") }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * El único gesto de movimiento de la portada: el barrido del radar del icono
 * da una vuelta cuando se reconoce un dato (responde a lo que hace el
 * usuario; en reposo está quieto).
 */
@Composable
private fun BarridoRadar(activo: Boolean, modifier: Modifier = Modifier) {
    val angulo = remember { Animatable(-90f) }
    LaunchedEffect(activo) {
        if (activo) {
            angulo.snapTo(-90f)
            angulo.animateTo(270f, tween(900, easing = LinearOutSlowInEasing))
        }
    }
    val senal = Radar.senal
    val linea = Radar.linea
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2
        drawCircle(linea, r, c, style = Stroke(1.5.dp.toPx()))
        drawCircle(linea, r * 0.55f, c, style = Stroke(1.dp.toPx()))
        rotate(angulo.value, pivot = c) {
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, senal.copy(alpha = if (activo) 0.75f else 0.35f)), c),
                startAngle = -60f, sweepAngle = 60f, useCenter = true,
                topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2),
            )
            drawLine(senal, c, Offset(c.x + r, c.y), strokeWidth = 1.5.dp.toPx())
        }
        drawCircle(senal, 2.5.dp.toPx(), c)
    }
}

@Composable
private fun TarjetaDeteccion(d: Deteccion, onAccion: (IdentifierDetector.Accion) -> Unit) {
    run {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
                .border(1.dp, Radar.senal.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(d.tipo, style = MaterialTheme.typography.titleLarge, color = Radar.senal, modifier = Modifier.weight(1f))
                when (d.estado) {
                    Estado.VALIDO -> Insignia("Válido", Radar.ok)
                    Estado.INVALIDO -> Insignia("Revisar", Radar.peligro)
                    Estado.NEUTRO -> Unit
                }
            }
            Text(
                d.valor,
                style = if (d.valor.length > 28) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                fontFamily = FuenteDatos,
            )
            if (d.datos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                    // Con letra grande (Ajustes › Tamaño de fuente) la columna fija partiría
                    // las etiquetas a media palabra: se apilan etiqueta y valor.
                    val apilar = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
                    d.datos.forEach { (k, v) ->
                        if (apilar) {
                            Column {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Row {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(132.dp))
                                Text(v, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = Radar.linea, modifier = Modifier.padding(vertical = 4.dp))
            d.acciones.forEachIndexed { i, a ->
                if (i == 0) {
                    Button(onClick = { onAccion(a) }, modifier = Modifier.fillMaxWidth()) { Text(a.texto + if (a.url != null) " (web)" else "") }
                } else {
                    TextButton(onClick = { onAccion(a) }, modifier = Modifier.fillMaxWidth()) {
                        Text(a.texto + if (a.url != null) " (web)" else "", modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            // Guardar el dato tal cual en el Historial del caso (sin consultar nada).
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val alcance = androidx.compose.runtime.rememberCoroutineScope()
            var guardado by remember(d.valor) { mutableStateOf(false) }
            TextButton(
                onClick = {
                    val texto = "${d.tipo}: ${d.valor}\n" + d.datos.joinToString("\n") { (k, v) -> "$k: $v" }
                    alcance.launch { com.apkinves.toolbox.data.CaseRepository(ctx).add("¿Qué tienes?", d.valor, d.tipo, texto) }
                    guardado = true
                },
                enabled = !guardado,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (guardado) "Guardado en el caso" else "Guardar en el caso", modifier = Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun Insignia(texto: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(texto, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

// ───────────────────────── Catálogo ─────────────────────────

@Composable
private fun RotuloSeccion(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

/**
 * Cabecera de categoría: banda con fondo propio y barra de color a la izquierda
 * (viva si está desplegada), título en negrita. Las herramientas de dentro van
 * sangradas y colgadas de una línea vertical, para que al desplegar varias no
 * se confunda qué es categoría y qué es herramienta.
 */
@Composable
private fun CabeceraCategoria(titulo: String, subtitulo: String, total: Int, abierta: Boolean, onClick: () -> Unit) {
    val barra = if (abierta) Radar.senal else MaterialTheme.colorScheme.outlineVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 6.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (abierta) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClickLabel = if (abierta) "plegar" else "desplegar", role = Role.Button, onClick = onClick)
            .semantics { heading(); stateDescription = if (abierta) "Desplegada" else "Plegada" }
            .drawBehind { drawRect(barra, size = androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height)) }
            .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("$subtitulo  ($total)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            painterResource(R.drawable.ic_chevron),
            contentDescription = null, // el estado ya lo anuncia la fila
            tint = if (abierta) Radar.senal else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(if (abierta) 180f else 0f),
        )
    }
}

@Composable
private fun FilaHerramienta(
    tool: ToolEntry,
    favorita: Boolean,
    onToolClick: (String) -> Unit,
    dentro: Boolean = false,
    ultima: Boolean = false,
    onFavorita: () -> Unit,
) {
    val guia = Radar.linea
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (dentro) Modifier.drawBehind {
                    // Línea que cuelga de la barra de la cabecera; en la última fila acaba a media altura.
                    val x = 13.dp.toPx() + 1.dp.toPx()
                    val fin = if (ultima) size.height / 2 else size.height
                    drawLine(guia, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, fin), strokeWidth = 2.dp.toPx())
                    drawLine(guia, androidx.compose.ui.geometry.Offset(x, size.height / 2), androidx.compose.ui.geometry.Offset(x + 10.dp.toPx(), size.height / 2), strokeWidth = 2.dp.toPx())
                } else Modifier,
            )
            .clickable(onClickLabel = "abrir", role = Role.Button) { onToolClick(tool.route) }
            .padding(start = if (dentro) 34.dp else 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(tool.title, style = MaterialTheme.typography.bodyLarge)
            Text(tool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onFavorita) {
            Icon(
                painterResource(if (favorita) R.drawable.ic_star_filled else R.drawable.ic_star_outline),
                contentDescription = if (favorita) "Quitar ${tool.title} de favoritas" else "Añadir ${tool.title} a favoritas",
                tint = if (favorita) Radar.aviso else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Pie(updateResult: UpdateResult?, onBuscar: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 28.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = Radar.linea, modifier = Modifier.padding(bottom = 16.dp))
        Text("INDAGA ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge)
        Text("Creado por Simal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val (estado, color) = when (val r = updateResult) {
            null -> "Buscando actualizaciones…" to MaterialTheme.colorScheme.onSurfaceVariant
            is UpdateResult.UpToDate -> "Estás al día: no hay versiones más nuevas." to MaterialTheme.colorScheme.onSurfaceVariant
            is UpdateResult.UpdateAvailable -> "Hay una versión nueva: ${r.release.tag_name}. Instálala desde el aviso de arriba." to Radar.senal
            is UpdateResult.Error -> "No se pudo comprobar si hay actualizaciones (${r.message}). Prueba de nuevo con conexión." to Radar.peligro
        }
        Text(estado, style = MaterialTheme.typography.labelSmall, color = color, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        if (updateResult != null) {
            TextButton(onClick = onBuscar) { Text("Buscar actualizaciones") }
        }
    }
}

// ───────────────────────── Actualización ─────────────────────────

private sealed class UpdateUiState {
    object Idle : UpdateUiState()
    data class Downloading(val progress: Float) : UpdateUiState()
    data class ReadyToInstall(val file: File) : UpdateUiState()
    data class Error(val message: String) : UpdateUiState()
}

@Composable
private fun UpdateBanner(update: UpdateResult.UpdateAvailable) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Versión ${update.release.tag_name} disponible",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            "Se instala encima de la actual sin perder tu historial.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        when (val s = state) {
            is UpdateUiState.Idle -> {
                Button(onClick = {
                    scope.launch {
                        ApkDownloader.download(context, update.apkUrl, "indaga_update.apk").collect { ds ->
                            state = when (ds) {
                                is DownloadState.Progress -> {
                                    val total = ds.totalBytes
                                    UpdateUiState.Downloading(if (total > 0) ds.bytesRead.toFloat() / total else 0f)
                                }
                                is DownloadState.Done -> UpdateUiState.ReadyToInstall(ds.file)
                                is DownloadState.Failed -> UpdateUiState.Error(ds.message)
                            }
                        }
                    }
                }) { Text("Actualizar") }
            }
            is UpdateUiState.Downloading -> {
                LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                Text("Descargando: ${(s.progress * 100).toInt()} %", style = MaterialTheme.typography.bodySmall)
            }
            is UpdateUiState.ReadyToInstall -> {
                if (!ApkInstaller.canInstallPackages(context)) {
                    Text("Antes, autoriza a Indaga a instalar apps (solo la primera vez).", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { ApkInstaller.requestInstallPermission(context) }) { Text("Autorizar instalación") }
                }
                Button(onClick = { ApkInstaller.install(context, s.file) }) { Text("Instalar ahora") }
            }
            is UpdateUiState.Error -> {
                Text(
                    "No se pudo descargar (${s.message}). Comprueba la conexión y vuelve a intentarlo.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(onClick = { state = UpdateUiState.Idle }) { Text("Reintentar") }
            }
        }
    }
}
