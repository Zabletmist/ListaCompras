package com.zabletmist.listacompras.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class AlmacenTest {

    @Test
    fun `lee formato anterior y genera identificadores`() {
        val datos = Almacen.parsear(
            """{
                "presupuesto": 1200,
                "compras": [
                    {"nombre": "Arroz", "precio": 200, "cantidad": 2},
                    {"nombre": "Arroz", "precio": 250, "cantidad": 1}
                ],
                "catalogo": []
            }""".trimIndent(),
        )

        assertEquals(1200L, datos.presupuesto)
        assertEquals(2, datos.compras.size)
        assertNotEquals(datos.compras[0].id, datos.compras[1].id)
        assertEquals(1, datos.catalogo.size)
        assertEquals("Arroz", datos.catalogo.single().nombre)
        assertTrue(datos.compras.all { it.id.isNotBlank() })
        assertTrue(datos.catalogo.single().id.isNotBlank())
    }

    @Test
    fun `serializacion conserva identificadores y valores`() {
        val compra = Compra("Leche", 180, 3)
        val producto = Producto("Pan", 120)
        val original = Datos(2500, listOf(compra), listOf(producto))

        val recuperado = Almacen.parsear(Almacen.serializar(original))

        assertEquals(original.presupuesto, recuperado.presupuesto)
        assertEquals(compra.id, recuperado.compras.single().id)
        assertEquals(compra.nombre, recuperado.compras.single().nombre)
        assertEquals(compra.precio, recuperado.compras.single().precio)
        assertEquals(compra.cantidad, recuperado.compras.single().cantidad)
        assertEquals(1, recuperado.catalogo.size)
        assertEquals(producto.id, recuperado.catalogo.single().id)
    }


    @Test
    fun `el catalogo borrado no reaparece al recargar el formato actual`() {
        val datos = Datos(
            presupuesto = 500,
            compras = listOf(Compra("Producto retirado", 100, 1)),
            catalogo = emptyList(),
        )

        val recuperado = Almacen.parsear(Almacen.serializar(datos))

        assertTrue(recuperado.catalogo.isEmpty())
        assertEquals(1, recuperado.compras.size)
    }

    @Test
    fun `las compras repetidas no se fusionan`() {
        val datos = Datos(
            presupuesto = 500,
            compras = listOf(Compra("Café", 100, 1), Compra("Café", 100, 2)),
            catalogo = emptyList(),
        )

        val recuperado = Almacen.parsear(Almacen.serializar(datos))

        assertEquals(2, recuperado.compras.size)
        assertEquals(300L, recuperado.total)
    }

    @Test
    fun `rechaza desbordamiento de subtotal y total`() {
        assertThrows(ArithmeticException::class.java) {
            Compra("Imposible", Long.MAX_VALUE, 2).subtotal
        }
        assertThrows(ArithmeticException::class.java) {
            Datos(compras = listOf(Compra("A", Long.MAX_VALUE, 1), Compra("B", 1, 1))).total
        }
    }

    @Test
    fun `acepta la cantidad maxima definida`() {
        val datos = Datos(compras = listOf(Compra("Arroz", 1, MAX_CANTIDAD)))
        datos.validar()
        assertEquals(MAX_CANTIDAD, datos.compras.single().cantidad)
    }

    @Test
    fun `rechaza cantidades superiores al maximo`() {
        assertThrows(IllegalArgumentException::class.java) {
            Datos(compras = listOf(Compra("Arroz", 1, MAX_CANTIDAD + 1))).validar()
        }
        val importado = Almacen.parsear(
            """{"presupuesto":0,"compras":[{"nombre":"Arroz","precio":1,"cantidad":1000000000}],"catalogo":[]}""",
        )
        assertTrue(importado.compras.isEmpty())
    }

    @Test
    fun `no acepta IDs repetidos en un modelo`() {
        val primera = Compra("A", 100, 1, "id-repetido")
        val segunda = Compra("B", 200, 1, "id-repetido")
        assertThrows(IllegalArgumentException::class.java) {
            Datos(compras = listOf(primera, segunda)).validar()
        }
    }

    @Test
    fun `recupera JSON dañado conservando una copia`() {
        val directorio = Files.createTempDirectory("lista-compras-test").toFile()
        try {
            val archivo = directorio.resolve("datos_compra.json")
            archivo.writeText("{ no es JSON", Charsets.UTF_8)

            val resultado = Almacen.cargar(archivo)

            assertTrue(resultado.datos.compras.isEmpty())
            assertNotNull(resultado.advertencia)
            assertTrue(directorio.resolve("datos_compra.json.danado").exists())
            assertFalse(archivo.readText().isEmpty())
        } finally {
            directorio.deleteRecursively()
        }
    }
    @Test
    fun `migra IDs antiguos al archivo para mantenerlos entre reinicios`() {
        val directorio = Files.createTempDirectory("lista-compras-migracion").toFile()
        try {
            val archivo = directorio.resolve("datos_compra.json")
            archivo.writeText(
                """{"presupuesto":10,"compras":[{"nombre":"Agua","precio":2,"cantidad":1}],"catalogo":[]}""",
                Charsets.UTF_8,
            )

            val primeraCarga = Almacen.cargar(archivo)
            val idPrimeraCarga = primeraCarga.datos.compras.single().id
            val segundaCarga = Almacen.cargar(archivo)

            assertEquals(idPrimeraCarga, segundaCarga.datos.compras.single().id)
            assertTrue(archivo.readText().contains("\"id\""))
        } finally {
            directorio.deleteRecursively()
        }
    }

    @Test
    fun `acepta importes enteros representados como decimal JSON`() {
        val datos = Almacen.parsear(
            """{"presupuesto":100.0,"compras":[{"nombre":"Té","precio":12.0,"cantidad":2.0}],"catalogo":[]}""",
        )
        assertEquals(100L, datos.presupuesto)
        assertEquals(12L, datos.compras.single().precio)
        assertEquals(2, datos.compras.single().cantidad)
    }

}
