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

internal class TestFileWorkspaceAccessor(private val rootDir: File) : WorkspaceAccessor {
    private fun getFile(relativePath: String): File =
        if (relativePath.isEmpty()) rootDir else File(rootDir, relativePath)

    override suspend fun exists(relativePath: String): Boolean = getFile(relativePath).exists()

    override suspend fun readText(relativePath: String): String? {
        val f = getFile(relativePath)
        return if (f.exists()) f.readText() else null
    }

    override suspend fun writeText(relativePath: String, content: String) {
        val f = getFile(relativePath)
        f.parentFile?.mkdirs()
        f.writeText(content)
    }

    override suspend fun delete(relativePath: String) {
        val f = getFile(relativePath)
        if (f.exists()) {
            if (f.isDirectory) f.deleteRecursively() else f.delete()
        }
    }

    override suspend fun listDirectories(relativePath: String): List<String> {
        val dir = getFile(relativePath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()?.filter { it.isDirectory }?.map { it.name } ?: emptyList()
    }

    override suspend fun listFiles(relativePath: String): List<String> {
        val dir = getFile(relativePath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()?.filter { it.isFile }?.map { it.name } ?: emptyList()
    }

    override suspend fun writeBytes(relativePath: String, data: ByteArray) {
        val f = getFile(relativePath)
        f.parentFile?.mkdirs()
        f.writeBytes(data)
    }

    override suspend fun readBytes(relativePath: String): ByteArray? {
        val f = getFile(relativePath)
        return if (f.exists()) f.readBytes() else null
    }

    override suspend fun getAbsolutePath(relativePath: String): String = getFile(relativePath).absolutePath
}

class JsonProjectStoreImportTest {

    private lateinit var workspaceDir: File
    private lateinit var externalDir: File
    private lateinit var store: JsonProjectStore

    @BeforeTest
    fun setUp() {
        workspaceDir = Files.createTempDirectory("pdfgen_ws_").toFile()
        externalDir = Files.createTempDirectory("pdfgen_ext_").toFile()
        store = JsonProjectStore(
            getAccessorFn = { TestFileWorkspaceAccessor(workspaceDir) },
            getWorkspaceUriFn = { workspaceDir.absolutePath },
            getAccessorForUriFn = { uri -> TestFileWorkspaceAccessor(File(uri)) }
        )
    }

    @AfterTest
    fun tearDown() {
        workspaceDir.deleteRecursively()
        externalDir.deleteRecursively()
    }

    @Test
    fun testInitializeRecoversProjectsWhenManifestDeleted() = runBlocking {
        val proj = ProjectData(
            uuid = "Obra_1234",
            name = "Obra Recuperada",
            createdAt = 1000L,
            updatedAt = 2000L
        )
        store.saveProject(proj)
        assertTrue(File(workspaceDir, "manifest.json").exists())

        // Simular borrado accidental de manifest.json y manifest.json.bak
        File(workspaceDir, "manifest.json").delete()
        File(workspaceDir, "manifest.json.bak").delete()

        val freshStore = JsonProjectStore(
            getAccessorFn = { TestFileWorkspaceAccessor(workspaceDir) },
            getWorkspaceUriFn = { workspaceDir.absolutePath },
            getAccessorForUriFn = { uri -> TestFileWorkspaceAccessor(File(uri)) }
        )
        freshStore.initialize()

        val summaries = freshStore.projectSummaries.value
        assertEquals(1, summaries.size)
        assertEquals("Obra_1234", summaries[0].uuid)
        assertEquals("Obra Recuperada", summaries[0].name)
        assertTrue(File(workspaceDir, "manifest.json").exists())
    }

    @Test
    fun testScanAndImportFromExternalFolderEstiloEclipse() = runBlocking {
        // 1. Crear un proyecto existente en el workspace actual
        val existingProj = ProjectData(
            uuid = "Obra_Existente",
            name = "Obra Ya En Workspace",
            createdAt = 1000L,
            updatedAt = 2000L
        )
        store.saveProject(existingProj)

        // 2. En la carpeta externa, poner una copia del proyecto existente Y un proyecto nuevo con imagen
        val extAccessor = TestFileWorkspaceAccessor(externalDir)
        val adapter = MoshiProvider.instance.adapter(ProjectData::class.java)

        extAccessor.writeText("Obra_Existente/project_data.json", adapter.toJson(existingProj))

        val newProj = ProjectData(
            uuid = "Obra_Externa",
            name = "Obra Externa Nueva",
            createdAt = 3000L,
            updatedAt = 4000L
        )
        extAccessor.writeText("Obra_Externa/project_data.json", adapter.toJson(newProj))
        extAccessor.writeBytes("Obra_Externa/foto1.jpg", byteArrayOf(1, 2, 3, 4))

        // 3. Escanear carpeta externa
        val detected = store.scanFolderForProjects(externalDir.absolutePath)
        assertEquals(2, detected.size)

        val newDetected = detected.first { it.project.uuid == "Obra_Externa" }
        val existingDetected = detected.first { it.project.uuid == "Obra_Existente" }

        assertFalse(newDetected.alreadyExistsInWorkspace)
        assertTrue(existingDetected.alreadyExistsInWorkspace)

        // 4. Importar solo los seleccionados (intentando pasar ambos para validar que no duplica existentes)
        val importedCount = store.importProjects(externalDir.absolutePath, detected)
        assertEquals(1, importedCount)

        val summaries = store.projectSummaries.value
        assertEquals(2, summaries.size)
        assertTrue(summaries.any { it.uuid == "Obra_Externa" && it.name == "Obra Externa Nueva" })
        assertTrue(File(workspaceDir, "Obra_Externa/project_data.json").exists())
        assertTrue(File(workspaceDir, "Obra_Externa/foto1.jpg").exists())
    }
}
