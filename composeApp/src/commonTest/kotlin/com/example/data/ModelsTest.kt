package com.example.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ModelsTest {

    @Test
    fun testProjectDataInitialization() {
        val project = ProjectData(
            uuid = "test-uuid-1234",
            name = "Obra Residencial Centro",
            createdAt = 1000L,
            updatedAt = 2000L,
            reportLabel = "INFORME TÉCNICO"
        )

        assertEquals("test-uuid-1234", project.uuid)
        assertEquals("Obra Residencial Centro", project.name)
        assertEquals("INFORME TÉCNICO", project.reportLabel)
        assertEquals(0, project.visits.size)
        assertEquals(0, project.blocks.size)
    }

    @Test
    fun testTableBlockContentCreation() {
        val headers = listOf("Concepto", "Unidades", "Importe")
        val rows = listOf(
            listOf("Cimentación", "1", "15000"),
            listOf("Estructura", "1", "25000")
        )
        val table = TableBlockContent(
            title = "Presupuesto Ejecutado",
            headers = headers,
            rows = rows
        )

        assertEquals("Presupuesto Ejecutado", table.title)
        assertEquals(3, table.headers.size)
        assertEquals(2, table.rows.size)
    }
}
