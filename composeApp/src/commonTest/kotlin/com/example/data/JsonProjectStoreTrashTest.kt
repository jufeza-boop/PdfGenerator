package com.example.data

import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JsonProjectStoreTrashTest {

    private lateinit var workspaceDir: File
    private lateinit var store: JsonProjectStore

    @BeforeTest
    fun setUp() {
        workspaceDir = Files.createTempDirectory("pdfgen_trash_").toFile()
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

    @Test
    fun testDeleteMovesToTrashAndRestoreReturnsToManifest() = runBlocking {
        val proj = ProjectData(
            uuid = "Obra_Trash_1",
            name = "Obra Papelera",
            createdAt = 1000L,
            updatedAt = 2000L
        )
        store.saveProject(proj)
        assertEquals(1, store.projectSummaries.value.size)

        // Mover a la papelera
        store.deleteProject("Obra_Trash_1")
        assertEquals(0, store.projectSummaries.value.size)
        assertEquals(1, store.trashedProjects.value.size)
        assertEquals("Obra_Trash_1", store.trashedProjects.value[0].uuid)
        assertTrue(File(workspaceDir, "Obra_Trash_1/project_data.json").exists())
        assertTrue(File(workspaceDir, "trash.json").exists())

        // Reinicializar store: el proyecto debe seguir en la papelera y NO resucitar en manifest
        val reloadedStore = JsonProjectStore(
            getAccessorFn = { TestFileWorkspaceAccessor(workspaceDir) },
            getWorkspaceUriFn = { workspaceDir.absolutePath },
            getAccessorForUriFn = { uri -> TestFileWorkspaceAccessor(File(uri)) }
        )
        reloadedStore.initialize()
        assertEquals(0, reloadedStore.projectSummaries.value.size)
        assertEquals(1, reloadedStore.trashedProjects.value.size)

        // Recuperar de la papelera
        val restored = reloadedStore.restoreFromTrash("Obra_Trash_1")
        assertTrue(restored)
        assertEquals(1, reloadedStore.projectSummaries.value.size)
        assertEquals("Obra_Trash_1", reloadedStore.projectSummaries.value[0].uuid)
        assertEquals(0, reloadedStore.trashedProjects.value.size)
    }

    @Test
    fun testPermanentlyDeleteFromTrashRemovesFolder() = runBlocking {
        val proj = ProjectData(
            uuid = "Obra_Perm_Delete",
            name = "Obra Borrado Definitivo",
            createdAt = 1000L,
            updatedAt = 2000L
        )
        store.saveProject(proj)
        store.deleteProject("Obra_Perm_Delete")
        assertTrue(File(workspaceDir, "Obra_Perm_Delete").exists())

        store.permanentlyDeleteFromTrash("Obra_Perm_Delete")
        assertEquals(0, store.trashedProjects.value.size)
        assertEquals(0, store.projectSummaries.value.size)
        assertFalse(File(workspaceDir, "Obra_Perm_Delete").exists())
    }
}
