package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

object MoshiProvider {
    val instance: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }
}

class JsonProjectStore(
    private val getAccessorFn: () -> WorkspaceAccessor?,
    private val getWorkspaceUriFn: () -> String?,
    private val getAccessorForUriFn: (String) -> WorkspaceAccessor?,
    private val moshi: Moshi = MoshiProvider.instance
) {
    constructor(
        workspaceManager: WorkspaceManager,
        moshi: Moshi = MoshiProvider.instance
    ) : this(
        getAccessorFn = { workspaceManager.getAccessor() },
        getWorkspaceUriFn = { workspaceManager.getWorkspaceUri() },
        getAccessorForUriFn = { uri -> workspaceManager.getAccessorForUri(uri) },
        moshi = moshi
    )

    private val _projectSummaries = MutableStateFlow<List<ManifestEntry>>(emptyList())
    val projectSummaries: StateFlow<List<ManifestEntry>> = _projectSummaries.asStateFlow()

    private val _trashedProjects = MutableStateFlow<List<TrashEntry>>(emptyList())
    val trashedProjects: StateFlow<List<TrashEntry>> = _trashedProjects.asStateFlow()

    private val _customTemplates = MutableStateFlow<List<CustomTemplateData>>(emptyList())
    val customTemplates: StateFlow<List<CustomTemplateData>> = _customTemplates.asStateFlow()

    private val projectAdapter = moshi.adapter(ProjectData::class.java)
    private val manifestAdapter = moshi.adapter(ManifestData::class.java)
    private val trashAdapter = moshi.adapter(TrashData::class.java)
    private val legacyAdapter = moshi.adapter(ProjectSyncData::class.java)
    private val templatesType = Types.newParameterizedType(List::class.java, CustomTemplateData::class.java)
    private val templatesAdapter = moshi.adapter<List<CustomTemplateData>>(templatesType)

    private fun readManifestEntries(accessor: WorkspaceAccessor, text: String?): List<ManifestEntry>? {
        if (text.isNullOrBlank()) return null
        return try {
            manifestAdapter.fromJson(text)?.projects
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun readTrashEntries(text: String?): List<TrashEntry>? {
        if (text.isNullOrBlank()) return null
        return try {
            trashAdapter.fromJson(text)?.projects
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun initialize() = withContext(Dispatchers.IO) {
        val entries = mutableListOf<ManifestEntry>()
        val accessor = getAccessorFn() ?: return@withContext

        // Cargar papelera primero para que syncFolders() no restaure proyectos eliminados
        val trashEntries = mutableListOf<TrashEntry>()
        var trashLoaded = false
        if (accessor.exists("trash.json")) {
            readTrashEntries(accessor.readText("trash.json"))?.let {
                trashEntries.addAll(it)
                trashLoaded = true
            }
        }
        if (!trashLoaded && accessor.exists("trash.json.bak")) {
            readTrashEntries(accessor.readText("trash.json.bak"))?.let {
                trashEntries.addAll(it)
                trashLoaded = true
            }
        }
        _trashedProjects.value = trashEntries.sortedByDescending { it.deletedAt }

        var manifestLoaded = false
        if (accessor.exists("manifest.json")) {
            val loaded = readManifestEntries(accessor, accessor.readText("manifest.json"))
            if (loaded != null) {
                entries.addAll(loaded)
                manifestLoaded = true
            }
        }

        // Fallback: si manifest.json falta o está corrupto, intentar recuperar desde manifest.json.bak
        if (!manifestLoaded && accessor.exists("manifest.json.bak")) {
            val loadedBak = readManifestEntries(accessor, accessor.readText("manifest.json.bak"))
            if (loadedBak != null) {
                entries.addAll(loadedBak)
                manifestLoaded = true
            }
        }

        _projectSummaries.value = entries.sortedByDescending { it.updatedAt }

        if (accessor.exists("templates.json")) {
            try {
                accessor.readText("templates.json")?.let { text ->
                    templatesAdapter.fromJson(text)?.let {
                        _customTemplates.value = it
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Si el manifest faltaba o estaba corrupto/vacío, reconstruir desde las carpetas del workspace
        if (!manifestLoaded || (entries.isEmpty() && trashEntries.isEmpty())) {
            syncFolders()
        } else {
            saveManifest()
        }
    }

    /**
     * Intenta leer un [ProjectData] desde un directorio (relativo al [accessor]).
     * Soporta el formato actual (`project_data.json`), backup (`project_data.json.bak`) y migración legacy.
     */
    private suspend fun readProjectFromDirectory(
        accessor: WorkspaceAccessor,
        dir: String
    ): Pair<ProjectData, Boolean>? {
        val prefix = if (dir.isEmpty()) "" else "$dir/"
        val dataFile = "${prefix}project_data.json"
        val bakFile = "${prefix}project_data.json.bak"

        suspend fun parseText(text: String): Pair<ProjectData, Boolean>? {
            try {
                projectAdapter.fromJson(text)?.let { return it to false }
            } catch (_: Exception) {
                // Intentar formato legacy
                try {
                    legacyAdapter.fromJson(text)?.let { legacy ->
                        val fallbackUuid = dir.substringAfterLast("/").ifBlank { java.util.UUID.randomUUID().toString() }
                        val converted = ProjectData(
                            uuid = fallbackUuid,
                            name = legacy.project.name,
                            createdAt = legacy.project.createdAt,
                            updatedAt = legacy.project.updatedAt,
                            reportLabel = legacy.project.reportLabel,
                            showHeaderLabel = legacy.project.showHeaderLabel,
                            showHeaderDate = legacy.project.showHeaderDate,
                            headerCompany = legacy.project.headerCompany,
                            headerCompanySub = legacy.project.headerCompanySub,
                            headerTitle = legacy.project.headerTitle,
                            showHeaderBox = legacy.project.showHeaderBox,
                            showHeaderTitle = legacy.project.showHeaderTitle,
                            visits = emptyList(),
                            blocks = legacy.blocks.map { b ->
                                BlockData(
                                    uuid = java.util.UUID.randomUUID().toString(),
                                    type = b.type,
                                    content = b.content,
                                    sequence = b.sequence,
                                    isHalfWidth = b.isHalfWidth
                                )
                            }
                        )
                        return converted to true
                    }
                } catch (_: Exception) {
                }
            }
            return null
        }

        if (accessor.exists(dataFile)) {
            accessor.readText(dataFile)?.let { text ->
                parseText(text)?.let { return it }
            }
        }
        if (accessor.exists(bakFile)) {
            accessor.readText(bakFile)?.let { bakText ->
                parseText(bakText)?.let { return it.first to true }
            }
        }
        return null
    }

    suspend fun syncFolders() = withContext(Dispatchers.IO) {
        val entries = _projectSummaries.value.toMutableList()
        val loadedUuids = entries.map { it.uuid }.toMutableSet()
        val trashedUuids = _trashedProjects.value.map { it.uuid }.toSet()
        val accessor = getAccessorFn() ?: return@withContext
        val dirs = accessor.listDirectories("")
        var changed = false
        for (dir in dirs) {
            if (dir in loadedUuids || dir in trashedUuids) continue
            val (projectData, needsSave) = readProjectFromDirectory(accessor, dir) ?: continue
            val effectiveUuid = dir
            val normalized = if (projectData.uuid != effectiveUuid) projectData.copy(uuid = effectiveUuid) else projectData
            if (needsSave || projectData.uuid != effectiveUuid) {
                accessor.writeText("$dir/project_data.json", projectAdapter.toJson(normalized))
            }
            entries.add(ManifestEntry(normalized.uuid, normalized.name, normalized.createdAt, normalized.updatedAt))
            loadedUuids.add(effectiveUuid)
            changed = true
        }
        if (changed) {
            _projectSummaries.value = entries.sortedByDescending { it.updatedAt }
            saveManifest()
        }
    }

    /**
     * Escanea una carpeta (o el workspace actual si [sourceUri] es null o coincide con el actual)
     * buscando proyectos válidos para importar al estilo Eclipse.
     */
    suspend fun scanFolderForProjects(sourceUri: String? = null): List<DetectedImportProject> = withContext(Dispatchers.IO) {
        val currentUri = getWorkspaceUriFn()
        val isCurrentWorkspace = sourceUri == null || (currentUri != null && sourceUri == currentUri)
        val sourceAccessor = if (isCurrentWorkspace) {
            getAccessorFn()
        } else {
            getAccessorForUriFn(sourceUri!!)
        } ?: return@withContext emptyList()

        val loadedUuids = _projectSummaries.value.map { it.uuid }.toSet()
        val trashedUuids = _trashedProjects.value.map { it.uuid }.toSet()
        val results = mutableListOf<DetectedImportProject>()

        suspend fun scanDir(relDir: String, depth: Int) {
            val parsed = readProjectFromDirectory(sourceAccessor, relDir)
            if (parsed != null) {
                val proj = parsed.first
                val effectiveUuid = if (isCurrentWorkspace && relDir.isNotEmpty()) relDir else proj.uuid
                if (isCurrentWorkspace && effectiveUuid in trashedUuids) return
                val alreadyExists = effectiveUuid in loadedUuids || proj.uuid in loadedUuids
                results.add(
                    DetectedImportProject(
                        folderPath = relDir,
                        project = proj.copy(uuid = effectiveUuid),
                        alreadyExistsInWorkspace = alreadyExists,
                        isFromCurrentWorkspace = isCurrentWorkspace
                    )
                )
                return // No descender dentro de la carpeta de un proyecto ya detectado
            }

            if (depth < 2) {
                val subDirs = sourceAccessor.listDirectories(relDir)
                for (sub in subDirs) {
                    if (sub.startsWith(".")) continue
                    val nextRel = if (relDir.isEmpty()) sub else "$relDir/$sub"
                    scanDir(nextRel, depth + 1)
                }
            }
        }

        scanDir("", 0)
        results.sortedWith(
            compareBy<DetectedImportProject> { it.alreadyExistsInWorkspace }
                .thenByDescending { it.project.updatedAt }
        )
    }

    private suspend fun copyDirectoryRecursive(
        sourceAccessor: WorkspaceAccessor,
        sourceRelDir: String,
        destAccessor: WorkspaceAccessor,
        destRelDir: String
    ) {
        val files = sourceAccessor.listFiles(sourceRelDir)
        for (fileName in files) {
            val srcFile = if (sourceRelDir.isEmpty()) fileName else "$sourceRelDir/$fileName"
            val dstFile = "$destRelDir/$fileName"
            sourceAccessor.readBytes(srcFile)?.let { bytes ->
                destAccessor.writeBytes(dstFile, bytes)
            }
        }
        val subDirs = sourceAccessor.listDirectories(sourceRelDir)
        for (sub in subDirs) {
            val srcSub = if (sourceRelDir.isEmpty()) sub else "$sourceRelDir/$sub"
            val dstSub = "$destRelDir/$sub"
            copyDirectoryRecursive(sourceAccessor, srcSub, destAccessor, dstSub)
        }
    }

    /**
     * Importa al workspace actual los proyectos seleccionados que aún no existan en él.
     * Devuelve el número de proyectos importados.
     */
    suspend fun importProjects(
        sourceUri: String?,
        projectsToImport: List<DetectedImportProject>
    ): Int = withContext(Dispatchers.IO) {
        val destAccessor = getAccessorFn() ?: return@withContext 0
        val currentEntries = _projectSummaries.value.toMutableList()
        val loadedUuids = currentEntries.map { it.uuid }.toMutableSet()
        var importedCount = 0

        for (item in projectsToImport) {
            if (item.alreadyExistsInWorkspace || item.project.uuid in loadedUuids) continue

            if (item.isFromCurrentWorkspace) {
                if (item.folderPath.isEmpty()) continue
                val targetUuid = item.folderPath
                if (targetUuid in loadedUuids) continue
                val normalized = item.project.copy(uuid = targetUuid)
                if (!destAccessor.exists("$targetUuid/project_data.json")) {
                    destAccessor.writeText("$targetUuid/project_data.json", projectAdapter.toJson(normalized))
                }
                currentEntries.add(ManifestEntry(normalized.uuid, normalized.name, normalized.createdAt, normalized.updatedAt))
                loadedUuids.add(targetUuid)
                importedCount++
            } else {
                val sourceAccessor = (if (sourceUri != null) getAccessorForUriFn(sourceUri) else null) ?: continue
                var targetUuid = item.project.uuid.ifBlank {
                    item.folderPath.substringAfterLast("/").ifBlank { java.util.UUID.randomUUID().toString() }
                }
                if (targetUuid in loadedUuids || destAccessor.exists("$targetUuid/project_data.json")) {
                    targetUuid = "${targetUuid}_${java.util.UUID.randomUUID().toString().take(4)}"
                }
                copyDirectoryRecursive(sourceAccessor, item.folderPath, destAccessor, targetUuid)
                val normalized = item.project.copy(uuid = targetUuid)
                destAccessor.writeText("$targetUuid/project_data.json", projectAdapter.toJson(normalized))
                currentEntries.add(ManifestEntry(normalized.uuid, normalized.name, normalized.createdAt, normalized.updatedAt))
                loadedUuids.add(targetUuid)
                importedCount++
            }
        }

        if (importedCount > 0) {
            _projectSummaries.value = currentEntries.sortedByDescending { it.updatedAt }
            saveManifest()
        }
        importedCount
    }

    suspend fun saveProject(project: ProjectData) = withContext(Dispatchers.IO) {
        val dataFile = "${project.uuid}/project_data.json"
        
        try {
            val accessor = getAccessorFn() ?: return@withContext
            val json = projectAdapter.toJson(project)
            accessor.writeText(dataFile, json)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        val current = _projectSummaries.value.toMutableList()
        val index = current.indexOfFirst { it.uuid == project.uuid }
        val newEntry = ManifestEntry(project.uuid, project.name, project.createdAt, project.updatedAt)
        if (index >= 0) {
            current[index] = newEntry
        } else {
            current.add(newEntry)
        }
        _projectSummaries.value = current.sortedByDescending { it.updatedAt }
        
        saveManifest()
    }

    /**
     * Mueve un proyecto a la papelera de reciclaje sin borrar sus archivos del disco.
     */
    suspend fun deleteProject(uuid: String) = withContext(Dispatchers.IO) {
        val existingEntry = _projectSummaries.value.find { it.uuid == uuid }
        val fallbackProj = if (existingEntry == null) getProject(uuid) else null
        val entryToTrash = when {
            existingEntry != null -> TrashEntry(
                uuid = existingEntry.uuid,
                name = existingEntry.name,
                createdAt = existingEntry.createdAt,
                updatedAt = existingEntry.updatedAt,
                deletedAt = System.currentTimeMillis()
            )
            fallbackProj != null -> TrashEntry(
                uuid = fallbackProj.uuid,
                name = fallbackProj.name,
                createdAt = fallbackProj.createdAt,
                updatedAt = fallbackProj.updatedAt,
                deletedAt = System.currentTimeMillis()
            )
            else -> null
        }

        _projectSummaries.value = _projectSummaries.value.filter { it.uuid != uuid }
        if (entryToTrash != null) {
            val updatedTrash = _trashedProjects.value.filter { it.uuid != uuid } + entryToTrash
            _trashedProjects.value = updatedTrash.sortedByDescending { it.deletedAt }
            saveTrash()
        }
        saveManifest()
    }

    /**
     * Recupera un proyecto desde la papelera de reciclaje y lo devuelve al manifest normal.
     */
    suspend fun restoreFromTrash(uuid: String): Boolean = withContext(Dispatchers.IO) {
        val trashEntry = _trashedProjects.value.find { it.uuid == uuid } ?: return@withContext false
        _trashedProjects.value = _trashedProjects.value.filter { it.uuid != uuid }

        val current = _projectSummaries.value.toMutableList()
        if (current.none { it.uuid == uuid }) {
            current.add(
                ManifestEntry(
                    uuid = trashEntry.uuid,
                    name = trashEntry.name,
                    createdAt = trashEntry.createdAt,
                    updatedAt = trashEntry.updatedAt
                )
            )
        }
        _projectSummaries.value = current.sortedByDescending { it.updatedAt }
        saveManifest()
        saveTrash()
        true
    }

    /**
     * Elimina definitivamente un proyecto de la papelera y borra su carpeta del disco.
     */
    suspend fun permanentlyDeleteFromTrash(uuid: String) = withContext(Dispatchers.IO) {
        val accessor = getAccessorFn() ?: return@withContext
        accessor.delete(uuid)
        _trashedProjects.value = _trashedProjects.value.filter { it.uuid != uuid }
        saveTrash()
    }

    suspend fun getProject(uuid: String): ProjectData? = withContext(Dispatchers.IO) {
        val accessor = getAccessorFn() ?: return@withContext null
        val dataFile = "$uuid/project_data.json"
        val bakFile = "$uuid/project_data.json.bak"
        
        // Intentar leer archivo principal
        if (accessor.exists(dataFile)) {
            try {
                accessor.readText(dataFile)?.let { text ->
                    val project = projectAdapter.fromJson(text)
                    if (project != null) return@withContext project
                }
            } catch (e: Exception) {
                System.err.println("[JsonProjectStore] ERROR: project_data.json corrupto para $uuid: ${e.message}")
            }
        }
        
        // Fallback: intentar recuperar desde backup
        if (accessor.exists(bakFile)) {
            try {
                accessor.readText(bakFile)?.let { bakText ->
                    val project = projectAdapter.fromJson(bakText)
                    if (project != null) {
                        System.err.println("[JsonProjectStore] RECUPERADO: proyecto $uuid restaurado desde backup")
                        // Restaurar el archivo principal desde el backup válido
                        accessor.writeText(dataFile, bakText)
                        return@withContext project
                    }
                }
            } catch (e2: Exception) {
                System.err.println("[JsonProjectStore] ERROR: backup también corrupto para $uuid: ${e2.message}")
            }
        }
        
        return@withContext null
    }

    private suspend fun saveManifest() {
        try {
            val accessor = getAccessorFn() ?: return
            val manifest = ManifestData(version = 1, projects = _projectSummaries.value)
            val json = manifestAdapter.toJson(manifest)
            accessor.writeText("manifest.json", json)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun saveTrash() {
        try {
            val accessor = getAccessorFn() ?: return
            val trash = TrashData(version = 1, projects = _trashedProjects.value)
            val json = trashAdapter.toJson(trash)
            accessor.writeText("trash.json", json)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun saveCustomTemplate(template: CustomTemplateData) = withContext(Dispatchers.IO) {
        val current = _customTemplates.value.toMutableList()
        val index = current.indexOfFirst { it.uuid == template.uuid }
        if (index >= 0) current[index] = template else current.add(template)
        _customTemplates.value = current
        saveTemplates()
    }

    suspend fun deleteCustomTemplate(uuid: String) = withContext(Dispatchers.IO) {
        _customTemplates.value = _customTemplates.value.filter { it.uuid != uuid }
        saveTemplates()
    }

    private suspend fun saveTemplates() {
        try {
            val accessor = getAccessorFn() ?: return
            val json = templatesAdapter.toJson(_customTemplates.value)
            accessor.writeText("templates.json", json)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
