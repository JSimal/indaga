package com.apkinves.toolbox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.data.CaseEntry
import com.apkinves.toolbox.ui.theme.FuenteDatos
import com.apkinves.toolbox.ui.theme.Radar
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())

/**
 * «Caso activo» en la portada: cuántas consultas lleva el caso y las tres
 * últimas, para retomar sin buscar. Sin entradas no se dibuja.
 */
@Composable
fun CasoActivo(entradas: List<CaseEntry>, onAbrirCaso: () -> Unit, onAbrirEntrada: (CaseEntry) -> Unit) {
    if (entradas.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
            .border(1.dp, Radar.linea, MaterialTheme.shapes.medium)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Caso activo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Text(
                if (entradas.size == 1) "1 consulta" else "${entradas.size} consultas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        entradas.take(3).forEach { e ->
            Column(
                modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "abrir") { onAbrirEntrada(e) }.padding(vertical = 4.dp),
            ) {
                Text(e.target, style = MaterialTheme.typography.bodyMedium, fontFamily = FuenteDatos, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${e.tool} · ${HORA.format(Instant.ofEpochMilli(e.timestamp))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onAbrirCaso, modifier = Modifier.align(Alignment.End)) { Text("Ver el caso") }
    }
}
