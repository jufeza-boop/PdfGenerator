package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandGreySupport
import com.example.ui.theme.BrandNavBg
import com.example.ui.theme.BrandOutline

@Composable
fun EditorBottomBar(
    textInput: String,
    onTextInputChange: (String) -> Unit,
    onSendQuickNote: () -> Unit,
    onAddPhotoClick: () -> Unit,
    onAddSignatureClick: () -> Unit,
    onAddTitleClick: () -> Unit,
    onAddFooterClick: () -> Unit,
    onAddTableClick: () -> Unit,
    onAddChecklistClick: () -> Unit,
    onAddChecklistTableClick: () -> Unit,
    onExportPdf: () -> Unit
) {
    Surface(
        color = BrandNavBg,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .border(
                1.dp,
                BrandOutline.copy(alpha = 0.5f),
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Zona rápida de texto
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = onTextInputChange,
                    placeholder = { Text("Escribe una nota rápida...") },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 120.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = BrandOutline
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onSendQuickNote,
                    enabled = textInput.isNotBlank(),
                    modifier = Modifier
                        .background(
                            if (textInput.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            CircleShape
                        )
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Añadir nota",
                        tint = if (textInput.isNotBlank()) Color.White else BrandGreySupport
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Barra de botones de tipos de bloque
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        ToolbarButton(
                            icon = Icons.Default.AddAPhoto,
                            label = "Imágenes",
                            onClick = onAddPhotoClick
                        )
                    }
                    item {
                        ToolbarButton(
                            icon = Icons.Default.Gesture,
                            label = "Firma",
                            onClick = onAddSignatureClick
                        )
                    }
                    item {
                        ToolbarButton(
                            icon = Icons.AutoMirrored.Filled.Subject,
                            label = "Título",
                            onClick = onAddTitleClick
                        )
                    }
                    item {
                        ToolbarButton(
                            icon = Icons.Default.Info,
                            label = "Footer",
                            onClick = onAddFooterClick
                        )
                    }
                    item {
                        ToolbarButton(
                            icon = Icons.AutoMirrored.Filled.List,
                            label = "Tabla",
                            onClick = onAddTableClick
                        )
                    }
                    item {
                        ToolbarButton(
                            icon = Icons.Default.CheckBox,
                            label = "Checklist",
                            onClick = onAddChecklistClick
                        )
                    }
                    item {
                        ToolbarButton(
                            icon = Icons.Default.GridOn,
                            label = "Ch. Tabla",
                            onClick = onAddChecklistTableClick
                        )
                    }
                }

                // Botón Pill Exportar PDF
                Button(
                    onClick = onExportPdf,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp), // Pill
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier.widthIn(min = 90.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Exportar PDF",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "PDF",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
