package com.apkinves.toolbox

import androidx.test.core.app.ApplicationProvider
import com.apkinves.toolbox.core.net.NetClient
import com.apkinves.toolbox.core.net.PortScanner
import com.apkinves.toolbox.ui.ProxyPreference
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.net.ServerSocket
import java.util.Collections
import kotlin.concurrent.thread

/**
 * Con el proxy de Ajustes activado nada debe salir directo: las conexiones
 * llegan al proxy (aquí un SOCKS5 falso en local que apunta lo que le piden)
 * con el NOMBRE del destino sin resolver, para que el DNS tampoco delate la
 * consulta; y si el proxy no responde, la conexión falla en vez de salir sin él.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProxyTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var servidor: ServerSocket
    private val pedidos: MutableList<String> = Collections.synchronizedList(mutableListOf())

    @Before fun proxyFalso() {
        servidor = ServerSocket(0)
        thread(isDaemon = true) {
            while (!servidor.isClosed) {
                val c = runCatching { servidor.accept() }.getOrNull() ?: break
                runCatching {
                    c.use {
                        val e = DataInputStream(it.getInputStream())
                        val out = it.getOutputStream()
                        e.readUnsignedByte() // versión 5
                        repeat(e.readUnsignedByte()) { e.readUnsignedByte() } // métodos
                        out.write(byteArrayOf(5, 0)); out.flush()
                        e.readUnsignedByte(); e.readUnsignedByte(); e.readUnsignedByte() // ver, CONNECT, rsv
                        val destino = when (e.readUnsignedByte()) {
                            3 -> "nombre:" + String(ByteArray(e.readUnsignedByte()).also { b -> e.readFully(b) })
                            1 -> "ipv4:" + ByteArray(4).also { b -> e.readFully(b) }.joinToString(".") { b -> (b.toInt() and 0xFF).toString() }
                            else -> "otro"
                        }
                        val puerto = e.readUnsignedShort()
                        pedidos += "$destino:$puerto"
                        // «Conexión rechazada»: basta con saber qué pidió el cliente.
                        out.write(byteArrayOf(5, 5, 0, 1, 0, 0, 0, 0, 0, 0)); out.flush()
                    }
                }
            }
        }
        ProxyPreference.setHostPort(ctx, "127.0.0.1", servidor.localPort)
        ProxyPreference.setEnabled(ctx, true)
    }

    @After fun quitar() {
        ProxyPreference.setEnabled(ctx, false)
        servidor.close()
    }

    @Test fun socketTcpVaPorElProxyConElNombreSinResolver() {
        try {
            NetClient.socket("sospechoso.example", 8080, 3000).close()
            fail("el proxy falso rechaza: no debería conectar")
        } catch (_: Exception) {
        }
        assertEquals(listOf("nombre:sospechoso.example:8080"), pedidos.toList())
    }

    @Test fun escanerDePuertosNoSaleDirecto() = runBlocking {
        val r = PortScanner.scan("sospechoso.example", listOf(443 to "HTTPS"), 3000)
        assertFalse(r.single().open)
        assertTrue(pedidos.toList().toString(), pedidos.contains("nombre:sospechoso.example:443"))
    }

    @Test fun httpVaPorElProxy() {
        val conn = NetClient.openConnection("http://sospechoso.example/")
        conn.connectTimeout = 3000
        runCatching { conn.responseCode }
        assertTrue(pedidos.toList().toString(), pedidos.any { it.endsWith(":80") })
    }

    @Test fun proxyCaidoFallaEnVezDeSalirDirecto() {
        val puerto = servidor.localPort
        servidor.close()
        ProxyPreference.setHostPort(ctx, "127.0.0.1", puerto)
        try {
            NetClient.socket("example.com", 80, 3000).close()
            fail("con el proxy caído no debe conectar por su cuenta")
        } catch (_: Exception) {
        }
    }
}
