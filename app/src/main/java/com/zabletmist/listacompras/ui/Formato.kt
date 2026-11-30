package com.zabletmist.listacompras.ui

import java.math.BigInteger

/** Agrupa los millares con punto sin desbordar, incluso para Long.MIN_VALUE. */
fun formato(valor: Long): String {
    val numero = BigInteger.valueOf(valor)
    val grupos = numero.abs().toString().reversed().chunked(3).joinToString(".").reversed()
    return if (numero.signum() < 0) "-$grupos" else grupos
}
