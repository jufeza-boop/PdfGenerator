package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomTemplateData
import com.example.data.VisitData

@Composable
fun CreateVisitDialog(
    showDialog: Boolean,
    activeTab: Int,
    customTemplates: List<CustomTemplateData>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, notes: String, template: String, category: String) -> Unit
) {
    if (!showDialog) return

    var visitTitleInput by remember { mutableStateOf("") }
    var visitNotesInput by remember { mutableStateOf("") }
    var selectedVisitTemplate by remember { mutableStateOf("NONE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear Nueva Visita", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = visitTitleInput,
                    onValueChange = { visitTitleInput = it },
                    label = { Text("Título de Visita") },
                    placeholder = { Text("Ej. Visita de Cimentación") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = visitNotesInput,
                    onValueChange = { visitNotesInput = it },
                    label = { Text("Notas / Observaciones") },
                    placeholder = { Text("Describe brevemente el estado de la obra...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Instanciar plantilla para esta visita:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Opción 1: Visita Vacía
                TemplateOptionCard(
                    title = "Visita Vacía",
                    description = "Agregar visita sin secciones predefinidas.",
                    icon = Icons.Default.Add,
                    isSelected = selectedVisitTemplate == "NONE",
                    onClick = { selectedVisitTemplate = "NONE" }
                )

                // Opción 2: Dirección de Obra
                TemplateOptionCard(
                    title = "Dirección de Obra",
                    description = "Asistentes de obra, estado actual de los trabajos, reportaje fotográfico y firmas.",
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    isSelected = selectedVisitTemplate == "DIRECCION_OBRA",
                    onClick = { selectedVisitTemplate = "DIRECCION_OBRA" }
                )

                // Opción 3: Coordinación de Seguridad y Salud
                TemplateOptionCard(
                    title = "Coordinación de Seguridad y Salud",
                    description = "Tabla de control de acceso, checklist completo de seguridad colectiva/EPIs y medidas correctivas.",
                    icon = Icons.Default.Security,
                    isSelected = selectedVisitTemplate == "COORDINACION_CSS",
                    onClick = { selectedVisitTemplate = "COORDINACION_CSS" }
                )

                // Plantillas personalizadas
                customTemplates.filter { it.target == "VISIT" }.forEach { template ->
                    TemplateOptionCard(
                        title = template.name,
                        description = "Plantilla personalizada de visita.",
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        isSelected = selectedVisitTemplate == template.uuid,
                        onClick = { selectedVisitTemplate = template.uuid }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (visitTitleInput.isNotBlank()) {
                        val cat = if (activeTab == 1) "VISIT" else "DOCUMENTATION"
                        onConfirm(visitTitleInput.trim(), visitNotesInput.trim(), selectedVisitTemplate, cat)
                    }
                },
                enabled = visitTitleInput.isNotBlank()
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun EditVisitDialog(
    visit: VisitData?,
    onDismiss: () -> Unit,
    onConfirm: (VisitData) -> Unit
) {
    if (visit == null) return

    var visitTitleInput by remember(visit) { mutableStateOf(visit.title) }
    var visitNotesInput by remember(visit) { mutableStateOf(visit.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar Visita", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = visitTitleInput,
                    onValueChange = { visitTitleInput = it },
                    label = { Text("Título de Visita") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = visitNotesInput,
                    onValueChange = { visitNotesInput = it },
                    label = { Text("Notas / Observaciones") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (visitTitleInput.isNotBlank()) {
                        onConfirm(visit.copy(title = visitTitleInput.trim(), notes = visitNotesInput.trim()))
                    }
                },
                enabled = visitTitleInput.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun DeleteVisitConfirmDialog(
    visit: VisitData?,
    onDismiss: () -> Unit,
    onConfirm: (VisitData) -> Unit
) {
    if (visit == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Eliminar esta visita?", fontWeight = FontWeight.Bold) },
        text = { Text("Se eliminará esta visita permanentemente junto con todo su contenido asociado.") },
        confirmButton = {
            Button(
                onClick = { onConfirm(visit) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Eliminar", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
