package com.apkinves.toolbox.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.ui.theme.CyberColors

/**
 * Aviso de OPSEC para las herramientas que llegan a servidores del objetivo
 * (sus puertos, su certificado, su web, el enlace que ha mandado…) y no solo
 * a terceros (RDAP, crt.sh, Google DNS…). El dueño de esos servidores ve la
 * IP de quien conecta en sus registros. [contacto] dice qué se toca en cada
 * pantalla; [sinProxy] es para lo que no puede ir por el proxy (ping, traceroute).
 */
@Composable
fun OpsecWarning(
    modifier: Modifier = Modifier,
    sinProxy: Boolean = false,
    contacto: String = "esta consulta se conecta a servidores del objetivo (sus puertos, su certificado, su web)",
    extra: String? = null,
) {
    val proxy = com.apkinves.toolbox.ui.ProxyPreference
    val texto = when {
        proxy.enabled && sinProxy ->
            "⚠ OPSEC: $contacto y no puede ir por el proxy: llega con la IP real de este móvil aunque tengas el proxy activado."
        proxy.enabled ->
            "OPSEC: $contacto. Sale por el proxy de Ajustes (${proxy.host}:${proxy.port}): ve la IP del proxy, no la de este móvil."
        else ->
            "⚠ OPSEC: $contacto desde la IP real de este móvil, y su dueño puede verla en sus registros. " +
                "Puedes sacarla por un proxy o Tor en Ajustes."
    } + (extra?.let { " $it" } ?: "")
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberColors.NeonAmber.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, CyberColors.NeonAmber.copy(alpha = 0.4f)),
    ) {
        Row(modifier = Modifier.padding(10.dp)) {
            Text(
                texto,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
