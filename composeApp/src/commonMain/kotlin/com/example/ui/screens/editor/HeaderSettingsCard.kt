package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProjectData
import java.util.Locale

@Composable
fun HeaderSettingsCard(
    project: ProjectData,
    onUpdateProjectInfo: (String, String, Boolean, Boolean, String, String, String, Boolean, Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(16.dp)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Configuración de Cabecera",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Edita el logotipo/empresa de cabecera y el diseño general",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Colapsar" else "Expandir",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))

                // Toggle para habilitar cabecera multicapa (tabla)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = project.showHeaderBox,
                        onCheckedChange = { isChecked ->
                            onUpdateProjectInfo(
                                project.name,
                                project.reportLabel,
                                project.showHeaderLabel,
                                project.showHeaderDate,
                                project.headerCompany,
                                project.headerCompanySub,
                                project.headerTitle,
                                isChecked,
                                project.showHeaderTitle
                            )
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Habilitar Cabecera Multicapa (Tabla)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Muestra una cabecera profesional con Logo/Empresa, Título y Paginación en todas las hojas",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                if (project.showHeaderBox) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "VISTA PREVIA DE CABECERA EN PDF:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    // Vista previa visual de cabecera
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(4.dp))
                            .padding(0.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            // Columna izquierda (Empresa) - 40%
                            Column(
                                modifier = Modifier
                                    .weight(0.40f)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = project.headerCompany.ifBlank { "Nombre de la empresa" },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF9A6640), // cobre / marrón
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = project.headerCompanySub.ifBlank { "ARQUITECTO TÉCNICO..." },
                                    fontSize = 5.5.sp,
                                    lineHeight = 7.sp,
                                    color = Color(0xFF6B7280),
                                    maxLines = 3
                                )
                            }

                            // Divisor 1
                            VerticalDivider(color = Color(0xFFE5E7EB), modifier = Modifier.fillMaxHeight())

                            // Columna central (Título con fondo gris) - 42%
                            Box(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight()
                                    .background(Color(0xFFF3F4F6))
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = project.headerTitle.ifBlank { "INFORME DE VISITA A OBRA" }.uppercase(Locale.getDefault()),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111827),
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Divisor 2
                            VerticalDivider(color = Color(0xFFE5E7EB), modifier = Modifier.fillMaxHeight())

                            // Columna derecha (Paginación) - 18%
                            Box(
                                modifier = Modifier
                                    .weight(0.18f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Pág. 1 de 2",
                                    fontSize = 8.5.sp,
                                    color = Color(0xFF4B5563),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Campo editable: Nombre Empresa
                    var headerCompValue by remember(project.headerCompany) { mutableStateOf(project.headerCompany) }
                    OutlinedTextField(
                        value = headerCompValue,
                        onValueChange = {
                            headerCompValue = it
                            onUpdateProjectInfo(
                                project.name,
                                project.reportLabel,
                                project.showHeaderLabel,
                                project.showHeaderDate,
                                it,
                                project.headerCompanySub,
                                project.headerTitle,
                                project.showHeaderBox,
                                project.showHeaderTitle
                            )
                        },
                        placeholder = { Text("Nombre o Nombre de Empresa") },
                        label = { Text("Firma / Empresa (Cabecera Izq.)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Campo editable: Subtítulo
                    var headerCompSubValue by remember(project.headerCompanySub) { mutableStateOf(project.headerCompanySub) }
                    OutlinedTextField(
                        value = headerCompSubValue,
                        onValueChange = {
                            headerCompSubValue = it
                            onUpdateProjectInfo(
                                project.name,
                                project.reportLabel,
                                project.showHeaderLabel,
                                project.showHeaderDate,
                                project.headerCompany,
                                it,
                                project.headerTitle,
                                project.showHeaderBox,
                                project.showHeaderTitle
                            )
                        },
                        placeholder = { Text("Ej. Especialidades, título, dirección...") },
                        label = { Text("Detalles Corporativos (Subtítulo Izq.)", fontSize = 11.sp) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Campo editable: Título Centro
                    var headerTitleValue by remember(project.headerTitle) { mutableStateOf(project.headerTitle) }
                    OutlinedTextField(
                        value = headerTitleValue,
                        onValueChange = {
                            headerTitleValue = it
                            onUpdateProjectInfo(
                                project.name,
                                project.reportLabel,
                                project.showHeaderLabel,
                                project.showHeaderDate,
                                project.headerCompany,
                                project.headerCompanySub,
                                it,
                                project.showHeaderBox,
                                project.showHeaderTitle
                            )
                        },
                        placeholder = { Text("Ej. INFORME DE VISITA A OBRA") },
                        label = { Text("Título en Centro de Cabecera", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Título del proyecto en el cuerpo
                var projName by remember(project.name) { mutableStateOf(project.name) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = project.showHeaderTitle,
                        onCheckedChange = { isChecked ->
                            onUpdateProjectInfo(
                                project.name,
                                project.reportLabel,
                                project.showHeaderLabel,
                                project.showHeaderDate,
                                project.headerCompany,
                                project.headerCompanySub,
                                project.headerTitle,
                                project.showHeaderBox,
                                isChecked
                            )
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mostrar título del proyecto",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Controla si el nombre del proyecto aparece en el cuerpo del reporte",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = projName,
                    onValueChange = {
                        projName = it
                        onUpdateProjectInfo(
                            it,
                            project.reportLabel,
                            project.showHeaderLabel,
                            project.showHeaderDate,
                            project.headerCompany,
                            project.headerCompanySub,
                            project.headerTitle,
                            project.showHeaderBox,
                            project.showHeaderTitle
                        )
                    },
                    placeholder = { Text("Nombre del Proyecto") },
                    label = { Text("Título Principal del Proyecto (Cuerpo)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Literal de categoría de reporte
                var repLabel by remember(project.reportLabel) { mutableStateOf(project.reportLabel) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = project.showHeaderLabel,
                        onCheckedChange = { isChecked ->
                            onUpdateProjectInfo(
                                project.name,
                                project.reportLabel,
                                isChecked,
                                project.showHeaderDate,
                                project.headerCompany,
                                project.headerCompanySub,
                                project.headerTitle,
                                project.showHeaderBox,
                                project.showHeaderTitle
                            )
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mostrar literal superior",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Categoría o tipo de reporte del cuerpo (Modificable / Ocultable)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                if (project.showHeaderLabel) {
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = repLabel,
                        onValueChange = {
                            repLabel = it
                            onUpdateProjectInfo(
                                project.name,
                                it,
                                project.showHeaderLabel,
                                project.showHeaderDate,
                                project.headerCompany,
                                project.headerCompanySub,
                                project.headerTitle,
                                project.showHeaderBox,
                                project.showHeaderTitle
                            )
                        },
                        placeholder = { Text("Ej. REPORTE DE PROYECTO") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Fecha en PDF
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = project.showHeaderDate,
                        onCheckedChange = { isChecked ->
                            onUpdateProjectInfo(
                                project.name,
                                project.reportLabel,
                                project.showHeaderLabel,
                                isChecked,
                                project.headerCompany,
                                project.headerCompanySub,
                                project.headerTitle,
                                project.showHeaderBox,
                                project.showHeaderTitle
                            )
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Mostrar fecha en el PDF",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Registrará la fecha de creación del reporte",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}
