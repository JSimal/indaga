package com.apkinves.toolbox.features.chuletas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.toggleable
import com.apkinves.toolbox.core.util.NavPrefill
import com.apkinves.toolbox.data.AccionChuleta
import com.apkinves.toolbox.data.Chuleta
import com.apkinves.toolbox.data.ChuletasRepository
import com.apkinves.toolbox.ui.theme.Radar

/**
 * Chuletas por tipo de delito. Lista → chuleta con sus secciones; cada paso
 * se puede marcar como hecho mientras se toma la denuncia (solo en memoria:
 * no se guarda nada del caso) y algunos abren la herramienta adecuada.
 */
@Composable
fun ChuletasScreen(inicial: String? = null, onAbrirHerramienta: (String) -> Unit = {}) {
    val context = LocalContext.current
    val repo = remember { ChuletasRepository(context) }
    var datos by remember { mutableStateOf(repo.cargarLocal()) }
    var abierta by rememberSaveable { mutableStateOf(inicial) }
    val hechos = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(Unit) { repo.actualizarDesdeRed(datos)?.let { datos = it } }

    fun abrir(a: AccionChuleta) {
        if (a.valor.isNotBlank()) NavPrefill.dejar(a.ruta, a.valor)
        onAbrirHerramienta(a.ruta)
    }

    val chuleta = datos.chuletas.firstOrNull { it.id == abierta }
    if (chuleta != null) {
        BackHandler { abierta = null }
        Ficha(chuleta, hechos, onVolver = { abierta = null }, onAccion = ::abrir)
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Qué preguntar, qué hacer ya y qué conservar según el tipo de delito. Ve marcando los pasos mientras tomas la denuncia.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        var filtro by rememberSaveable { mutableStateOf("") }
        OutlinedTextField(
            value = filtro,
            onValueChange = { filtro = it },
            label = { Text("Buscar (bizum, sextorsión, SIM…)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val q = filtro.trim().lowercase()
        val visibles = datos.chuletas.filter { q.isEmpty() || it.titulo.lowercase().contains(q) || it.resumen.lowercase().contains(q) }
        if (visibles.isEmpty()) {
            Text("Ninguna chuleta contiene «$filtro».", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        visibles.forEach { c ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "abrir", role = Role.Button) { abierta = c.id },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(c.titulo, style = MaterialTheme.typography.titleMedium)
                    if (c.resumen.isNotBlank()) {
                        Text(c.resumen, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    EstadoRevision(c)
                }
            }
        }
        if (datos.aviso.isNotBlank()) {
            Text(datos.aviso, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EstadoRevision(c: Chuleta) {
    val (color, texto) = if (c.esBorrador) Radar.aviso to "Borrador sin revisar: compruébalo con tu unidad"
    else Radar.ok to "Revisada el ${c.revisada.split("-").reversed().joinToString("/")}"
    Text(texto, style = MaterialTheme.typography.labelLarge, color = color)
}

@Composable
private fun Ficha(
    c: Chuleta,
    hechos: MutableMap<String, Boolean>,
    onVolver: () -> Unit,
    onAccion: (AccionChuleta) -> Unit,
) {
    val total = c.secciones.sumOf { it.pasos.size }
    val marcados = c.secciones.withIndex().sumOf { (i, s) -> s.pasos.indices.count { hechos["${c.id}/$i/$it"] == true } }
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = onVolver, contentPadding = PaddingValues(0.dp)) { Text("Todas las chuletas") }
        Text(c.titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        EstadoRevision(c)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$marcados de $total pasos hechos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (marcados > 0) {
                TextButton(onClick = { hechos.keys.filter { it.startsWith("${c.id}/") }.forEach { hechos.remove(it) } }) { Text("Desmarcar todo") }
            }
        }
        c.secciones.forEachIndexed { i, s ->
            Text(s.titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp).semantics { heading() })
            s.pasos.forEachIndexed { j, p ->
                val clave = "${c.id}/$i/$j"
                val hecho = hechos[clave] == true
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth().toggleable(value = hecho, role = Role.Checkbox) { hechos[clave] = it },
                        ) {
                            Checkbox(checked = hecho, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                            Column(Modifier.weight(1f).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    p.texto,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (hecho) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                )
                                if (p.detalle.isNotBlank()) {
                                    Text(p.detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        p.accion?.let { a ->
                            TextButton(onClick = { onAccion(a) }, modifier = Modifier.padding(start = 40.dp)) { Text(a.texto) }
                        }
                    }
                }
            }
        }
    }
}
