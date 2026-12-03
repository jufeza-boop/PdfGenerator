package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.BrandBg
import java.io.InputStream

@Composable
fun ProjectEditorScreen(
    project: ProjectData,
    blocks: List<BlockData>,
    customTemplates: List<CustomTemplateData>,
    isDirty: Boolean,
    isGeneratingPdf: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onAddTextBlock: (String, String?) -> Unit,
    onSaveTextBlockEdit: (BlockData, String) -> Unit,
    onDeleteBlock: (BlockData) -> Unit,
    onImageSelected: (InputStream, String?) -> Unit,
    onAddSignatureClick: (String?) -> Unit,
    onDrawSignatureClick: (BlockData) -> Unit,
    onUpdateProjectInfo: (String, String, Boolean, Boolean, String, String, String, Boolean, Boolean) -> Unit,
    onExportPdf: () -> Unit,
    onMoveBlockUp: (BlockData) -> Unit,
    onMoveBlockDown: (BlockData) -> Unit,
    onToggleBlockWidth: (BlockData) -> Unit,
    onAddTitleBlock: (String, String?) -> Unit,
    onAddFooterBlock: (String, String?) -> Unit,
    onAddTableBlock: (String?) -> Unit,
    onAddChecklistBlock: (String?) -> Unit,
    onAddChecklistTableBlock: (String?) -> Unit,
    onAddVisit: (String, String, String, String, Long) -> Unit,
    onDeleteVisit: (VisitData) -> Unit,
    onUpdateVisit: (VisitData) -> Unit,
    onChangeVisitSortOrder: (VisitSortField, Boolean) -> Unit,
    onExportSingleVisit: (String) -> Unit,
    onResolvePath: suspend (String) -> String,
    onSaveProjectAsTemplate: (String) -> Unit,
    onSaveVisitAsTemplate: (String, String) -> Unit
) {
    var textInputToInsert by remember { mutableStateOf("") }
    var focusedBlockIdToEdit by remember { mutableStateOf<String?>(null) }
    var runningDraftEditVal by remember { mutableStateOf("") }
    var showExitConfirmation by remember { mutableStateOf(false) }

    var targetVisitIdForImage by remember { mutableStateOf<String?>(null) }
    var showImagePicker by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(0) } // 0: Parte Común, 1: Visitas, 2: Doc/Controles

    // Interceptar botón atrás físico o gestual
    PlatformBackHandler(enabled = true) {
        if (isDirty) {
            showExitConfirmation = true
        } else {
            onBack()
        }
    }

    if (showExitConfirmation) {
        ExitConfirmationDialog(
            onSaveAndExit = {
                showExitConfirmation = false
                onSave()
                onBack()
            },
            onDiscardAndExit = {
                showExitConfirmation = false
                onUndo()
                onBack()
            },
            onDismiss = { showExitConfirmation = false }
        )
    }

    if (showImagePicker) {
        PlatformImagePicker(
            onImageSelected = { stream, visitId ->
                onImageSelected(stream, visitId)
                showImagePicker = false
            },
            visitId = targetVisitIdForImage
        )
    }

    Scaffold(
        topBar = {
            EditorTopBar(
                project = project,
                isDirty = isDirty,
                isGeneratingPdf = isGeneratingPdf,
                activeTab = activeTab,
                onBack = onBack,
                onSave = onSave,
                onUndo = onUndo,
                onSaveProjectAsTemplate = onSaveProjectAsTemplate,
                onSaveVisitAsTemplate = onSaveVisitAsTemplate,
                onExportPdf = onExportPdf,
                onExportSingleVisit = onExportSingleVisit,
                onRequireExitConfirmation = { showExitConfirmation = true }
            )
        },
        bottomBar = {
            EditorBottomBar(
                textInput = textInputToInsert,
                onTextInputChange = { textInputToInsert = it },
                onSendQuickNote = {
                    if (textInputToInsert.isNotBlank()) {
                        onAddTextBlock(textInputToInsert.trim(), null)
                        textInputToInsert = ""
                    }
                },
                onAddPhotoClick = {
                    targetVisitIdForImage = null
                    showImagePicker = true
                },
                onAddSignatureClick = { onAddSignatureClick(null) },
                onAddTitleClick = { onAddTitleBlock("Nuevo Título de Sección", null) },
                onAddFooterClick = { onAddFooterBlock("Pie de página y observaciones finales.", null) },
                onAddTableClick = { onAddTableBlock(null) },
                onAddChecklistClick = { onAddChecklistBlock(null) },
                onAddChecklistTableClick = { onAddChecklistTableBlock(null) },
                onExportPdf = onExportPdf
            )
        }
    ) { paddingValues ->

        var showCreateVisitDialog by remember { mutableStateOf(false) }
        var visitToEdit by remember { mutableStateOf<VisitData?>(null) }
        var visitToDeleteConfirm by remember { mutableStateOf<VisitData?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(BrandBg)
        ) {
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Parte Común / Config", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Visitas de Obra (${project.visits.count { it.category == "VISIT" }})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    icon = { Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("Doc. / Controles (${project.visits.count { it.category == "DOCUMENTATION" }})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    icon = { Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            val filteredBlocksByTab = remember(blocks, activeTab) {
                if (activeTab == 0) {
                    blocks.filter { it.visitUuid == null || it.visitUuid == "" }
                } else {
                    emptyList()
                }
            }

            val sortedBlocks = remember(filteredBlocksByTab) {
                filteredBlocksByTab.sortedBy { it.sequence }
            }

            val groupedRows = remember(sortedBlocks) {
                val result = mutableListOf<List<BlockData>>()
                var i = 0
                while (i < sortedBlocks.size) {
                    val block = sortedBlocks[i]
                    if (block.isHalfWidth) {
                        val nextBlock = sortedBlocks.getOrNull(i + 1)
                        if (nextBlock != null && nextBlock.isHalfWidth) {
                            result.add(listOf(block, nextBlock))
                            i += 2
                        } else {
                            result.add(listOf(block))
                            i += 1
                        }
                    } else {
                        result.add(listOf(block))
                        i += 1
                    }
                }
                result
            }

            @Composable
            fun RenderSingleBlock(block: BlockData) {
                BlockItemView(
                    block = block,
                    isEditing = focusedBlockIdToEdit == block.uuid,
                    editValue = runningDraftEditVal,
                    onEditValueChange = { runningDraftEditVal = it },
                    onStartEdit = {
                        focusedBlockIdToEdit = block.uuid
                        if (block.type == BlockType.SIGNATURE.name) {
                            val parts = block.content.split("|")
                            val label = parts.getOrNull(1) ?: "Firma de Validación"
                            val subtitle = parts.getOrNull(2) ?: "Firma Autorizada"
                            runningDraftEditVal = "$label|$subtitle"
                        } else {
                            runningDraftEditVal = block.content
                        }
                    },
                    onCancelEdit = { focusedBlockIdToEdit = null },
                    onSaveEdit = {
                        if (block.type == BlockType.SIGNATURE.name) {
                            val parts = block.content.split("|")
                            val filePath = parts[0]
                            val editParts = runningDraftEditVal.split("|")
                            val labelText = editParts.getOrNull(0)?.trim() ?: "Firma de Validación"
                            val subtitleText = editParts.getOrNull(1)?.trim() ?: "Firma Autorizada"
                            val newContent = "$filePath|$labelText|$subtitleText"
                            onSaveTextBlockEdit(block, newContent)
                        } else {
                            onSaveTextBlockEdit(block, runningDraftEditVal.trim())
                        }
                        focusedBlockIdToEdit = null
                    },
                    onDelete = { onDeleteBlock(block) },
                    onMoveUp = { onMoveBlockUp(block) },
                    onMoveDown = { onMoveBlockDown(block) },
                    onToggleWidth = { onToggleBlockWidth(block) },
                    onSaveDirectEdit = { newContent ->
                        onSaveTextBlockEdit(block, newContent)
                        focusedBlockIdToEdit = null
                    },
                    onDrawSignature = { onDrawSignatureClick(block) },
                    onResolvePath = onResolvePath
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (activeTab == 0) {
                    val commonListState = androidx.compose.foundation.lazy.rememberLazyListState()
                    PlatformLazyColumnWithScrollbar(
                        state = commonListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "header_settings") {
                            HeaderSettingsCard(
                                project = project,
                                onUpdateProjectInfo = onUpdateProjectInfo
                            )
                        }

                        if (sortedBlocks.isEmpty()) {
                            item(key = "empty_placeholder") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Proyecto vacío",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Inserta notas escritas, fotos del terreno o firmas autorizadas usando las herramientas de abajo.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.outline,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        } else {
                            items(groupedRows, key = { row -> row.joinToString("-") { it.uuid } }) { rowBlocks ->
                                if (rowBlocks.size == 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1.5f)) {
                                            RenderSingleBlock(rowBlocks[0])
                                        }
                                        Box(modifier = Modifier.weight(1.5f)) {
                                            RenderSingleBlock(rowBlocks[1])
                                        }
                                    }
                                } else {
                                    val block = rowBlocks[0]
                                    if (block.isHalfWidth) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Box(modifier = Modifier.fillMaxWidth(0.5f).padding(end = 8.dp)) {
                                                RenderSingleBlock(block)
                                            }
                                        }
                                    } else {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            RenderSingleBlock(block)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeTab == 1 || activeTab == 2) {
                    EditorVisitsTab(
                        project = project,
                        blocks = blocks,
                        activeTab = activeTab,
                        onChangeVisitSortOrder = onChangeVisitSortOrder,
                        onOpenCreateVisitDialog = { showCreateVisitDialog = true },
                        onEditVisit = { visitToEdit = it },
                        onDeleteVisitConfirm = { visitToDeleteConfirm = it },
                        onExportSingleVisit = onExportSingleVisit,
                        onAddTextBlock = onAddTextBlock,
                        onAddPhotoClick = { visitId ->
                            targetVisitIdForImage = visitId
                            showImagePicker = true
                        },
                        onAddSignatureClick = onAddSignatureClick,
                        onAddTitleBlock = onAddTitleBlock,
                        onAddTableBlock = onAddTableBlock,
                        onAddChecklistBlock = onAddChecklistBlock,
                        onAddChecklistTableBlock = onAddChecklistTableBlock,
                        renderSingleBlock = { RenderSingleBlock(it) }
                    )
                }
            }

            // Diálogos de gestión de visitas
            CreateVisitDialog(
                showDialog = showCreateVisitDialog,
                activeTab = activeTab,
                customTemplates = customTemplates,
                onDismiss = { showCreateVisitDialog = false },
                onConfirm = { title, notes, template, category, date ->
                    onAddVisit(title, notes, template, category, date)
                    showCreateVisitDialog = false
                }
            )

            EditVisitDialog(
                visit = visitToEdit,
                onDismiss = { visitToEdit = null },
                onConfirm = { updated ->
                    onUpdateVisit(updated)
                    visitToEdit = null
                }
            )

            DeleteVisitConfirmDialog(
                visit = visitToDeleteConfirm,
                onDismiss = { visitToDeleteConfirm = null },
                onConfirm = { target ->
                    onDeleteVisit(target)
                    visitToDeleteConfirm = null
                }
            )
        }
    }
}
