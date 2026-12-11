package com.apkinves.toolbox.features.cidr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.apkinves.toolbox.core.util.CidrCalculator
import com.apkinves.toolbox.ui.common.ResultBlock
import com.apkinves.toolbox.ui.common.ToolScreenScaffold

@Composable
fun CidrScreen() {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    // Cálculo local: se rehace al escribir en cuanto hay una máscara (/nn).
    androidx.compose.runtime.LaunchedEffect(input) {
        if (input.contains('/') && input.substringAfter('/').isNotBlank()) calcular(input) { result = it } else result = ""
    }

    ToolScreenScaffold(
        title = "Calculadora CIDR",
        inputLabel = "CIDR (ej: 192.168.1.0/24)",
        inputValue = input,
        onInputChange = { input = it },
        loading = false,
        runLabel = null,
        onRun = {
            calcular(input) { result = it }
        },
    ) {
        ResultBlock(result)
    }
}

private fun calcular(input: String, fijar: (String) -> Unit) {
    val r = CidrCalculator.calculate(input.trim())
    fijar(r.fold(
        onSuccess = {
            buildString {
                appendLine("Máscara: ${it.subnetMask}")
                appendLine("Red: ${it.networkAddress}")
                appendLine("Broadcast: ${it.broadcastAddress}")
                appendLine("Primer host: ${it.firstHost}")
                appendLine("Último host: ${it.lastHost}")
                appendLine("Total direcciones: ${it.totalHosts}")
                appendLine("Hosts usables: ${it.usableHosts}")
            }
        },
        onFailure = { com.apkinves.toolbox.core.util.MensajesError.de(it) },
    ))
}
