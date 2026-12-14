package com.apkinves.toolbox.features.wallet

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.core.net.WalletClient
import com.apkinves.toolbox.core.util.MensajesError
import com.apkinves.toolbox.core.util.NavPrefill
import com.apkinves.toolbox.data.CaseRepository
import com.apkinves.toolbox.ui.common.ResultBlock
import com.apkinves.toolbox.ui.theme.FuenteDatos
import com.apkinves.toolbox.ui.theme.Radar
import kotlinx.coroutines.launch

@Composable
fun WalletScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { CaseRepository(context) }
    var direccion by remember { mutableStateOf(NavPrefill.tomar("wallet") ?: "") }
    var cargando by remember { mutableStateOf(false) }
    var resumen by remember { mutableStateOf<WalletClient.Resumen?>(null) }
    var error by remember { mutableStateOf("") }
    var guardado by remember { mutableStateOf(false) }
    val red = WalletClient.red(direccion.trim())

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Saldo, movimientos y fechas de una dirección de Bitcoin, Ethereum, TRON o TON, según su explorador público. " +
                "La consulta sale a Internet con la IP de este móvil (o por el proxy de Ajustes).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = direccion,
            onValueChange = { direccion = it; resumen = null; error = ""; guardado = false },
            label = { Text("Dirección") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FuenteDatos),
            modifier = Modifier.fillMaxWidth(),
        )
        if (direccion.isNotBlank()) {
            Text(
                red?.let { "Red (por el formato): ${it.nombre}" } ?: "No parece una dirección de BTC, Ethereum, TRON o TON.",
                style = MaterialTheme.typography.bodySmall,
                color = if (red == null) Radar.peligro else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = {
                cargando = true; error = ""; resumen = null
                scope.launch {
                    WalletClient.consultar(direccion).fold(
                        onSuccess = { resumen = it },
                        onFailure = { error = MensajesError.de(it) },
                    )
                    cargando = false
                }
            },
            enabled = red != null && !cargando,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (cargando) "Consultando…" else "Consultar") }
        if (error.isNotBlank()) Text(error, style = MaterialTheme.typography.bodyMedium, color = Radar.peligro)

        resumen?.let { r ->
            val texto = "${r.red.nombre} · ${direccion.trim()}\n" + r.filas.joinToString("\n") { (k, v) -> "$k: $v" }
            ResultBlock(texto)
            Text(
                "Datos del explorador en el momento de la consulta. Una etiqueta o nombre del explorador es información de terceros, no una identificación.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.explorador))) } },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Ver movimientos en el explorador") }
            TextButton(onClick = {
                scope.launch { repo.add("Consulta de wallet", direccion.trim(), "${r.red.nombre}: ${r.filas.firstOrNull()?.second ?: ""}", texto) }
                guardado = true
            }, enabled = !guardado) { Text(if (guardado) "Guardado en el caso" else "Guardar en el caso") }
        }
    }
}
