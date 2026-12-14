package com.apkinves.toolbox.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@Composable
fun ToolScreenScaffold(
    title: String,
    inputLabel: String,
    inputValue: String,
    onInputChange: (String) -> Unit,
    onRun: () -> Unit,
    loading: Boolean,
    runEnabled: Boolean = inputValue.isNotBlank(),
    /** Texto del botón; null = sin botón (cálculos locales que se rehacen al escribir). */
    runLabel: String? = "Consultar",
    extraControls: @Composable (() -> Unit)? = null,
    error: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // El nombre de la herramienta ya está en la barra superior: no se repite aquí.
        OutlinedTextField(
            value = inputValue,
            onValueChange = onInputChange,
            label = { Text(inputLabel) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        extraControls?.invoke()
        if (runLabel != null) {
            Button(onClick = onRun, enabled = runEnabled && !loading, modifier = Modifier.fillMaxWidth()) {
                Text(if (loading) "Consultando…" else runLabel)
            }
        }
        if (loading) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        if (!error.isNullOrBlank()) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        content()
    }
}

/**
 * Bloque de resultados en bruto: texto en la fuente de datos (se copia y
 * compara carácter a carácter) sobre una superficie un punto más alta, con
 * borde fino. Se puede seleccionar un trozo o copiarlo entero con «Copiar»
 * para pegarlo en un atestado o un oficio.
 */
@Composable
fun ResultBlock(text: String) {
    if (text.isBlank()) return
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var copiado by androidx.compose.runtime.remember(text) { androidx.compose.runtime.mutableStateOf(false) }
    Card(
        // Región viva: TalkBack lee el resultado cuando llega (las consultas son asíncronas).
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            androidx.compose.foundation.text.selection.SelectionContainer {
                Text(
                    text = text,
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp),
                    fontFamily = com.apkinves.toolbox.ui.theme.FuenteDatos,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(modifier = Modifier.fillMaxWidth().padding(end = 4.dp), horizontalArrangement = Arrangement.End) {
                androidx.compose.material3.TextButton(onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(text))
                    copiado = true
                }) { Text(if (copiado) "Copiado" else "Copiar") }
            }
        }
    }
}

/**
 * Veredicto de una comprobación local (IBAN, NIF, tarjeta…): punto de color
 * y frase. `ok = null` → todavía no hay nada que juzgar (no se pinta).
 */
@Composable
fun Veredicto(ok: Boolean?, texto: String) {
    if (ok == null || texto.isBlank()) return
    val color = if (ok) com.apkinves.toolbox.ui.theme.Radar.ok else com.apkinves.toolbox.ui.theme.Radar.peligro
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(texto, style = MaterialTheme.typography.bodyMedium, color = color)
        }
    }
}
