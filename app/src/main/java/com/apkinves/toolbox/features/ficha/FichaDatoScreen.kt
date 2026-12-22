package com.apkinves.toolbox.features.ficha

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.core.ficha.Bloque
import com.apkinves.toolbox.core.ficha.FichaDato
import com.apkinves.toolbox.core.util.IdentifierDetector
import com.apkinves.toolbox.core.util.NavPrefill
import com.apkinves.toolbox.data.CaseRepository
import com.apkinves.toolbox.ui.theme.FuenteDatos
import com.apkinves.toolbox.ui.theme.Radar

/** Fichas ya consultadas en esta sesión: girar la pantalla o volver atrás no repite consultas ni guarda dos veces. */
private object FichasEnMemoria {
    val resultados = mutableMapOf<String, List<List<Bloque>>>()
    val guardadas = mutableSetOf<String>()
}

/** Ruta de navegación de la ficha de un dato. */
fun rutaFicha(valor: String): String = "ficha/" + Uri.encode(valor.trim())

@Composable
fun FichaDatoScreen(valor: String, onAbrirRuta: (String) -> Unit) {
    val context = LocalContext.current
    val detecciones = remember(valor) { IdentifierDetector.detectar(valor) }
    var bloques by remember(valor) { mutableStateOf(FichasEnMemoria.resultados[valor]) }
    var guardado by remember(valor) { mutableStateOf(valor in FichasEnMemoria.guardadas) }

    LaunchedEffect(valor) {
        if (bloques == null && detecciones.isNotEmpty()) {
            val r = detecciones.map { FichaDato.consultar(it) }
            FichasEnMemoria.resultados[valor] = r
            bloques = r
        }
        val r = bloques
        if (r != null && valor !in FichasEnMemoria.guardadas) {
            val texto = detecciones.zip(r).joinToString("\n\n") { (d, b) -> FichaDato.textoParaCaso(d, b) }
            CaseRepository(context).add("Ficha del dato", valor.trim(), detecciones.joinToString(", ") { it.tipo }, texto)
            FichasEnMemoria.guardadas += valor
            guardado = true
        }
    }

    FichaContenido(
        detecciones = detecciones,
        bloques = bloques,
        guardado = guardado,
        onPivote = { onAbrirRuta(rutaFicha(it)) },
        onAccion = { a ->
            when {
                a.url != null -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.url))) }
                a.ruta != null -> {
                    a.prefill?.let { NavPrefill.dejar(a.ruta, it) }
                    onAbrirRuta(a.ruta)
                }
            }
        },
    )
}

/** Lo que se dibuja, separado de las consultas para poder verlo en capturas sin red. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FichaContenido(
    detecciones: List<IdentifierDetector.Deteccion>,
    bloques: List<List<Bloque>>?,
    guardado: Boolean,
    onPivote: (String) -> Unit,
    onAccion: (IdentifierDetector.Accion) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (detecciones.isEmpty()) {
            Text("No reconozco ese dato.", style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        Text(
            when {
                bloques == null -> "Consultando fuentes públicas…"
                guardado -> "Guardado en el caso. Solo fuentes de terceros: el objetivo no recibe ninguna visita."
                else -> "Solo fuentes de terceros: el objetivo no recibe ninguna visita."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (bloques == null) Radar.senal else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        detecciones.forEachIndexed { i, d ->
            if (i > 0) HorizontalDivider(color = Radar.linea, modifier = Modifier.padding(vertical = 8.dp))
            Text(d.tipo, style = MaterialTheme.typography.titleLarge, color = Radar.senal, modifier = Modifier.semantics { heading() })
            Text(d.valor, style = MaterialTheme.typography.bodyLarge, fontFamily = FuenteDatos)

            bloques?.getOrNull(i)?.drop(1)?.forEach { b -> TarjetaBloque(b, onPivote) }
            if (bloques != null && bloques.getOrNull(i)?.size == 1) {
                d.datos.takeIf { it.isNotEmpty() }?.let { TarjetaBloque(Bloque("Qué es", it), onPivote) }
            }

            if (d.acciones.isNotEmpty()) {
                Text("Más a fondo", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    d.acciones.forEach { a ->
                        OutlinedButton(onClick = { onAccion(a) }) { Text(a.texto + if (a.url != null) " (web)" else "") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaBloque(b: Bloque, onPivote: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
            .border(1.dp, Radar.linea, MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(b.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        b.error?.let { Text("No se ha podido consultar: $it", style = MaterialTheme.typography.bodySmall, color = Radar.peligro) }
        b.filas.forEach { (k, v) ->
            Row {
                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(120.dp))
                Text(v, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
        if (b.pivotes.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                b.pivotes.forEach { p -> AssistChip(onClick = { onPivote(p) }, label = { Text("Ficha de $p", fontFamily = FuenteDatos) }) }
            }
        }
    }
}
