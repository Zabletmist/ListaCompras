package com.zabletmist.listacompras.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatoTest {
    @Test
    fun `agrupa miles`() {
        assertEquals("1.234.567", formato(1_234_567L))
    }

    @Test
    fun `mantiene el signo negativo`() {
        assertEquals("-1.234", formato(-1_234L))
    }

    @Test
    fun `formatea Long MIN sin overflow`() {
        assertEquals("-9.223.372.036.854.775.808", formato(Long.MIN_VALUE))
    }
}
