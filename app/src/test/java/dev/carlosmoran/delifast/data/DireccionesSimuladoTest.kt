package dev.carlosmoran.delifast.data

import dev.carlosmoran.delifast.data.mock.ErrorSimulado
import dev.carlosmoran.delifast.data.mock.PerfilSimuladoRepository
import dev.carlosmoran.delifast.domain.model.DatosDireccion
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Direcciones en el simulador: mismas reglas que /me/direcciones del contrato (RF-04). */
class DireccionesSimuladoTest {

    private val repositorio = PerfilSimuladoRepository()

    private fun datos(alias: String = "Abuela", cp: String = "41560", predeterminada: Boolean = false) =
        DatosDireccion(alias, "C/ Mayor 1", cp, localidadId = 2, predeterminada = predeterminada)

    @Test
    fun `crea, edita y borra una direccion`() = runTest {
        val creada = repositorio.crearDireccion(datos())
        assertEquals("C/ Mayor 1, 41560 Estepa", creada.textoCompleto)
        assertFalse(creada.predeterminada)

        val editada = repositorio.editarDireccion(creada.id, datos(alias = "Casa de la abuela"))
        assertEquals("Casa de la abuela", editada.alias)

        repositorio.borrarDireccion(creada.id)
        assertTrue(repositorio.listarDirecciones().none { it.id == creada.id })
    }

    @Test
    fun `marcar una como predeterminada desmarca la anterior`() = runTest {
        val anterior = repositorio.listarDirecciones().first { it.predeterminada }
        val nueva = repositorio.crearDireccion(datos(predeterminada = true))

        val lista = repositorio.listarDirecciones()
        assertEquals(1, lista.count { it.predeterminada })
        assertTrue(lista.first { it.id == nueva.id }.predeterminada)

        // Dejamos los datos como estaban para los demás tests.
        repositorio.editarDireccion(anterior.id, datos(alias = anterior.alias, cp = anterior.codigoPostal, predeterminada = true)
            .copy(calle = anterior.calle, localidadId = anterior.localidad.id, indicaciones = anterior.indicaciones))
        repositorio.borrarDireccion(nueva.id)
    }

    @Test
    fun `rechaza un codigo postal que no tiene 5 digitos`() {
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearDireccion(datos(cp = "4156")) }
        }
    }
}
