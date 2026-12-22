package com.apkinves.toolbox.core.ficha

import com.apkinves.toolbox.core.net.DnsClient
import com.apkinves.toolbox.core.net.FiltracionesClient
import com.apkinves.toolbox.core.net.InternetDbClient
import com.apkinves.toolbox.core.net.IpInfo
import com.apkinves.toolbox.core.net.IpInfoClient
import com.apkinves.toolbox.core.net.RdapClient
import com.apkinves.toolbox.core.net.RdapSummary
import com.apkinves.toolbox.core.net.WalletClient
import com.apkinves.toolbox.core.util.IdentifierDetector
import com.apkinves.toolbox.core.util.MensajesError
import java.text.NumberFormat
import java.util.Locale

/** Un bloque de la ficha: filas «etiqueta → valor», datos con los que seguir tirando del hilo y, si falló, por qué. */
data class Bloque(val titulo: String, val filas: List<Pair<String, String>>, val pivotes: List<String> = emptyList(), val error: String? = null)

/** Fuentes de la ficha. Todas de terceros: ninguna toca la infraestructura del objetivo. */
interface Fuentes {
    suspend fun mx(dominio: String): List<String>
    suspend fun filtraciones(dominio: String): Result<List<FiltracionesClient.Filtracion>>
    suspend fun rdap(dominio: String): Result<RdapSummary>
    suspend fun ips(dominio: String): List<String>
    suspend fun ip(ip: String): Result<IpInfo>
    suspend fun internetDb(ip: String): InternetDbClient.InternetDbInfo?
    suspend fun wallet(direccion: String): Result<WalletClient.Resumen>
}

object FuentesReales : Fuentes {
    override suspend fun mx(dominio: String) = DnsClient.query(dominio, DnsClient.RecordType.MX).map { it.value.trimEnd('.') }
    override suspend fun filtraciones(dominio: String) = FiltracionesClient.porDominio(dominio)
    override suspend fun rdap(dominio: String) = RdapClient.lookupDomainStructured(dominio)
    override suspend fun ips(dominio: String) = DnsClient.query(dominio, DnsClient.RecordType.A).map { it.value }.distinct()
    override suspend fun ip(ip: String) = runCatching { IpInfoClient.lookup(ip) }
    override suspend fun internetDb(ip: String) = InternetDbClient.lookup(ip)
    override suspend fun wallet(direccion: String) = WalletClient.consultar(direccion)
}

/**
 * «Ficha del dato»: lo que se puede saber de un dato sin tocar al objetivo,
 * en bloques, con los datos nuevos que aparecen como pivotes para abrir otra
 * ficha. Cada fuente va por separado: si una falla, su bloque lo dice y las
 * demás siguen. Nunca se completa nada que no diga una fuente.
 */
object FichaDato {

