package com.apkinves.toolbox

import com.apkinves.toolbox.core.util.Horas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class HorasTest {
    @Test fun unixSegundosYMilisegundos() {
        assertEquals(Instant.parse("2025-01-01T00:00:00Z"), Horas.interpretar("1735689600", Horas.MADRID)!!.instante)
        assertEquals(Instant.parse("2025-01-01T00:00:00Z"), Horas.interpretar("1735689600000", Horas.MADRID)!!.instante)
    }

    @Test fun horaLocalPeninsulaInviernoYVerano() {
        assertEquals(Instant.parse("2026-01-15T09:00:00Z"), Horas.interpretar("15/01/2026 10:00", Horas.MADRID)!!.instante)
        assertEquals(Instant.parse("2026-07-15T08:00:00Z"), Horas.interpretar("15/07/2026 10:00", Horas.MADRID)!!.instante)
        assertEquals(Instant.parse("2026-07-15T09:00:00Z"), Horas.interpretar("15/07/2026 10:00", Horas.CANARIAS)!!.instante)
    }

    @Test fun isoConZonaIgnoraLaZonaElegida() {
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), Horas.interpretar("2026-03-29T01:30:00Z", Horas.MADRID)!!.instante)
        assertEquals(Instant.parse("2026-03-29T00:30:00Z"), Horas.interpretar("2026-03-29 02:30:00+02:00", Horas.UTC)!!.instante)
    }

    @Test fun avisaDeHorasInexistentesYRepetidas() {
        // 29/03/2026: en la Península el reloj salta de 02:00 a 03:00.
        assertNotNull(Horas.interpretar("29/03/2026 02:30", Horas.MADRID)!!.aviso)
        // 25/10/2026: de 03:00 vuelve a 02:00, las 02:30 pasan dos veces.
        assertNotNull(Horas.interpretar("25/10/2026 02:30", Horas.MADRID)!!.aviso)
        assertNull(Horas.interpretar("25/10/2026 12:30", Horas.MADRID)!!.aviso)
    }

    @Test fun formatoDesconocido() {
        assertNull(Horas.interpretar("ayer por la tarde", Horas.MADRID))
        assertNull(Horas.interpretar("12345", Horas.MADRID))
    }

    @Test fun informeMuestraVerano() {
        val r = Horas.interpretar("15/07/2026 10:00", Horas.MADRID)!!
        assert(Horas.informe(r).contains("15/07/2026 10:00:00 (UTC+02:00, horario de verano)"))
    }
}
