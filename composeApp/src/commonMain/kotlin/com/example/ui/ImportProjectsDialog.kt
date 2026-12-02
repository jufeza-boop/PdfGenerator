package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DetectedImportProject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diálogo estilo Eclipse para detectar proyectos en una carpeta (actual o externa)
 * e importar al workspace aquellos que aún no existen en él.
 */
@Composable
fun ImportProjectsDialog(
    currentWorkspaceUri: String?,
    sourceUri: String?,
    scanResults: List<DetectedImportProject>,
    isScanning: Boolean,
    isImporting: Boolean,
    onScanFolder: (String?) -> Unit,
    onImportSelected: (List<DetectedImportProject>) -> Unit,
    onDismiss: () -> Unit
) {
    var showExternalFolderPicker by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Al abrir el diálogo, escanear el workspace actual por defecto
    LaunchedEffect(Unit) {
        onScanFolder(null)
    }

    // Cada vez que cambian los resultados del escaneo, seleccionar por defecto los importables
    LaunchedEffect(scanResults) {
        selectedIds = scanResults
            .filter { !it.alreadyExistsInWorkspace }
            .map { "${it.folderPath}::${it.project.uuid}" }
            .toSet()
    }

    if (showExternalFolderPicker) {
        PlatformFolderSelector(onFolderSelected = { uri ->
            showExternalFolderPicker = false
            if (uri != null) {
                onScanFolder(uri)
            }
        })
    }

    val importableResults = remember(scanResults) {
        scanResults.filter { !it.alreadyExistsInWorkspace }
    }
    val selectedProjects = remember(scanResults, selectedIds) {
        scanResults.filter { !it.alreadyExistsInWorkspace && "${it.folderPath}::${it.project.uuid}" in selectedIds }
    }

    Dialog(onDismissRequest = { if (!isImporting) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Importar Proyectos",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Detecta proyectos existentes en una carpeta y los añade al workspace.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Selector de carpeta origen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Carpeta a escanear:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (sourceUri == null || sourceUri == currentWorkspaceUri) {
                            "Workspace actual (${currentWorkspaceUri ?: "Por defecto"})"
                        } else {
                            sourceUri
                        },
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showExternalFolderPicker = true },
                            enabled = !isScanning && !isImporting,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Examinar carpeta...", fontSize = 12.sp)
                        }
                        if (sourceUri != null && sourceUri != currentWorkspaceUri) {
                            TextButton(
                                onClick = { onScanFolder(null) },
                                enabled = !isScanning && !isImporting,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Usar workspace actual", fontSize = 12.sp)
                            }
                        } else {
                            IconButton(
                                onClick = { onScanFolder(sourceUri) },
                                enabled = !isScanning && !isImporting,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reescanear", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Cabecera de resultados y selección rápida
                if (!isScanning && scanResults.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${scanResults.size} detectados • ${importableResults.size} nuevos",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (importableResults.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        selectedIds = importableResults.map { "${it.folderPath}::${it.project.uuid}" }.toSet()
                                    },
                                    enabled = !isImporting,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Todos", fontSize = 12.sp)
                                }
                                TextButton(
                                    onClick = { selectedIds = emptySet() },
                                    enabled = !isImporting,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Ninguno", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Lista de proyectos detectados
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 300.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isScanning -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Buscando proyectos...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        scanResults.isEmpty() -> {
                            Text(
                                text = "No se encontraron proyectos válidos (project_data.json) en esta carpeta.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(
                                    items = scanResults,
                                    key = { "${it.folderPath}::${it.project.uuid}" }
                                ) { item ->
                                    val key = "${item.folderPath}::${item.project.uuid}"
                                    val isChecked = key in selectedIds
                                    ImportProjectRow(
                                        item = item,
                                        checked = isChecked,
                                        enabled = !item.alreadyExistsInWorkspace && !isImporting,
                                        onToggle = {
                                            selectedIds = if (isChecked) selectedIds - key else selectedIds + key
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Botones de acción
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isImporting
                    ) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onImportSelected(selectedProjects) },
                        enabled = selectedProjects.isNotEmpty() && !isScanning && !isImporting
                    ) {
                        if (isImporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Importando...")
                        } else {
                            Text("Importar (${selectedProjects.size})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportProjectRow(
    item: DetectedImportProject,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val formattedDate = remember(item.project.updatedAt) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(item.project.updatedAt))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.alreadyExistsInWorkspace) 0.55f else 1f)
            .background(
                if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                RoundedCornerShape(8.dp)
            )
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = if (enabled) { { onToggle() } } else null,
            enabled = enabled
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.project.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${item.folderPath.ifEmpty { "(carpeta raíz)" }} • $formattedDate",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.alreadyExistsInWorkspace) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Ya existe",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}
