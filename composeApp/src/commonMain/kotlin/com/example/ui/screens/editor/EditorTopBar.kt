package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProjectData
import com.example.ui.theme.BrandGreySupport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorTopBar(
    project: ProjectData,
    isDirty: Boolean,
    isGeneratingPdf: Boolean,
    activeTab: Int,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onSaveProjectAsTemplate: (String) -> Unit,
    onSaveVisitAsTemplate: (String, String) -> Unit,
    onExportPdf: () -> Unit,
    onExportSingleVisit: (String) -> Unit,
    onRequireExitConfirmation: () -> Unit
) {
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showPdfDropdown by remember { mutableStateOf(false) }

    Column {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = project.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Editor de Bloques",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = {
                    if (isDirty) {
                        onRequireExitConfirmation()
                    } else {
                        onBack()
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            },
            actions = {
                // Undo (Deshacer)
                IconButton(
                    onClick = onUndo,
                    enabled = isDirty
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Deshacer cambios",
                        tint = if (isDirty) MaterialTheme.colorScheme.primary else BrandGreySupport.copy(alpha = 0.5f)
                    )
                }

                // Save (Guardar)
                IconButton(
                    onClick = onSave,
                    enabled = isDirty
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Guardar cambios",
                        tint = if (isDirty) MaterialTheme.colorScheme.primary else BrandGreySupport.copy(alpha = 0.5f)
                    )
                }

                // Save as Template
                IconButton(onClick = { showSaveTemplateDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = "Guardar como plantilla",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (showSaveTemplateDialog) {
                    SaveTemplateDialog(
                        activeTab = activeTab,
                        project = project,
                        onSaveProjectAsTemplate = onSaveProjectAsTemplate,
                        onSaveVisitAsTemplate = onSaveVisitAsTemplate,
                        onDismiss = { showSaveTemplateDialog = false }
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                if (isGeneratingPdf) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp).padding(end = 12.dp))
                } else {
                    Box {
                        IconButton(onClick = { showPdfDropdown = true }) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Generar PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        DropdownMenu(
                            expanded = showPdfDropdown,
                            onDismissRequest = { showPdfDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Reporte Completo (Parte Común + Visitas)", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showPdfDropdown = false
                                    onExportPdf()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sólo Parte Común / Configuración", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showPdfDropdown = false
                                    onExportSingleVisit("") // export mode COMMON_ONLY
                                }
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun SaveTemplateDialog(
    activeTab: Int,
    project: ProjectData,
    onSaveProjectAsTemplate: (String) -> Unit,
    onSaveVisitAsTemplate: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var templateName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar como Plantilla") },
        text = {
            Column {
                Text("Nombre de la plantilla:", fontSize = 13.sp)
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (templateName.isNotBlank()) {
                    if (activeTab == 0) {
                        onSaveProjectAsTemplate(templateName)
                    } else {
                        val selectedVisitId = project.visits.getOrNull(activeTab - 1)?.uuid
                        if (selectedVisitId != null) {
                            onSaveVisitAsTemplate(templateName, selectedVisitId)
                        }
                    }
                    onDismiss()
                }
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun ExitConfirmationDialog(
    onSaveAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Cambios sin guardar",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Text(
                text = "Tienes cambios sin guardar en el editor de bloques de este proyecto. ¿Qué deseas hacer?",
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onSaveAndExit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Guardar y salir")
            }
        },
        dismissButton = {
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDiscardAndExit) {
                    Text(
                        text = "Descartar",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}
