package com.dariotok.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun aceitaAteDezMinutos() {
        assertTrue(isDurationAllowed(1))
        assertTrue(isDurationAllowed(60_001))
        assertTrue(isDurationAllowed(600_000))
    }
    @Test fun rejeitaDuracoesInvalidas() {
        assertFalse(isDurationAllowed(0))
        assertFalse(isDurationAllowed(-1))
        assertFalse(isDurationAllowed(600_001))
    }
    @Test fun favoritoLigaEDesliga() {
        val um = toggle(emptySet(), "7")
        assertEquals(setOf("7"), um)
        assertEquals(emptySet<String>(), toggle(um, "7"))
    }
    @Test fun pastaNoAndroidModerno() = assertEquals("DCIM/Camera", folderOf("DCIM/Camera/", true))
    @Test fun pastaNoAndroidAntigo() = assertEquals("/sdcard/DCIM", folderOf("/sdcard/DCIM/a.mp4", false))
    @Test fun formataDuracao() {
        assertEquals("0:05", formatDuration(5_000))
        assertEquals("10:00", formatDuration(600_000))
    }
}
