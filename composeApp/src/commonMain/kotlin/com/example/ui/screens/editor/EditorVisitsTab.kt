package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockData
import com.example.data.ProjectData
import com.example.data.VisitData
import com.example.data.VisitSortField
import com.example.data.sortedVisits
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EditorVisitsTab(
    project: ProjectData,
    blocks: List<BlockData>,
    activeTab: Int,
    onChangeVisitSortOrder: (VisitSortField, Boolean) -> Unit,
    onOpenCreateVisitDialog: () -> Unit,
    onEditVisit: (VisitData) -> Unit,
    onDeleteVisitConfirm: (VisitData) -> Unit,
    onExportSingleVisit: (String) -> Unit,
    onAddTextBlock: (String, String?) -> Unit,
    onAddPhotoClick: (String?) -> Unit,
    onAddSignatureClick: (String?) -> Unit,
    onAddTitleBlock: (String, String?) -> Unit,
    onAddTableBlock: (String?) -> Unit,
    onAddChecklistBlock: (String?) -> Unit,
    onAddChecklistTableBlock: (String?) -> Unit,
    renderSingleBlock: @Composable (BlockData) -> Unit
) {
    val currentCategory = if (activeTab == 1) "VISIT" else "DOCUMENTATION"
    val sortField = remember(project.visitSortField) {
        VisitSortField.entries.find { it.name == project.visitSortField } ?: VisitSortField.DATE
    }
    val sortAscending = project.visitSortAscending
    val filteredVisits = remember(project.visits, project.visitSortField, project.visitSortAscending, currentCategory) {
        project.sortedVisits(currentCategory)
    }
    val buttonText = if (activeTab == 1) "Añadir Nueva Visita" else "Añadir Nuevo Control"
    val emptyTextTitle = if (activeTab == 1) "Aún no hay visitas registradas" else "Aún no hay controles registrados"
    val emptyTextDesc = if (activeTab == 1) "Cada visita guardará sus propios bloques, fotos, firmas e informes." else "Cada control guardará sus propios bloques, fotos y documentación."

    val visitsScrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(visitsScrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onOpenCreateVisitDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(buttonText)
            }

            if (filteredVisits.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ordenar:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilterChip(
                        selected = sortField == VisitSortField.DATE,
                        onClick = {
                            val newAscending = if (sortField == VisitSortField.DATE) !sortAscending else sortAscending
                            onChangeVisitSortOrder(VisitSortField.DATE, newAscending)
                        },
                        label = { Text("Fecha", fontSize = 12.sp) },
                        leadingIcon = if (sortField == VisitSortField.DATE) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = sortField == VisitSortField.NAME,
                        onClick = {
                            val newAscending = if (sortField == VisitSortField.NAME) !sortAscending else sortAscending
                            onChangeVisitSortOrder(VisitSortField.NAME, newAscending)
                        },
                        label = { Text("Nombre", fontSize = 12.sp) },
                        leadingIcon = if (sortField == VisitSortField.NAME) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    AssistChip(
                        onClick = { onChangeVisitSortOrder(sortField, !sortAscending) },
                        label = { Text(if (sortAscending) "↑ Ascendente" else "↓ Descendente", fontSize = 12.sp) }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Orden guardado",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (filteredVisits.isEmpty()) {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (activeTab == 1) Icons.Default.Event else Icons.AutoMirrored.Filled.Assignment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            emptyTextTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            emptyTextDesc,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                filteredVisits.forEach { visit ->
                    key(visit.uuid) {
                    val visitBlocks = remember(blocks, visit.uuid) {
                        blocks.filter { it.visitUuid == visit.uuid }.sortedBy { it.sequence }
                    }
                    val formattedDate = remember(visit.date) {
                        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(visit.date))
                    }
                    var expanded by remember { mutableStateOf(false) }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // Cabecera superior de la visita
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expanded = !expanded }
                                    .padding(bottom = if (expanded) 8.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (expanded) "Minimizar" else "Expandir",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Column {
                                        Text(
                                            text = visit.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = formattedDate,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { onEditVisit(visit) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteVisitConfirm(visit) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                    Button(
                                        onClick = { onExportSingleVisit(visit.uuid) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(24.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = "Imprimir Visita PDF",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Visita PDF",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column {
                                    if (visit.notes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = visit.notes,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(8.dp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Bloques asociados a esta visita
                                    if (visitBlocks.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "Sin contenido. Añade bloques usando las opciones de abajo.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.outline,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            visitBlocks.forEach { block ->
                                                renderSingleBlock(block)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Chips de inserción rápida para esta visita
                                    Text(
                                        "AÑADIR BLOQUE A ESTA VISITA:",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AssistChip(
                                            onClick = { onAddTextBlock("Nueva nota de visita", visit.uuid) },
                                            label = { Text("Nota", fontSize = 11.sp) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        AssistChip(
                                            onClick = { onAddPhotoClick(visit.uuid) },
                                            label = { Text("Fotos", fontSize = 11.sp) },
                                            leadingIcon = { Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        AssistChip(
                                            onClick = { onAddSignatureClick(visit.uuid) },
                                            label = { Text("Firma", fontSize = 11.sp) },
                                            leadingIcon = { Icon(Icons.Default.Gesture, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        AssistChip(
                                            onClick = { onAddTitleBlock("Subtítulo de Visita", visit.uuid) },
                                            label = { Text("Título", fontSize = 11.sp) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Subject, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        AssistChip(
                                            onClick = { onAddTableBlock(visit.uuid) },
                                            label = { Text("Tabla", fontSize = 11.sp) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        AssistChip(
                                            onClick = { onAddChecklistBlock(visit.uuid) },
                                            label = { Text("Checklist", fontSize = 11.sp) },
                                            leadingIcon = { Icon(Icons.Default.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        AssistChip(
                                            onClick = { onAddChecklistTableBlock(visit.uuid) },
                                            label = { Text("Ch. Tabla", fontSize = 11.sp) },
                                            leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
        PlatformColumnScrollbar(
            state = visitsScrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(end = 2.dp)
        )
    }
}
