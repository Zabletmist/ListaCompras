package com.zabletmist.listacompras.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
class Paleta(
    val fondo: Color,
    val superficie: Color,
    val superficieAlta: Color,
    val borde: Color,
    val texto: Color,
    val textoSuave: Color,
    val acento: Color,
    val sobreAcento: Color,
    val presupuesto: Color,
    val gastado: Color,
    val ok: Color,
    val mal: Color,
)

private val PaletaOscura = Paleta(
    fondo = Color(0xFF0B1220),
    superficie = Color(0xFF131C2E),
    superficieAlta = Color(0xFF1B2740),
    borde = Color(0xFF2A3753),
    texto = Color(0xFFF1F5F9),
    textoSuave = Color(0xFF94A3B8),
    acento = Color(0xFF5EEAD4),
    sobreAcento = Color(0xFF042F2E),
    presupuesto = Color(0xFF7DD3FC),
    gastado = Color(0xFFC4B5FD),
    ok = Color(0xFF34D399),
    mal = Color(0xFFFB7185),
)

private val PaletaClara = Paleta(
    fondo = Color(0xFFF6F8FB),
    superficie = Color(0xFFFFFFFF),
    superficieAlta = Color(0xFFE6F4F2),
    borde = Color(0xFFE2E8F0),
    texto = Color(0xFF0F172A),
    textoSuave = Color(0xFF64748B),
    acento = Color(0xFF0F766E),
    sobreAcento = Color(0xFFFFFFFF),
    presupuesto = Color(0xFF0369A1),
    gastado = Color(0xFF6D28D9),
    ok = Color(0xFF047857),
    mal = Color(0xFFE11D48),
)

val LocalPaleta = staticCompositionLocalOf { PaletaOscura }

@Composable
fun TemaCompras(contenido: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    val p = if (oscuro) PaletaOscura else PaletaClara
    val base = if (oscuro) darkColorScheme() else lightColorScheme()
    val esquema = base.copy(
        primary = p.acento,
        onPrimary = p.sobreAcento,
        background = p.fondo,
        onBackground = p.texto,
        surface = p.superficie,
        onSurface = p.texto,
        onSurfaceVariant = p.textoSuave,
        surfaceContainer = p.superficieAlta,
        outline = p.textoSuave.copy(alpha = 0.55f),
        outlineVariant = p.borde,
        error = p.mal,
    )
    CompositionLocalProvider(LocalPaleta provides p) {
        MaterialTheme(colorScheme = esquema, content = contenido)
    }
}
