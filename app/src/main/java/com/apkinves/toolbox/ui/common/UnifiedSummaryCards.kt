package com.apkinves.toolbox.ui.common

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apkinves.toolbox.core.net.DomainAvailabilityChecker
import com.apkinves.toolbox.core.unified.UnifiedReport
import com.apkinves.toolbox.core.util.DorkGenerator
import com.apkinves.toolbox.core.util.NavPrefill
import com.apkinves.toolbox.core.util.ScamCheckLinks
import com.apkinves.toolbox.ui.theme.CyberColors

@Composable
fun UnifiedSummaryCards(
    r: UnifiedReport,
    onOpenRss: (() -> Unit)? = null,
    onOpenCve: (() -> Unit)? = null,
    onPivotToIp: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
    InfoCard(title = "Resumen rápido") {
        val hostingLabel = r.hostingPattern
            ?: r.ipInfo?.org?.ifBlank { r.ipInfo.isp }?.ifBlank { null }
        InfoRow("Hosting", hostingLabel ?: "Sin datos")
        InfoRow("Registrador del dominio", r.rdap?.registrar ?: "Sin datos")
        val nsCandidates = r.rdap?.nameservers?.takeIf { it.isNotEmpty() }
            ?: r.dnsRecords[com.apkinves.toolbox.core.net.DnsClient.RecordType.NS]?.map { it.value }
        val dnsProvider = nsCandidates?.firstOrNull()?.let { ns ->
            val parts = ns.trim('.').split(".")
            if (parts.size >= 2) parts.takeLast(2).joinToString(".") else ns
        }
        InfoRow("Proveedor DNS", dnsProvider ?: "Sin datos")
    }

    InfoCard(title = "Registro del dominio/IP") {
        val rdap = r.rdap
        if (rdap == null) {
            Text("No se pudo obtener información estructurada (puede seguir disponible en el WHOIS en crudo).", style = MaterialTheme.typography.bodySmall)
        } else {
            InfoRow("Registrador", rdap.registrar)
            InfoRow("Nombre/Handle", rdap.name ?: rdap.handle)
            InfoRow("País", rdap.country)
            InfoRow("Fecha de alta", rdap.registeredDate?.take(10))
            InfoRow("Fecha de expiración", rdap.expiresDate?.take(10))
            InfoRow("Última modificación", rdap.lastChangedDate?.take(10))
            if (rdap.statuses.isNotEmpty()) InfoRow("Estado", rdap.statuses.joinToString(", "))
            if (rdap.nameservers.isNotEmpty()) InfoRow("Servidores DNS", rdap.nameservers.joinToString("\n"))
        }
    }

    InfoCard(title = "Hosting y red") {
        val info = r.ipInfo
        if (info == null) {
            Text(
                r.ipInfoError ?: "Sin datos de IP disponibles.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberColors.NeonAmber,
            )
        } else {
            if (r.hostingPattern != null) {
                Text("Plataforma detectada: ${r.hostingPattern}", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonGreen, fontWeight = FontWeight.Bold)
            }
            InfoRow("IP", info.query)
            InfoRow("Organización / hosting", info.org.ifBlank { info.isp })
            InfoRow("ISP", info.isp)
            r.asnInfo?.let { InfoRow("ASN", "AS${it.asn}${it.name?.let { n -> " — $n" } ?: ""}") }
            InfoRow("País", "${info.country} (${info.countryCode})")
            InfoRow("Ciudad", info.city)
            InfoRow("Código postal", info.zip)
            if (info.lat != 0.0 || info.lon != 0.0) InfoRow("Coordenadas", "${info.lat}, ${info.lon}")
            InfoRow("Zona horaria", info.timezone)
            InfoRow("DNS inverso (PTR)", r.reverseDns)
            val flags = buildList {
                if (info.proxy) add("VPN/Proxy detectado")
                if (info.hosting) add("IP de datacenter/hosting")
                if (info.mobile) add("Red móvil")
            }
            if (flags.isNotEmpty()) {
                Text(flags.joinToString("  •  "), style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonAmber, fontWeight = FontWeight.Bold)
            } else {
                Text("Sin indicios de VPN/proxy/hosting.", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonGreen)
            }
            if (onPivotToIp != null && r.kind == com.apkinves.toolbox.core.unified.InputKind.DOMAIN && info.query.isNotBlank()) {
                Button(onClick = { onPivotToIp(info.query) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Pivotar: analizar esta IP (${info.query})")
                }
            }
        }
    }

    r.internetDb?.let { db ->
        InfoCard(title = "Shodan InternetDB") {
            Text(
                "Puertos y servicios vistos en escaneos pasivos de Shodan (puede incluir cosas que ya no estén activas).",
                style = MaterialTheme.typography.bodySmall,
            )
            if (db.ports.isNotEmpty()) InfoRow("Puertos vistos por Shodan", db.ports.joinToString(", "))
            if (db.hostnames.isNotEmpty()) InfoRow("Hostnames asociados", db.hostnames.joinToString("\n"))
            if (db.cpes.isNotEmpty()) InfoRow("CPEs (software identificado)", db.cpes.joinToString("\n"))
            if (db.vulns.isNotEmpty()) {
                Text(
                    "⚠ CVEs conocidas asociadas a esta IP: ${db.vulns.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberColors.NeonRed,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (db.tags.isNotEmpty()) InfoRow("Tags", db.tags.joinToString(", "))
            if (db.ports.isEmpty() && db.hostnames.isEmpty() && db.vulns.isEmpty() && db.tags.isEmpty()) {
                Text("Shodan no tiene datos adicionales para esta IP.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (r.dnsRecords.isNotEmpty()) {
        InfoCard(title = "Registros DNS") {
            r.dnsRecords.forEach { (type, records) ->
                InfoRow(type.name, if (records.isEmpty()) "(sin registros)" else records.joinToString("\n") { it.value })
            }
        }
    }

    InfoCard(title = "Puertos comunes") {
        val open = r.openPorts.filter { it.open }
        if (open.isEmpty()) {
            Text("Ninguno de los puertos comunes está abierto.", style = MaterialTheme.typography.bodySmall)
        } else {
            open.forEach { p ->
                val banner = r.portBanners[p.port]
                Text("${p.port}/tcp — ${p.service}", style = MaterialTheme.typography.bodySmall)
                if (banner != null) {
                    Text("  → $banner", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    InfoCard(title = "Reputación y certificado") {
        when (r.phishingMatch) {
            true -> Text("⚠ Este dominio aparece en el feed de phishing activo de OpenPhish.", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonRed, fontWeight = FontWeight.Bold)
            false -> Text("No aparece en el feed de phishing de OpenPhish (no garantiza que sea seguro).", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonGreen)
            null -> {}
        }

        val certs = r.sslCerts
        if (certs.isNullOrEmpty()) {
            Text("Sin certificado SSL detectado en el puerto 443.", style = MaterialTheme.typography.bodySmall)
        } else {
            val cert = certs.first()
            InfoRow("Sujeto", cert.subject)
            InfoRow("Emisor", cert.issuer)
            InfoRow("Válido", "${cert.validFrom} → ${cert.validTo}")
            val expiryColor = when {
                cert.daysUntilExpiry < 0 -> CyberColors.NeonRed
                cert.daysUntilExpiry < 30 -> CyberColors.NeonAmber
                else -> CyberColors.NeonGreen
            }
            Text(
                if (cert.daysUntilExpiry < 0) "⚠ Certificado caducado" else "Caduca en ${cert.daysUntilExpiry} días",
                style = MaterialTheme.typography.bodySmall,
                color = expiryColor,
                fontWeight = FontWeight.Bold,
            )
        }

        val listedIn = r.blacklistResults.filter { it.listed }
        if (listedIn.isNotEmpty()) {
            Text("⚠ En listas negras: ${listedIn.joinToString(", ") { it.zone }}", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonRed, fontWeight = FontWeight.Bold)
        } else if (r.blacklistResults.isNotEmpty()) {
            Text("No aparece en ninguna lista negra comprobada.", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonGreen)
        }

        r.uptime?.let {
            val color = if (it.up) CyberColors.NeonGreen else CyberColors.NeonRed
            Text(
                if (it.up) "✓ Disponible (${it.statusCode}, ${it.rttMs} ms)" else "✗ No responde correctamente (${it.statusCode})",
                style = MaterialTheme.typography.bodySmall,
                color = color,
            )
        }
    }

    if (r.subdomains.isNotEmpty() || r.techReport != null) {
        InfoCard(title = "Subdominios y tecnologías") {
            if (r.subdomains.isNotEmpty()) InfoRow("Subdominios (${r.subdomains.size})", r.subdomains.take(20).joinToString("\n"))
            r.techReport?.let { tech ->
                InfoRow("Servidor", tech.server)
                if (tech.detected.isNotEmpty()) InfoRow("Tecnologías detectadas", tech.detected.joinToString(", "))
            }
        }
    }

    if (r.emailSecurity != null || r.robotsTxt != null || r.sitemapFound != null) {
        InfoCard(title = "Email y ficheros públicos") {
            r.emailSecurity?.let { email ->
                Text("Nota de seguridad de email: ${email.grade}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                InfoRow("SPF", email.spfRecord)
                InfoRow("DMARC", email.dmarcRecord)
            }
            r.sitemapFound?.let { InfoRow("sitemap.xml", if (it) "Encontrado" else "No encontrado") }
            r.robotsTxt?.let { InfoRow("robots.txt", it.take(300)) }
        }
    }

    r.metaReport?.let { meta ->
        if (meta.title != null || meta.tags.isNotEmpty()) {
            InfoCard(title = "Meta tags / Open Graph") {
                InfoRow("Título", meta.title)
                meta.tags.forEach { (k, v) -> InfoRow(k, v) }
            }
        }
    }

    if (r.redirectHops.size > 1) {
        InfoCard(title = "Redirecciones") {
            Text(r.redirectHops.joinToString("\n") { "[${it.statusCode}] ${it.url}" }, style = MaterialTheme.typography.bodySmall)
        }
    }

    r.waybackSnapshot?.let {
        InfoCard(title = "Wayback Machine") {
            InfoRow("Copia archivada más cercana", it.timestamp)
            InfoRow("Estado HTTP original", it.status)
        }
    }

    if (r.kind == com.apkinves.toolbox.core.unified.InputKind.DOMAIN) FiltracionesCard(r.target)

    if (r.kind == com.apkinves.toolbox.core.unified.InputKind.DOMAIN) {
        InfoCard(title = "Dominios parecidos (typosquatting)") {
            if (r.typosquatRegistered.isEmpty()) {
                Text("Ninguna variante evidente del nombre está registrada (buena señal).", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonGreen)
            } else {
                Text("⚠ Ya están registradas:", style = MaterialTheme.typography.bodySmall, color = CyberColors.NeonAmber, fontWeight = FontWeight.Bold)
                r.typosquatRegistered.forEach { Text("  ${it.domain}", style = MaterialTheme.typography.bodySmall) }
            }
        }

        InfoCard(title = "Verificar fraude/scam") {
            Text(
                "Ninguno tiene API gratuita: se abren en el navegador con el dominio ya puesto.",
                style = MaterialTheme.typography.bodySmall,
            )
            ScamCheckLinks.SITES.forEach { site ->
                Button(onClick = { openUrl(ScamCheckLinks.urlFor(site, r.target)) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (site.directLookup) "Comprobar en ${site.label}" else "Buscar en ${site.label} (no garantizado)")
                }
            }
        }

        r.securityHeaders?.let { headers ->
            InfoCard(title = "Cabeceras de seguridad HTTP") {
                Text("${headers.presentCount}/6 presentes", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                InfoRow("Strict-Transport-Security", headers.hsts ?: "ausente")
                InfoRow("Content-Security-Policy", headers.csp ?: "ausente")
                InfoRow("X-Content-Type-Options", headers.xContentTypeOptions ?: "ausente")
                InfoRow("X-Frame-Options", headers.xFrameOptions ?: "ausente")
                InfoRow("Referrer-Policy", headers.referrerPolicy ?: "ausente")
                InfoRow("Permissions-Policy", headers.permissionsPolicy ?: "ausente")
            }
        }

        if (r.domainAvailability.isNotEmpty()) {
            InfoCard(title = "Disponibilidad en otros TLD") {
                r.domainAvailability.forEach { tld ->
                    val (label, color) = when (tld.status) {
                        DomainAvailabilityChecker.Status.REGISTRADO -> "registrado" to CyberColors.NeonAmber
                        DomainAvailabilityChecker.Status.PROBABLEMENTE_LIBRE -> "probablemente libre" to CyberColors.NeonGreen
                        DomainAvailabilityChecker.Status.DESCONOCIDO -> "no verificado" to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(".${tld.tld} — $label", style = MaterialTheme.typography.bodySmall, color = color)
                }
            }
        }

        InfoCard(title = "Búsquedas avanzadas (Dorks)") {
            Text("Reconocimiento pasivo, ordenado de mayor a menor interés investigativo.", style = MaterialTheme.typography.bodySmall)
            DorkGenerator.forDomain(r.target).take(6).forEach { dork ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("${dork.risk.name} — ${dork.label}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { openUrl(DorkGenerator.googleUrl(dork.query)) }) { Text("Google") }
                        Button(onClick = { openUrl(DorkGenerator.bingUrl(dork.query)) }) { Text("Bing") }
                    }
                }
            }
        }

        if (onOpenRss != null || onOpenCve != null) {
            InfoCard(title = "Seguir investigando") {
                if (onOpenRss != null) {
                    Button(onClick = { NavPrefill.rssUrl = r.target; onOpenRss() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ver feeds RSS/Atom de este sitio")
                    }
                }
                if (onOpenCve != null) {
                    val firstTech = r.techReport?.detected?.firstOrNull()
                    Button(
                        onClick = { NavPrefill.cveKeyword = firstTech ?: r.target; onOpenCve() },
                        enabled = firstTech != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (firstTech != null) "Buscar CVEs de \"$firstTech\"" else "Buscar CVEs (sin tecnología detectada)")
                    }
                }
            }
        }
    }
}

@Composable
fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
fun InfoRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}
