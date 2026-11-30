import com.zabletmist.listacompras.data.Compra
import com.zabletmist.listacompras.data.Datos
import com.zabletmist.listacompras.data.Producto
import com.zabletmist.listacompras.ui.formato

fun main() {
    val compra = Compra("Arroz", 250, 2)
    check(compra.subtotal == 500L)
    check(compra.id.isNotBlank())

    val datos = Datos(
        presupuesto = 1000,
        compras = listOf(compra),
        catalogo = listOf(Producto("Arroz", 250)),
    )
    datos.validar()
    check(datos.total == 500L)
    check(datos.restante == 500L)

    check(runCatching { Compra("Error", Long.MAX_VALUE, 2).subtotal }.exceptionOrNull() is ArithmeticException)
    check(runCatching { Datos(compras = listOf(compra.copy(cantidad = 0))).validar() }.isFailure)
    check(runCatching { Datos(compras = listOf(compra, compra)).validar() }.isFailure)

    val formatos = mapOf(
        0L to "0",
        999L to "999",
        1000L to "1.000",
        1234567L to "1.234.567",
        -1234567L to "-1.234.567",
        Long.MIN_VALUE to "-9.223.372.036.854.775.808",
        Long.MAX_VALUE to "9.223.372.036.854.775.807",
    )
    formatos.forEach { (entrada, esperado) ->
        check(formato(entrada) == esperado) { "Formato incorrecto para $entrada" }
    }

    println("OK: modelos, IDs, validaciones, cálculos y ${formatos.size} formatos")
}
