package com.apkinves.toolbox.features.time

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.core.util.Horas
import com.apkinves.toolbox.ui.common.ResultBlock
import com.apkinves.toolbox.ui.theme.FuenteDatos
import com.apkinves.toolbox.ui.theme.Radar
import java.time.Instant
import java.time.ZoneId

@Composable
fun TimeScreen() {
    var entrada by remember { mutableStateOf("") }
    var zona by remember { mutableStateOf(Horas.MADRID) }
    var desde by remember { mutableStateOf("") }
    var hasta by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Para pedir datos de una IP o un acceso la hora tiene que ir exacta y con su zona. " +
                "Escribe un timestamp Unix, una fecha ISO o una fecha y hora tal como la tengas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = entrada,
            onValueChange = { entrada = it },
            label = { Text("Hora (1735689600, 29/03/2026 02:30…)") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FuenteDatos),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Si no lleva zona, está en:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ElegirZona(zona) { zona = it }
        TextButton(onClick = { entrada = (System.currentTimeMillis() / 1000).toString() }) { Text("Usar la hora de ahora") }

        if (entrada.isNotBlank()) {
            val r = Horas.interpretar(entrada, zona)
            if (r == null) {
                Text(
                    "No reconozco ese formato. Prueba con 1735689600, 2026-03-29T01:30:00Z o 29/03/2026 02:30.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Radar.peligro,
                )
            } else {
                r.aviso?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Radar.aviso) }
                ResultBlock(Horas.informe(r))
            }
        }

        Text("Tiempo entre dos horas", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
        OutlinedTextField(value = desde, onValueChange = { desde = it }, label = { Text("Desde") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = hasta, onValueChange = { hasta = it }, label = { Text("Hasta (vacío = ahora)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (desde.isNotBlank()) {
            val a = Horas.interpretar(desde, zona)
            val b = if (hasta.isBlank()) Horas.Resultado(Instant.now()) else Horas.interpretar(hasta, zona)
            if (a == null || b == null) {
                Text("Revisa el formato de las dos horas.", style = MaterialTheme.typography.bodyMedium, color = Radar.peligro)
            } else {
                ResultBlock(Horas.diferencia(a.instante, b.instante))
            }
        }
    }
}

@Composable
private fun ElegirZona(actual: ZoneId, onElegir: (ZoneId) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Horas.MADRID to "Península", Horas.CANARIAS to "Canarias", Horas.UTC to "UTC").forEach { (z, t) ->
            FilterChip(selected = actual == z, onClick = { onElegir(z) }, label = { Text(t) })
        }
    }
}