    suspend fun consultar(det: IdentifierDetector.Deteccion, f: Fuentes = FuentesReales): List<Bloque> {
        val bloques = mutableListOf(Bloque("Qué es", listOf("Tipo" to det.tipo, "Dato" to det.valor) + det.datos))
        when {
            det.tipo == "Email" -> {
                val dominio = det.valor.substringAfterLast('@').lowercase()
                bloques += intentar("Correo: servidores de su dominio") {
                    val mx = f.mx(dominio)
                    Bloque(
                        "Correo: servidores de su dominio",
                        if (mx.isEmpty()) listOf("MX" to "Ninguno: ese dominio no puede recibir correo") else mx.map { "MX" to it },
                        pivotes = listOf(dominio),
                    )
                }
                if (FiltracionesClient.dominioConSentido(dominio)) bloques += bloqueFiltraciones(dominio, f)
            }
            det.tipo == "Dominio" || det.tipo.startsWith("Enlace") -> {
                val dominio = if (det.tipo == "Dominio") det.valor else det.datos.firstOrNull { it.first == "Dominio" }?.second ?: det.valor
                bloques += intentar("Registro del dominio") {
                    val r = f.rdap(dominio).getOrThrow()
                    Bloque(
                        "Registro del dominio",
                        listOfNotNull(
                            r.registrar?.let { "Registrador" to it },
                            r.registeredDate?.let { "Alta" to it.take(10) },
                            r.expiresDate?.let { "Caduca" to it.take(10) },
                            r.country?.let { "País del titular" to it },
                        ) + r.nameservers.map { "Servidor DNS" to it.lowercase().trimEnd('.') },
                    )
                }
                bloques += intentar("Dónde está alojado") {
                    val ips = f.ips(dominio)
                    Bloque(
                        "Dónde está alojado",
                        if (ips.isEmpty()) listOf("IP" to "No resuelve a ninguna IP") else ips.map { "IP" to it },
                        pivotes = ips,
                    )
                }
                if (FiltracionesClient.dominioConSentido(dominio)) bloques += bloqueFiltraciones(dominio, f)
            }
            det.tipo.startsWith("Dirección IP") && det.estado != IdentifierDetector.Estado.INVALIDO -> {
                bloques += intentar("Proveedor y ubicación aproximada") {
                    val i = f.ip(det.valor).getOrThrow()
                    if (i.status == "fail") error(i.message.ifBlank { "sin datos para esa IP" })
                    Bloque(
                        "Proveedor y ubicación aproximada",
                        listOfNotNull(
                            i.isp.takeIf { it.isNotBlank() }?.let { "Proveedor" to it },
                            i.org.takeIf { it.isNotBlank() && it != i.isp }?.let { "Organización" to it },
                            i.`as`.takeIf { it.isNotBlank() }?.let { "Sistema autónomo" to it },
                            listOf(i.city, i.regionName, i.country).filter { it.isNotBlank() }.joinToString(", ").takeIf { it.isNotBlank() }?.let { "Ubicación (aprox.)" to it },
                            if (i.hosting) "Tipo" to "Servidor / centro de datos" else null,
                            if (i.mobile) "Tipo" to "Red móvil" else null,
                            if (i.proxy) "Aviso" to "Marcada como proxy, VPN o Tor" else null,
                        ),
                    )
                }
                bloques += intentar("Lo que ya se sabe de esa IP (Shodan)") {
                    val d = f.internetDb(det.valor)
                    Bloque(
                        "Lo que ya se sabe de esa IP (Shodan)",
                        if (d == null) listOf("Resultado" to "Sin datos en InternetDB")
                        else listOfNotNull(
                            d.ports.takeIf { it.isNotEmpty() }?.let { "Puertos vistos" to it.joinToString(", ") },
                            d.vulns.takeIf { it.isNotEmpty() }?.let { "Vulnerabilidades" to it.take(8).joinToString(", ") },
                            d.tags.takeIf { it.isNotEmpty() }?.let { "Etiquetas" to it.joinToString(", ") },
                        ) + d.hostnames.map { "Nombre" to it },
                        pivotes = d?.hostnames.orEmpty(),
                    )
                }
            }
            det.tipo == "Dirección de criptomonedas" -> {
                bloques += intentar("Saldo y movimientos") {
                    val r = f.wallet(det.valor).getOrThrow()
                    Bloque("Saldo y movimientos (${r.red.nombre})", r.filas + ("Explorador" to r.explorador))
                }
            }
        }
        return bloques
    }

    private suspend fun bloqueFiltraciones(dominio: String, f: Fuentes): Bloque = intentar("Filtraciones conocidas de $dominio") {
        val l = f.filtraciones(dominio).getOrThrow()
        val miles = NumberFormat.getIntegerInstance(Locale("es", "ES"))
        Bloque(
            "Filtraciones conocidas de $dominio",
            if (l.isEmpty()) listOf("Resultado" to "Have I Been Pwned no tiene ninguna")
            else l.map { "${it.titulo} (${it.fecha})" to "${miles.format(it.cuentas)} cuentas: " + it.datos.joinToString(", ") { d -> FiltracionesClient.tipoDato(d) } },
        )
    }

    private suspend fun intentar(titulo: String, bloque: suspend () -> Bloque): Bloque =
        try {
            bloque()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Bloque(titulo, emptyList(), error = MensajesError.de(e))
        }

    /** Resumen legible para guardar en el caso. */
    fun textoParaCaso(det: IdentifierDetector.Deteccion, bloques: List<Bloque>): String = buildString {
        appendLine("${det.tipo}: ${det.valor}")
        bloques.forEach { b ->
            appendLine()
            appendLine(b.titulo)
            b.error?.let { appendLine("  No se pudo consultar: $it") }
            b.filas.forEach { (k, v) -> appendLine("  $k: $v") }
        }
    }.trimEnd()
}
