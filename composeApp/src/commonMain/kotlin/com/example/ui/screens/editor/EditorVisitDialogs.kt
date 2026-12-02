package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomTemplateData
import com.example.data.VisitData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Selector reutilizable de fecha (DatePicker Material 3) y hora (HH:mm) para visitas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitDateTimeField(
    dateMillis: Long,
    onDateChange: (Long) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDate = remember(dateMillis) {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(dateMillis))
    }
    var timeText by remember(dateMillis) {
        mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(dateMillis)))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = "Seleccionar fecha", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Fecha: $formattedDate", fontSize = 13.sp)
        }

        OutlinedTextField(
            value = timeText,
            onValueChange = { input ->
                val filtered = input.filter { it.isDigit() || it == ':' }.take(5)
                timeText = filtered
                val parts = filtered.split(":")
                if (parts.size == 2) {
                    val h = parts[0].toIntOrNull()
                    val m = parts[1].toIntOrNull()
                    if (h != null && m != null && h in 0..23 && m in 0..59) {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = dateMillis
                            set(Calendar.HOUR_OF_DAY, h)
                            set(Calendar.MINUTE, m)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onDateChange(cal.timeInMillis)
                    }
                }
            },
            label = { Text("Hora") },
            placeholder = { Text("HH:mm") },
            singleLine = true,
            modifier = Modifier.width(96.dp)
        )
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(dateMillis) {
            val localCal = Calendar.getInstance().apply { timeInMillis = dateMillis }
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                timeInMillis = dateMillis
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            }
                            onDateChange(localCal.timeInMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun CreateVisitDialog(
    showDialog: Boolean,
    activeTab: Int,
    customTemplates: List<CustomTemplateData>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, notes: String, template: String, category: String, date: Long) -> Unit
) {
    if (!showDialog) return

    var visitTitleInput by remember { mutableStateOf("") }
    var visitNotesInput by remember { mutableStateOf("") }
    var visitDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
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

                VisitDateTimeField(
                    dateMillis = visitDateMillis,
                    onDateChange = { visitDateMillis = it }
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
                        onConfirm(visitTitleInput.trim(), visitNotesInput.trim(), selectedVisitTemplate, cat, visitDateMillis)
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
    var visitDateMillis by remember(visit) { mutableStateOf(visit.date) }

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
                VisitDateTimeField(
                    dateMillis = visitDateMillis,
                    onDateChange = { visitDateMillis = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (visitTitleInput.isNotBlank()) {
                        onConfirm(
                            visit.copy(
                                title = visitTitleInput.trim(),
                                notes = visitNotesInput.trim(),
                                date = visitDateMillis
                            )
                        )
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
