package com.example.data

import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VisitSortPersistenceTest {

    private lateinit var workspaceDir: File
    private lateinit var store: JsonProjectStore

    private val fakeMeasurer = object : TextMeasurer {
        override fun measureTextWidth(text: String, fontSize: Float, isBold: Boolean): Float =
            text.length * fontSize * 0.5f

        override fun getFontHeight(fontSize: Float, isBold: Boolean): Float = fontSize * 1.2f
    }

    @BeforeTest
    fun setUp() {
        workspaceDir = Files.createTempDirectory("pdfgen_visitsort_").toFile()
        store = JsonProjectStore(
            getAccessorFn = { TestFileWorkspaceAccessor(workspaceDir) },
            getWorkspaceUriFn = { workspaceDir.absolutePath },
            getAccessorForUriFn = { uri -> TestFileWorkspaceAccessor(File(uri)) }
        )
    }

    @AfterTest
    fun tearDown() {
        workspaceDir.deleteRecursively()
    }

    private fun sampleVisits(): List<VisitData> = listOf(
        VisitData(uuid = "v-b", title = "Bravo Cimentación", date = 3000L, notes = "", category = "VISIT"),
        VisitData(uuid = "v-a", title = "Alfa Replanteo", date = 1000L, notes = "", category = "VISIT"),
        VisitData(uuid = "v-c", title = "Charlie Estructura", date = 2000L, notes = "", category = "DOCUMENTATION")
    )

    @Test
    fun testSortedVisitsAllOrdersAndCategoryFiltering() {
        val visits = sampleVisits()

        val byDateAsc = ProjectData(
            uuid = "p1", name = "Obra", createdAt = 1L, updatedAt = 1L,
            visits = visits, visitSortField = VisitSortField.DATE.name, visitSortAscending = true
        ).sortedVisits()
        assertEquals(listOf("v-a", "v-c", "v-b"), byDateAsc.map { it.uuid })

        val byDateDesc = ProjectData(
            uuid = "p1", name = "Obra", createdAt = 1L, updatedAt = 1L,
            visits = visits, visitSortField = VisitSortField.DATE.name, visitSortAscending = false
        ).sortedVisits()
        assertEquals(listOf("v-b", "v-c", "v-a"), byDateDesc.map { it.uuid })

        val byNameAsc = ProjectData(
            uuid = "p1", name = "Obra", createdAt = 1L, updatedAt = 1L,
            visits = visits, visitSortField = VisitSortField.NAME.name, visitSortAscending = true
        ).sortedVisits()
        assertEquals(listOf("v-a", "v-b", "v-c"), byNameAsc.map { it.uuid })

        val byNameDescVisitsOnly = ProjectData(
            uuid = "p1", name = "Obra", createdAt = 1L, updatedAt = 1L,
            visits = visits, visitSortField = VisitSortField.NAME.name, visitSortAscending = false
        ).sortedVisits(category = "VISIT")
        assertEquals(listOf("v-b", "v-a"), byNameDescVisitsOnly.map { it.uuid })
    }

    @Test
    fun testVisitSortOrderPersistedAndReloadedFromDisk() = runBlocking {
        val sorted = sampleVisits().sortedByConfig(VisitSortField.NAME.name, ascending = false)
        val proj = ProjectData(
            uuid = "Obra_Sort_1",
            name = "Obra Ordenada",
            createdAt = 1000L,
            updatedAt = 2000L,
            visits = sorted,
            visitSortField = VisitSortField.NAME.name,
            visitSortAscending = false
        )
        store.saveProject(proj)

        val reloadedStore = JsonProjectStore(
            getAccessorFn = { TestFileWorkspaceAccessor(workspaceDir) },
            getWorkspaceUriFn = { workspaceDir.absolutePath },
            getAccessorForUriFn = { uri -> TestFileWorkspaceAccessor(File(uri)) }
        )
        reloadedStore.initialize()
        val loaded = reloadedStore.getProject("Obra_Sort_1")
        assertNotNull(loaded)
        assertEquals(VisitSortField.NAME.name, loaded.visitSortField)
        assertEquals(false, loaded.visitSortAscending)
        assertEquals(listOf("v-c", "v-b", "v-a"), loaded.visits.map { it.uuid })
        assertEquals(listOf("v-c", "v-b", "v-a"), loaded.sortedVisits().map { it.uuid })
    }

    @Test
    fun testLegacyProjectJsonWithoutSortFieldsDefaultsToDateAscending() = runBlocking {
        val accessor = TestFileWorkspaceAccessor(workspaceDir)
        val legacyJson = """
            {
              "uuid": "Obra_Legacy",
              "name": "Obra Legacy",
              "createdAt": 1000,
              "updatedAt": 2000,
              "visits": [
                {"uuid": "v2", "title": "Visita 2", "date": 2000, "notes": "", "category": "VISIT"},
                {"uuid": "v1", "title": "Visita 1", "date": 1000, "notes": "", "category": "VISIT"}
              ],
              "blocks": []
            }
        """.trimIndent()
        accessor.writeText("Obra_Legacy/project_data.json", legacyJson)

        val loaded = store.getProject("Obra_Legacy")
        assertNotNull(loaded)
        assertEquals(VisitSortField.DATE.name, loaded.visitSortField)
        assertTrue(loaded.visitSortAscending)
        assertEquals(listOf("v1", "v2"), loaded.sortedVisits().map { it.uuid })
    }

    @Test
    fun testPdfLayoutEnginePrintsVisitsInSavedOrder() {
        val engine = PdfLayoutEngine(fakeMeasurer) { 100f to 100f }
        val visits = sampleVisits()

        fun extractVisitHeaderTitles(sortField: VisitSortField, ascending: Boolean): List<String> {
            val proj = ProjectData(
                uuid = "p-pdf",
                name = "Obra PDF",
                createdAt = 1L,
                updatedAt = 1L,
                visits = visits,
                visitSortField = sortField.name,
                visitSortAscending = ascending
            )
            val pages = engine.layoutPdf(proj, PdfExportMode.FULL_REPORT, null)
            return pages
                .flatMap { it.instructions }
                .filterIsInstance<DrawInstruction.Text>()
                .map { it.text }
                .filter { it.startsWith("VISITA:") || it.startsWith("CONTROL/DOC:") }
        }

        val nameDescHeaders = extractVisitHeaderTitles(VisitSortField.NAME, ascending = false)
        assertEquals(3, nameDescHeaders.size)
        assertTrue(nameDescHeaders[0].contains("CHARLIE ESTRUCTURA"))
        assertTrue(nameDescHeaders[1].contains("BRAVO CIMENTACIÓN"))
        assertTrue(nameDescHeaders[2].contains("ALFA REPLANTEO"))

        val dateDescHeaders = extractVisitHeaderTitles(VisitSortField.DATE, ascending = false)
        assertEquals(3, dateDescHeaders.size)
        assertTrue(dateDescHeaders[0].contains("BRAVO CIMENTACIÓN"))
        assertTrue(dateDescHeaders[1].contains("CHARLIE ESTRUCTURA"))
        assertTrue(dateDescHeaders[2].contains("ALFA REPLANTEO"))

        val nameAscHeaders = extractVisitHeaderTitles(VisitSortField.NAME, ascending = true)
        assertEquals(3, nameAscHeaders.size)
        assertTrue(nameAscHeaders[0].contains("ALFA REPLANTEO"))
        assertTrue(nameAscHeaders[1].contains("BRAVO CIMENTACIÓN"))
        assertTrue(nameAscHeaders[2].contains("CHARLIE ESTRUCTURA"))
    }
}
