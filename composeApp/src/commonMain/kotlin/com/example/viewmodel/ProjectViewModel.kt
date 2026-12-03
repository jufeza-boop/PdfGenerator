package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectViewModel(
    private val repository: ProjectRepository,
    private val workspaceManager: WorkspaceManager,
    private val store: JsonProjectStore
) : ViewModel() {

    // List of all projects for the dashboard
    val projectSummaries: StateFlow<List<ManifestEntry>> = repository.projectSummaries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val trashedProjects: StateFlow<List<TrashEntry>> = repository.trashedProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val customTemplates: StateFlow<List<CustomTemplateData>> = repository.customTemplates
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _workspaceConfigured = MutableStateFlow(workspaceManager.getAccessor() != null)
    val workspaceConfigured: StateFlow<Boolean> = _workspaceConfigured.asStateFlow()

    private val _showTemplateManagement = MutableStateFlow(false)
    val showTemplateManagement: StateFlow<Boolean> = _showTemplateManagement.asStateFlow()

    private val _isLoadingProjects = MutableStateFlow(true)
    val isLoadingProjects: StateFlow<Boolean> = _isLoadingProjects.asStateFlow()

    fun setShowTemplateManagement(show: Boolean) {
        _showTemplateManagement.value = show
    }

    fun setWorkspaceUri(uri: String) {
        workspaceManager.saveWorkspaceUri(uri)
        _workspaceConfigured.value = true
        viewModelScope.launch {
            _isLoadingProjects.value = true
            store.initialize()
            _isLoadingProjects.value = false
        }
    }

    // Selected project state
    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    // Retrieve active details reactively using selected ID mapping
    private val _selectedProject = MutableStateFlow<ProjectData?>(null)
    val selectedProject: StateFlow<ProjectData?> = _selectedProject.asStateFlow()

    // Draft blocks state of currently editing project
    private val _draftBlocks = MutableStateFlow<List<BlockData>>(emptyList())
    val draftBlocks: StateFlow<List<BlockData>> = _draftBlocks.asStateFlow()

    private val _originalBlocks = MutableStateFlow<List<BlockData>>(emptyList())
    val originalBlocks: StateFlow<List<BlockData>> = _originalBlocks.asStateFlow()

    // Determine if user made any edits
    val isDirty: StateFlow<Boolean> = combine(_draftBlocks, _originalBlocks) { draft, original ->
        draft != original
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Export PDF generation process states
    private val _generatedPdfFile = MutableStateFlow<File?>(null)
    val generatedPdfFile: StateFlow<File?> = _generatedPdfFile.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    private val _isUploadingCloud = MutableStateFlow(false)
    val isUploadingCloud: StateFlow<Boolean> = _isUploadingCloud.asStateFlow()

    private val _uploadSuccess = MutableSharedFlow<Boolean>()
    val uploadSuccess: SharedFlow<Boolean> = _uploadSuccess.asSharedFlow()

    init {
        viewModelScope.launch {
            if (workspaceManager.getAccessor() != null) {
                _isLoadingProjects.value = true
                store.initialize()
                _isLoadingProjects.value = false
            } else {
                _isLoadingProjects.value = false
            }
        }
    }

    fun selectProject(id: String?) {
        _selectedProjectId.value = id
        _generatedPdfFile.value = null // reset preview when changing project
        if (id != null) {
            viewModelScope.launch {
                if (id.startsWith("template_")) {
                    val templateId = id.removePrefix("template_")
                    val template = store.customTemplates.value.find { it.uuid == templateId }
                    if (template != null) {
                        _selectedProject.value = ProjectData(
                            uuid = id,
                            name = template.name,
                            headerCompany = template.headerCompany ?: "",
                            headerCompanySub = template.headerCompanySub ?: "",
                            headerTitle = template.headerTitle ?: "",
                            blocks = template.blocks,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        val blocks = template.blocks.sortedBy { it.sequence }
                        _originalBlocks.value = blocks
                        _draftBlocks.value = blocks
                    }
                } else {
                    val projectWithBlocks = repository.getProjectById(id)
                    if (projectWithBlocks != null) {
                        _selectedProject.value = projectWithBlocks
                        val blocks = projectWithBlocks.blocks.sortedBy { it.sequence }
                        _originalBlocks.value = blocks
                        _draftBlocks.value = blocks
                    }
                }
            }
        } else {
            _selectedProject.value = null
            _originalBlocks.value = emptyList()
            _draftBlocks.value = emptyList()
        }
    }

    fun createProject(name: String, templateType: String = "NONE", onCreated: (String) -> Unit = {}) = viewModelScope.launch {
        val projectId = repository.createProject(name, templateType)
        onCreated(projectId)
    }

    fun deleteProject(uuid: String) {
        viewModelScope.launch {
            store.deleteProject(uuid)
            if (_selectedProjectId.value == uuid) {
                _selectedProjectId.value = null
                _selectedProject.value = null
            }
        }
    }

    fun addTextBlock(text: String, visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        val currentDraft = _draftBlocks.value.toMutableList()
        val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
        
        val newBlock = BlockData(
            uuid = "draft_${UUID.randomUUID()}",
            type = BlockType.TEXT.name,
            content = text,
            sequence = nextSequence,
            visitUuid = visitId
        )
        currentDraft.add(newBlock)
        _draftBlocks.value = currentDraft.toList()
    }

    fun addImageBlock(inputStream: InputStream, visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            try {
                val filePath = repository.copyImageToLocalFile(projectId, inputStream)
                val currentDraft = _draftBlocks.value.toMutableList()
                
                // Deduplicación: verificar si ya existe un bloque con la misma imagen
                val alreadyExists = currentDraft.any { 
                    it.type == BlockType.IMAGE.name && 
                    it.content == filePath && 
                    it.visitUuid == visitId 
                }
                if (alreadyExists) return@launch
                
                val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
                
                val newBlock = BlockData(
                    uuid = "draft_${UUID.randomUUID()}",
                    type = BlockType.IMAGE.name,
                    content = filePath,
                    sequence = nextSequence,
                    visitUuid = visitId
                )
                currentDraft.add(newBlock)
                _draftBlocks.value = currentDraft.toList()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addSignatureBlock(signatureBytes: ByteArray, visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            try {
                val filePath = repository.saveSignatureToLocalFile(projectId, signatureBytes)
                val currentDraft = _draftBlocks.value.toMutableList()
                val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
                
                val newBlock = BlockData(
                    uuid = "draft_${UUID.randomUUID()}",
                    type = BlockType.SIGNATURE.name,
                    content = filePath,
                    sequence = nextSequence,
                    visitUuid = visitId
                )
                currentDraft.add(newBlock)
                _draftBlocks.value = currentDraft.toList()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addTitleBlock(text: String, visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        val currentDraft = _draftBlocks.value.toMutableList()
        val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
        
        val newBlock = BlockData(
            uuid = "draft_${UUID.randomUUID()}",
            type = BlockType.TITLE.name,
            content = text,
            sequence = nextSequence,
            visitUuid = visitId
        )
        currentDraft.add(newBlock)
        _draftBlocks.value = currentDraft.toList()
    }

    fun addFooterBlock(text: String, visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        val currentDraft = _draftBlocks.value.toMutableList()
        val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
        
        val newBlock = BlockData(
            uuid = "draft_${UUID.randomUUID()}",
            type = BlockType.FOOTER.name,
            content = text,
            sequence = nextSequence,
            visitUuid = visitId
        )
        currentDraft.add(newBlock)
        _draftBlocks.value = currentDraft.toList()
    }

    fun addTableBlock(visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        val json = repository.getDefaultTableBlockJson()
        
        val currentDraft = _draftBlocks.value.toMutableList()
        val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
        
        currentDraft.add(BlockData(uuid = "draft_${UUID.randomUUID()}", type = BlockType.TABLE.name, content = json, sequence = nextSequence, visitUuid = visitId))
        _draftBlocks.value = currentDraft.toList()
    }

    fun addChecklistBlock(visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        val json = repository.getDefaultChecklistBlockJson()
        
        val currentDraft = _draftBlocks.value.toMutableList()
        val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
        
        currentDraft.add(BlockData(uuid = "draft_${UUID.randomUUID()}", type = BlockType.CHECKLIST.name, content = json, sequence = nextSequence, visitUuid = visitId))
        _draftBlocks.value = currentDraft.toList()
    }

    fun addChecklistTableBlock(visitId: String? = null) {
        val projectId = _selectedProjectId.value ?: return
        val json = repository.getDefaultChecklistTableBlockJson()
        
        val currentDraft = _draftBlocks.value.toMutableList()
        val nextSequence = (currentDraft.maxOfOrNull { it.sequence } ?: -1) + 1
        
        currentDraft.add(BlockData(uuid = "draft_${UUID.randomUUID()}", type = BlockType.CHECKLIST_TABLE.name, content = json, sequence = nextSequence, visitUuid = visitId))
        _draftBlocks.value = currentDraft.toList()
    }

    fun moveBlockUp(block: BlockData) {
        val currentDraft = _draftBlocks.value.toMutableList()
        val index = currentDraft.indexOfFirst { it.uuid == block.uuid }
        if (index > 0) {
            val elementCurrent = currentDraft[index]
            val elementPrev = currentDraft[index - 1]
            
            // Swap in list and update their sequences
            currentDraft[index] = elementPrev.copy(sequence = elementCurrent.sequence)
            currentDraft[index - 1] = elementCurrent.copy(sequence = elementPrev.sequence)
            
            _draftBlocks.value = currentDraft.toList()
        }
    }

    fun moveBlockDown(block: BlockData) {
        val currentDraft = _draftBlocks.value.toMutableList()
        val index = currentDraft.indexOfFirst { it.uuid == block.uuid }
        if (index >= 0 && index < currentDraft.size - 1) {
            val elementCurrent = currentDraft[index]
            val elementNext = currentDraft[index + 1]
            
            // Swap in list and update their sequences
            currentDraft[index] = elementNext.copy(sequence = elementCurrent.sequence)
            currentDraft[index + 1] = elementCurrent.copy(sequence = elementNext.sequence)
            
            _draftBlocks.value = currentDraft.toList()
        }
    }

    fun toggleBlockWidth(block: BlockData) {
        val currentDraft = _draftBlocks.value.map {
            if (it.uuid == block.uuid) {
                it.copy(isHalfWidth = !it.isHalfWidth)
            } else {
                it
            }
        }
        _draftBlocks.value = currentDraft.toList()
    }

    fun updateBlockText(block: BlockData, newText: String) {
        val currentDraft = _draftBlocks.value.map {
            if (it.uuid == block.uuid) {
                it.copy(content = newText)
            } else {
                it
            }
        }
        _draftBlocks.value = currentDraft.toList()
    }

    fun updateProjectInfo(
        name: String,
        reportLabel: String,
        showHeaderLabel: Boolean,
        showHeaderDate: Boolean,
        headerCompany: String,
        headerCompanySub: String,
        headerTitle: String,
        showHeaderBox: Boolean,
        showHeaderTitle: Boolean
    ) {
        val project = selectedProject.value ?: return
        viewModelScope.launch {
            if (project.uuid.startsWith("template_")) {
                val templateId = project.uuid.removePrefix("template_")
                val template = store.customTemplates.value.find { it.uuid == templateId }
                if (template != null) {
                    val updatedTemplate = template.copy(
                        name = name,
                        headerCompany = headerCompany,
                        headerCompanySub = headerCompanySub,
                        headerTitle = headerTitle
                    )
                    store.saveCustomTemplate(updatedTemplate)
                }
            } else {
                val updated = project.copy(
                    name = name,
                    reportLabel = reportLabel,
                    showHeaderLabel = showHeaderLabel,
                    showHeaderDate = showHeaderDate,
                    headerCompany = headerCompany,
                    headerCompanySub = headerCompanySub,
                    headerTitle = headerTitle,
                    showHeaderBox = showHeaderBox,
                    showHeaderTitle = showHeaderTitle,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateProject(updated)
                _selectedProject.value = updated
            }
        }
    }

    fun updateSignatureDrawing(blockUuid: String, signatureBytes: ByteArray) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            try {
                val filePath = repository.saveSignatureToLocalFile(projectId, signatureBytes)
                val currentDraft = _draftBlocks.value.map {
                    if (it.uuid == blockUuid) {
                        val parts = it.content.split("|")
                        val labelText = parts.getOrNull(1)?.ifBlank { "" } ?: ""
                        val subtitleText = parts.getOrNull(2)?.ifBlank { "" } ?: ""
                        val newContent = "$filePath|$labelText|$subtitleText"
                        it.copy(content = newContent)
                    } else {
                        it
                    }
                }
                _draftBlocks.value = currentDraft.toList()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteBlock(block: BlockData) {
        val currentDraft = _draftBlocks.value.filter { it.uuid != block.uuid }
        _draftBlocks.value = currentDraft.toList()
    }

    fun saveDraft(onSaved: () -> Unit = {}) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            val draft = _draftBlocks.value

            if (projectId.startsWith("template_")) {
                val templateId = projectId.removePrefix("template_")
                val template = store.customTemplates.value.find { it.uuid == templateId }
                if (template != null) {
                    val updatedBlocks = draft.mapIndexed { idx, block -> 
                        val newBlock = if (block.uuid.startsWith("draft_")) {
                            block.copy(uuid = UUID.randomUUID().toString(), sequence = idx)
                        } else {
                            block.copy(sequence = idx)
                        }
                        newBlock
                    }
                    val updatedTemplate = template.copy(blocks = updatedBlocks)
                    store.saveCustomTemplate(updatedTemplate)
                    _originalBlocks.value = updatedBlocks
                    _draftBlocks.value = updatedBlocks
                    onSaved()
                }
                return@launch
            }

            // Construir lista final de bloques en memoria con UUIDs permanentes
            val finalBlocks = draft.mapIndexed { idx, block ->
                if (block.uuid.startsWith("draft_")) {
                    block.copy(uuid = UUID.randomUUID().toString(), sequence = idx)
                } else {
                    block.copy(sequence = idx)
                }
            }

            // Una sola escritura atómica que reemplaza todos los bloques
            // y limpia archivos huérfanos de bloques eliminados
            repository.saveAllBlocks(projectId, finalBlocks)

            // Recargar desde disco para sincronizar estado
            val freshProject = repository.getProjectById(projectId)
            if (freshProject != null) {
                _selectedProject.value = freshProject
                val sorted = freshProject.blocks.sortedBy { it.sequence }
                _originalBlocks.value = sorted
                _draftBlocks.value = sorted
            }
            onSaved()
        }
    }

    fun discardChanges() {
        _draftBlocks.value = _originalBlocks.value
    }

    fun createVisit(title: String, notes: String, templateType: String = "NONE", date: Long = System.currentTimeMillis(), category: String = "VISIT") {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.createVisit(projectId, title, notes, templateType, date, category)
            val freshProject = repository.getProjectById(projectId)
            if (freshProject != null) {
                _selectedProject.value = freshProject
                val sorted = freshProject.blocks.sortedBy { it.sequence }
                _originalBlocks.value = sorted
                _draftBlocks.value = sorted
            }
        }
    }

    fun deleteVisit(visit: VisitData) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.deleteVisit(projectId, visit.uuid)
            val freshProject = repository.getProjectById(projectId)
            if (freshProject != null) {
                _selectedProject.value = freshProject
                val sorted = freshProject.blocks.sortedBy { it.sequence }
                _originalBlocks.value = sorted
                _draftBlocks.value = sorted
            }
        }
    }

    fun updateVisit(visit: VisitData) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.updateVisit(projectId, visit)
            val freshProject = repository.getProjectById(projectId)
            if (freshProject != null) {
                _selectedProject.value = freshProject
                val sorted = freshProject.blocks.sortedBy { it.sequence }
                _originalBlocks.value = sorted
                _draftBlocks.value = sorted
            }
        }
    }

    /**
     * Actualiza y persiste el criterio de ordenación de visitas del proyecto activo.
     * Mantiene intacto el borrador de bloques en curso para no descartar cambios sin guardar.
     */
    fun updateVisitSortOrder(sortField: VisitSortField, ascending: Boolean) {
        val project = _selectedProject.value ?: return
        val sortedVisits = project.visits.sortedByConfig(sortField.name, ascending)
        val updated = project.copy(
            visits = sortedVisits,
            visitSortField = sortField.name,
            visitSortAscending = ascending,
            updatedAt = System.currentTimeMillis()
        )
        _selectedProject.value = updated
        if (!project.uuid.startsWith("template_")) {
            viewModelScope.launch {
                repository.updateVisitSortOrder(project.uuid, sortField, ascending)
            }
        }
    }

    fun exportPdf(exportMode: PdfExportMode = PdfExportMode.FULL_REPORT, singleVisitId: String? = null) {
        val project = selectedProject.value ?: return
        val currentDraft = _draftBlocks.value
        val draftProject = project.copy(blocks = currentDraft)
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            try {
                val pdfFile = repository.generatePdf(draftProject, exportMode, singleVisitId)
                _generatedPdfFile.value = pdfFile
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    fun uploadPdfToCloud() {
        val file = _generatedPdfFile.value ?: return
        viewModelScope.launch {
            _isUploadingCloud.value = true
            try {
                val success = repository.uploadPdfToCloudMock(file)
                _uploadSuccess.emit(success)
            } catch (e: Exception) {
                e.printStackTrace()
                _uploadSuccess.emit(false)
            } finally {
                _isUploadingCloud.value = false
            }
        }
    }

    fun clearPdfPreviewState() {
        _generatedPdfFile.value = null
    }

    suspend fun resolveAbsolutePath(relativePath: String): String {
        val projectId = _selectedProjectId.value ?: return relativePath
        return repository.workspaceManager.getAccessor()?.getAbsolutePath("$projectId/$relativePath") ?: relativePath
    }

    fun saveProjectAsTemplate(name: String) {
        val project = selectedProject.value ?: return
        val currentDraft = _draftBlocks.value.filter { it.visitUuid == null }
        viewModelScope.launch {
            val templateUuid = UUID.randomUUID().toString()
            repository.copyMediaForTemplate(project.uuid, templateUuid, currentDraft)
            val template = CustomTemplateData(
                uuid = templateUuid,
                name = name,
                target = "PROJECT",
                blocks = currentDraft,
                headerCompany = project.headerCompany,
                headerCompanySub = project.headerCompanySub,
                headerTitle = project.headerTitle
            )
            store.saveCustomTemplate(template)
        }
    }

    fun saveVisitAsTemplate(name: String, visitUuid: String) {
        val projectId = _selectedProjectId.value ?: return
        val currentDraft = _draftBlocks.value.filter { it.visitUuid == visitUuid }
        val normalizedDraft = currentDraft.map { it.copy(visitUuid = null) }
        viewModelScope.launch {
            val templateUuid = UUID.randomUUID().toString()
            repository.copyMediaForTemplate(projectId, templateUuid, normalizedDraft)
            val template = CustomTemplateData(
                uuid = templateUuid,
                name = name,
                target = "VISIT",
                blocks = normalizedDraft
            )
            store.saveCustomTemplate(template)
        }
    }

    fun createNewVisitTemplate(name: String) {
        viewModelScope.launch {
            val templateUuid = UUID.randomUUID().toString()
            val template = CustomTemplateData(
                uuid = templateUuid,
                name = name,
                target = "VISIT",
                blocks = emptyList()
            )
            store.saveCustomTemplate(template)
            _showTemplateManagement.value = false
            selectProject("template_$templateUuid")
        }
    }

    fun renameCustomTemplate(uuid: String, newName: String) {
        viewModelScope.launch {
            val template = store.customTemplates.value.find { it.uuid == uuid }
            if (template != null) {
                store.saveCustomTemplate(template.copy(name = newName))
            }
        }
    }

    fun deleteCustomTemplate(uuid: String) {
        viewModelScope.launch {
            store.deleteCustomTemplate(uuid)
        }
    }

    // --- Importación de proyectos (estilo Eclipse) ---
    private val _importScanResults = MutableStateFlow<List<DetectedImportProject>>(emptyList())
    val importScanResults: StateFlow<List<DetectedImportProject>> = _importScanResults.asStateFlow()

    private val _isScanningImport = MutableStateFlow(false)
    val isScanningImport: StateFlow<Boolean> = _isScanningImport.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importSourceUri = MutableStateFlow<String?>(null)
    val importSourceUri: StateFlow<String?> = _importSourceUri.asStateFlow()

    fun getCurrentWorkspaceUri(): String? = workspaceManager.getWorkspaceUri()

    fun scanImportFolder(sourceUri: String? = null) {
        _importSourceUri.value = sourceUri
        viewModelScope.launch {
            _isScanningImport.value = true
            _importScanResults.value = repository.scanFolderForProjects(sourceUri)
            _isScanningImport.value = false
        }
    }

    fun importSelectedProjects(selected: List<DetectedImportProject>, onCompleted: (Int) -> Unit) {
        viewModelScope.launch {
            _isImporting.value = true
            val count = repository.importProjects(_importSourceUri.value, selected)
            _isImporting.value = false
            onCompleted(count)
        }
    }

    fun clearImportState() {
        _importScanResults.value = emptyList()
        _importSourceUri.value = null
        _isScanningImport.value = false
        _isImporting.value = false
    }

    // --- Papelera de reciclaje ---
    fun restoreFromTrash(uuid: String, onRestored: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val restored = repository.restoreFromTrash(uuid)
            onRestored(restored)
        }
    }

    fun permanentlyDeleteFromTrash(uuid: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.permanentlyDeleteFromTrash(uuid)
            onDeleted()
        }
    }
}
