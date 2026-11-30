package com.zabletmist.listacompras.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun Etiqueta(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        modifier = modifier,
        color = LocalPaleta.current.textoSuave,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
    )
}

/** Marco común de los diálogos: tarjeta redondeada, contenido desplazable y fila de acciones. */
@Composable
fun Marco(
    titulo: String,
    onDismiss: () -> Unit,
    acciones: @Composable RowScope.() -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(28.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalContentColor provides p.texto) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxHeight * 0.88f)
                        .clip(forma)
                        .background(p.superficie)
                        .border(1.dp, p.borde, forma)
                        .padding(20.dp)
                ) {
                    Text(titulo, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = p.texto)
                    Spacer(Modifier.height(14.dp))
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) { contenido() }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) { acciones() }
                }
            }
        }
    }
}

@Composable
fun BotonPrimario(texto: String, habilitado: Boolean = true, onClick: () -> Unit) {
    val p = LocalPaleta.current
    Button(
        onClick = onClick,
        enabled = habilitado,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = p.acento,
            contentColor = p.sobreAcento,
            disabledContainerColor = p.borde,
            disabledContentColor = p.textoSuave,
        ),
    ) { Text(texto, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun BotonTexto(texto: String, color: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) {
    val p = LocalPaleta.current
    TextButton(onClick = onClick) {
        Text(texto, color = color ?: p.textoSuave, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    error: String? = null,
    numerico: Boolean = false,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { nuevo ->
            onCambio(if (numerico) nuevo.filter { it in '0'..'9' } else nuevo)
        },
        label = { Text(etiqueta) },
        singleLine = true,
        isError = error != null,
        supportingText = if (error != null) {
            { Text(error) }
        } else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numerico) KeyboardType.Number else KeyboardType.Text
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun Confirmar(
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    peligroso: Boolean = true,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPaleta.current
    Marco(
        titulo = titulo,
        onDismiss = onDismiss,
        acciones = {
            BotonTexto("Cancelar", onClick = onDismiss)
            BotonTexto(textoConfirmar, color = if (peligroso) p.mal else p.acento, onClick = onConfirmar)
        },
    ) {
        Text(mensaje, color = p.textoSuave, fontSize = 15.sp)
    }
}
