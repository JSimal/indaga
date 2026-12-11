package com.apkinves.toolbox.features.iban

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import com.apkinves.toolbox.core.net.BinLookupClient
import com.apkinves.toolbox.core.util.IbanCountryData
import com.apkinves.toolbox.core.util.Validators
import com.apkinves.toolbox.data.CaseRepository
import com.apkinves.toolbox.ui.common.ResultBlock
import com.apkinves.toolbox.ui.common.Veredicto
import kotlinx.coroutines.launch

@Composable
fun ValidatorsScreen() {
    // Dato traído desde «¿Qué tienes?»: va al campo que corresponda por su forma.
    val traido = remember { com.apkinves.toolbox.core.util.NavPrefill.tomar("validators") ?: "" }
    val traidoEsIban = traido.length > 14 && traido.take(2).all { it.isLetter() }
    val traidoEsId = !traidoEsIban && traido.any { it.isLetter() }
    var cardInput by remember { mutableStateOf(if (!traidoEsIban && !traidoEsId) traido else "") }

    var ibanInput by remember { mutableStateOf(if (traidoEsIban) traido else "") }
    var showIbanCountries by remember { mutableStateOf(false) }

    var idInput by remember { mutableStateOf(if (traidoEsId) traido else "") }

    var binInput by remember { mutableStateOf("") }
    var binResult by remember { mutableStateOf("") }
    var binLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val repo = remember { CaseRepository(context) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

        Text(
            "Las comprobaciones de tarjeta, IBAN y documento se hacen en el móvil mientras escribes, sin enviar nada. " +
                "Solo la consulta del BIN sale a Internet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Número de tarjeta", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = cardInput,
            onValueChange = { cardInput = it },
            label = { Text("Número de tarjeta") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = com.apkinves.toolbox.ui.theme.FuenteDatos),
            modifier = Modifier.fillMaxWidth(),
        )
        val digitosTarjeta = cardInput.filter { it.isDigit() }
        val tarjetaOk: Boolean? = if (digitosTarjeta.length < 12) null else Validators.luhnCheck(digitosTarjeta)
        Veredicto(
            tarjetaOk,
            if (tarjetaOk == true) "Pasa el algoritmo de Luhn (${digitosTarjeta.length} dígitos)" else "No pasa el algoritmo de Luhn: algún dígito está mal",
        )
        if (tarjetaOk == true && binInput.isBlank()) {
            TextButton(onClick = { binInput = digitosTarjeta.take(8) }) { Text("Consultar su emisor (BIN)") }
        }

        Text("BIN de tarjeta (entidad emisora)", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = binInput,
            onValueChange = { binInput = it },
            label = { Text("6-8 primeros dígitos") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                binLoading = true
                scope.launch {
                    val info = BinLookupClient.lookup(binInput.trim())
                    binResult = info.fold(
                        onSuccess = {
                            buildString {
                                appendLine("Esquema: ${it.scheme}   Tipo: ${it.type}")
                                if (it.brand.isNotBlank()) appendLine("Marca: ${it.brand}")
                                appendLine("País: ${it.country.name}")
                                if (it.bank.name.isNotBlank()) appendLine("Banco emisor: ${it.bank.name}")
                            }
                        },
                        onFailure = { com.apkinves.toolbox.core.util.MensajesError.de(it) },
                    )
                    binLoading = false
                    repo.add("BIN Checker", binInput.trim(), binResult.lineSequence().firstOrNull() ?: "", binResult)
                }
            },
            enabled = binInput.filter { it.isDigit() }.length >= 6 && !binLoading,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (binLoading) "Consultando…" else "Consultar emisor") }
        ResultBlock(binResult)

        Text("IBAN", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = ibanInput,
            onValueChange = { ibanInput = it },
            label = { Text("IBAN") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = com.apkinves.toolbox.ui.theme.FuenteDatos),
            modifier = Modifier.fillMaxWidth(),
        )
        val ibanLimpio = ibanInput.replace(" ", "").uppercase()
        if (ibanLimpio.length >= 15) {
            val r = Validators.validateIban(ibanLimpio)
            val pais = IbanCountryData.byCode(r.countryCode)?.country
            Veredicto(r.valid, r.message + (pais?.let { " ($it)" } ?: ""))
            if (r.valid && ibanLimpio.startsWith("ES") && ibanLimpio.length == 24) {
                ResultBlock(
                    "Código de entidad: ${ibanLimpio.substring(4, 8)}\n" +
                        "Oficina: ${ibanLimpio.substring(8, 12)}\n" +
                        "Dígitos de control: ${ibanLimpio.substring(12, 14)}\n" +
                        "Cuenta: ${ibanLimpio.substring(14)}",
                )
            }
        }
        TextButton(onClick = { showIbanCountries = !showIbanCountries }) {
            Text(if (showIbanCountries) "Ocultar países y longitudes de IBAN" else "Ver países y longitudes de IBAN")
        }
        if (showIbanCountries) {
            ResultBlock(IbanCountryData.COUNTRIES.joinToString("\n") { "${it.code}  ${it.country} — ${it.length} caracteres" })
        }

        Text("NIF / NIE / CIF español", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = idInput,
            onValueChange = { idInput = it },
            label = { Text("Documento") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = com.apkinves.toolbox.ui.theme.FuenteDatos),
            modifier = Modifier.fillMaxWidth(),
        )
        if (idInput.trim().length >= 9) {
            val r = Validators.validateSpanishId(idInput)
            Veredicto(r.valid, if (r.type == "Desconocido") r.message else "${r.type}: ${r.message}")
        }
    }
}
