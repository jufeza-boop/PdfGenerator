package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockData
import com.example.data.BlockType
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Composable
fun BlockItemView(
    block: BlockData,
    isEditing: Boolean,
    editValue: String,
    onEditValueChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleWidth: () -> Unit,
    onSaveDirectEdit: ((String) -> Unit)? = null,
    onDrawSignature: (() -> Unit)? = null,
    onResolvePath: suspend (String) -> String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .testTag("block_item_${block.uuid}"),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Cabecera: insignia del tipo de bloque y controles adaptables a ancho medio
            val (icon, typeLabel, badgeColor) = when (block.type) {
                BlockType.TEXT.name -> Triple(Icons.AutoMirrored.Filled.Notes, "OBSERVACIONES", MaterialTheme.colorScheme.primary)
                BlockType.IMAGE.name -> Triple(Icons.Default.Photo, "REGISTRO FOTOGRÁFICO", MaterialTheme.colorScheme.secondary)
                BlockType.SIGNATURE.name -> Triple(Icons.Default.Draw, "FIRMA DE VALIDACIÓN", MaterialTheme.colorScheme.tertiary)
                BlockType.TITLE.name -> Triple(Icons.AutoMirrored.Filled.Subject, "TÍTULO DE SECCIÓN", MaterialTheme.colorScheme.primary)
                BlockType.FOOTER.name -> Triple(Icons.Default.Info, "NOTAS AL PIE", MaterialTheme.colorScheme.outline)
                BlockType.TABLE.name -> Triple(Icons.AutoMirrored.Filled.List, "TABLA DE DATOS", MaterialTheme.colorScheme.primary)
                BlockType.CHECKLIST.name -> Triple(Icons.Default.CheckBox, "CHECKLIST / TAREAS", MaterialTheme.colorScheme.secondary)
                BlockType.CHECKLIST_TABLE.name -> Triple(Icons.Default.GridOn, "TABLA DE CHEQUEO", MaterialTheme.colorScheme.primary)
                else -> Triple(Icons.Default.Info, "DESCONOCIDO", MaterialTheme.colorScheme.outline)
            }

            if (block.isHalfWidth) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = typeLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BlockActionIconButton(
                            icon = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Subir bloque",
                            onClick = onMoveUp,
                            tint = MaterialTheme.colorScheme.primary,
                            iconSize = 20.dp
                        )
                        BlockActionIconButton(
                            icon = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Bajar bloque",
                            onClick = onMoveDown,
                            tint = MaterialTheme.colorScheme.primary,
                            iconSize = 20.dp
                        )
                        BlockActionIconButton(
                            icon = if (block.isHalfWidth) Icons.Default.SwapHoriz else Icons.Default.Fullscreen,
                            contentDescription = "Alternar ancho",
                            onClick = onToggleWidth,
                            tint = MaterialTheme.colorScheme.primary,
                            iconSize = 18.dp
                        )
                        BlockActionIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Borrar bloque",
                            onClick = onDelete,
                            tint = MaterialTheme.colorScheme.error,
                            iconSize = 18.dp
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = typeLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            letterSpacing = 1.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BlockActionIconButton(
                            icon = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Subir bloque",
                            onClick = onMoveUp,
                            tint = MaterialTheme.colorScheme.primary,
                            iconSize = 20.dp
                        )
                        BlockActionIconButton(
                            icon = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Bajar bloque",
                            onClick = onMoveDown,
                            tint = MaterialTheme.colorScheme.primary,
                            iconSize = 20.dp
                        )
                        BlockActionIconButton(
                            icon = if (block.isHalfWidth) Icons.Default.SwapHoriz else Icons.Default.Fullscreen,
                            contentDescription = "Alternar ancho",
                            onClick = onToggleWidth,
                            tint = MaterialTheme.colorScheme.primary,
                            iconSize = 18.dp
                        )
                        BlockActionIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Borrar bloque",
                            onClick = onDelete,
                            tint = MaterialTheme.colorScheme.error,
                            iconSize = 18.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

            when (block.type) {
                BlockType.TEXT.name -> TextBlockContentRenderer(
                    block = block,
                    isEditing = isEditing,
                    editValue = editValue,
                    onEditValueChange = onEditValueChange,
                    onStartEdit = onStartEdit,
                    onSaveEdit = onSaveEdit,
                    onCancelEdit = onCancelEdit
                )
                BlockType.TITLE.name -> TitleBlockContentRenderer(
                    block = block,
                    isEditing = isEditing,
                    editValue = editValue,
                    onEditValueChange = onEditValueChange,
                    onStartEdit = onStartEdit,
                    onSaveEdit = onSaveEdit,
                    onCancelEdit = onCancelEdit
                )
                BlockType.FOOTER.name -> FooterBlockContentRenderer(
                    block = block,
                    isEditing = isEditing,
                    editValue = editValue,
                    onEditValueChange = onEditValueChange,
                    onStartEdit = onStartEdit,
                    onSaveEdit = onSaveEdit,
                    onCancelEdit = onCancelEdit
                )
                BlockType.TABLE.name -> TableBlockContentRenderer(
                    block = block,
                    moshi = moshi,
                    isEditing = isEditing,
                    onStartEdit = onStartEdit,
                    onCancelEdit = onCancelEdit,
                    onSaveDirectEdit = onSaveDirectEdit
                )
                BlockType.CHECKLIST.name -> ChecklistBlockContentRenderer(
                    block = block,
                    moshi = moshi,
                    isEditing = isEditing,
                    onStartEdit = onStartEdit,
                    onCancelEdit = onCancelEdit,
                    onSaveDirectEdit = onSaveDirectEdit
                )
                BlockType.CHECKLIST_TABLE.name -> ChecklistTableBlockContentRenderer(
                    block = block,
                    moshi = moshi,
                    isEditing = isEditing,
                    onStartEdit = onStartEdit,
                    onCancelEdit = onCancelEdit,
                    onSaveDirectEdit = onSaveDirectEdit
                )
                BlockType.IMAGE.name -> ImageBlockContentRenderer(
                    block = block,
                    onResolvePath = onResolvePath
                )
                BlockType.SIGNATURE.name -> SignatureBlockContentRenderer(
                    block = block,
                    isEditing = isEditing,
                    editValue = editValue,
                    onEditValueChange = onEditValueChange,
                    onStartEdit = onStartEdit,
                    onSaveEdit = onSaveEdit,
                    onCancelEdit = onCancelEdit,
                    onDrawSignature = onDrawSignature,
                    onResolvePath = onResolvePath
                )
            }
        }
    }
}
