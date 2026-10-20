package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.*
import com.example.ui.theme.BrandGreySupport
import com.example.ui.theme.BrandSignatureBg
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Composable
fun TextBlockContentRenderer(
    block: BlockData,
    isEditing: Boolean,
    editValue: String,
    onEditValueChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit
) {
    if (isEditing) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = editValue,
                onValueChange = onEditValueChange,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancelEdit) {
                    Text("Cancelar")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onSaveEdit) {
                    Text("Guardar")
                }
            }
        }
    } else {
        Text(
            text = block.content,
            fontSize = 14.sp,
            color = BrandGreySupport,
            lineHeight = 20.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onStartEdit() }
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
fun TitleBlockContentRenderer(
    block: BlockData,
    isEditing: Boolean,
    editValue: String,
    onEditValueChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit
) {
    if (isEditing) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = editValue,
                onValueChange = onEditValueChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Texto del Título") },
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancelEdit) { Text("Cancelar") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onSaveEdit) { Text("Guardar") }
            }
        }
    } else {
        Text(
            text = block.content,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onStartEdit() }
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
fun FooterBlockContentRenderer(
    block: BlockData,
    isEditing: Boolean,
    editValue: String,
    onEditValueChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit
) {
    if (isEditing) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = editValue,
                onValueChange = onEditValueChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Texto del Pie de Página") },
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancelEdit) { Text("Cancelar") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onSaveEdit) { Text("Guardar") }
            }
        }
    } else {
        Text(
            text = block.content,
            fontSize = 12.sp,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onStartEdit() }
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
fun TableBlockContentRenderer(
    block: BlockData,
    moshi: Moshi,
    isEditing: Boolean,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveDirectEdit: ((String) -> Unit)?
) {
    val adapter = moshi.adapter(TableBlockContent::class.java)
    val content = remember(block.content) {
        try {
            adapter.fromJson(block.content) ?: TableBlockContent()
        } catch (e: Exception) {
            TableBlockContent()
        }
    }

    if (isEditing) {
        TableEditorForm(
            content = content,
            onSave = { onSaveDirectEdit?.invoke(adapter.toJson(it)) },
            onCancel = onCancelEdit
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .clickable { onStartEdit() }
        ) {
            if (content.title.isNotBlank()) {
                Text(
                    text = content.title,
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(8.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            content.rows.forEachIndexed { rowIndex, cells ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (rowIndex == 0 && content.headers.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.White)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    cells.forEach { cellText ->
                        Text(
                            text = cellText,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            color = BrandGreySupport
                        )
                    }
                }
                if (rowIndex < content.rows.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
fun ChecklistBlockContentRenderer(
    block: BlockData,
    moshi: Moshi,
    isEditing: Boolean,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveDirectEdit: ((String) -> Unit)?
) {
    val adapter = moshi.adapter(ChecklistBlockContent::class.java)
    val content = remember(block.content) {
        try {
            adapter.fromJson(block.content) ?: ChecklistBlockContent()
        } catch (e: Exception) {
            ChecklistBlockContent()
        }
    }

    if (isEditing) {
        ChecklistEditorForm(
            content = content,
            onSave = { onSaveDirectEdit?.invoke(adapter.toJson(it)) },
            onCancel = onCancelEdit
        )
    } else {
        Column(modifier = Modifier.fillMaxWidth().clickable { onStartEdit() }) {
            if (content.title.isNotBlank()) {
                Text(content.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
            content.items.forEachIndexed { idx, item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = item.checked,
                        onCheckedChange = { checked ->
                            val newItems = content.items.toMutableList()
                            newItems[idx] = item.copy(checked = checked)
                            onSaveDirectEdit?.invoke(adapter.toJson(content.copy(items = newItems)))
                        }
                    )
                    Text(item.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun ChecklistTableBlockContentRenderer(
    block: BlockData,
    moshi: Moshi,
    isEditing: Boolean,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveDirectEdit: ((String) -> Unit)?
) {
    val adapter = moshi.adapter(ChecklistTableBlockContent::class.java)
    val content = remember(block.content) {
        try {
            adapter.fromJson(block.content) ?: ChecklistTableBlockContent()
        } catch (e: Exception) {
            ChecklistTableBlockContent()
        }
    }

    if (isEditing) {
        ChecklistTableEditorForm(
            content = content,
            onSave = { onSaveDirectEdit?.invoke(adapter.toJson(it)) },
            onCancel = onCancelEdit
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .clickable { onStartEdit() }
        ) {
            if (content.title.isNotBlank()) {
                Text(content.title, modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(8.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            // Cabecera
            Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer.copy(0.2f)).padding(8.dp)) {
                Text("Comprobación", modifier = Modifier.weight(1f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                content.headers.forEach { h ->
                    Text(h, modifier = Modifier.width(35.dp), textAlign = TextAlign.Center, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            // Filas
            content.rows.forEachIndexed { rowIdx, row ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.text, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    content.headers.forEachIndexed { colIdx, _ ->
                        RadioButton(
                            selected = row.selectedIndex == colIdx,
                            onClick = {
                                val newRows = content.rows.toMutableList()
                                newRows[rowIdx] = row.copy(selectedIndex = if (row.selectedIndex == colIdx) -1 else colIdx)
                                onSaveDirectEdit?.invoke(adapter.toJson(content.copy(rows = newRows)))
                            },
                            modifier = Modifier.size(35.dp)
                        )
                    }
                }
                if (rowIdx < content.rows.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
fun ImageBlockContentRenderer(
    block: BlockData,
    onResolvePath: suspend (String) -> String
) {
    var absolutePath by remember(block.content) { mutableStateOf<String?>(null) }
    LaunchedEffect(block.content) {
        absolutePath = onResolvePath(block.content)
    }

    if (!absolutePath.isNullOrEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.77f) // aspect-video
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = absolutePath,
                contentDescription = "Foto local del proyecto",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Badge superior izquierdo
            Box(
                modifier = Modifier
                    .padding(10.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .align(Alignment.TopStart)
            ) {
                val displayFilename = absolutePath?.substringAfterLast("/")?.substringAfterLast("%2F") ?: "IMAGEN"
                Text(
                    text = displayFilename.uppercase(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Pie inferior con sombra oscura
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(Color.Black.copy(alpha = 0.2f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Captura de Inspección del Sitio",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    } else if (absolutePath == "") {
        EmptyFilePlaceholder(message = "Fotografía no encontrada localmente")
    } else {
        // Indicador de carga
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.77f)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    }
}

@Composable
fun SignatureBlockContentRenderer(
    block: BlockData,
    isEditing: Boolean,
    editValue: String,
    onEditValueChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onDrawSignature: (() -> Unit)?,
    onResolvePath: suspend (String) -> String
) {
    val parts = block.content.split("|")
    val filePath = parts[0]
    val signatureLabel = parts.getOrNull(1)?.ifBlank { null } ?: "Firma de Validación"
    val signatureSubtitle = parts.getOrNull(2)?.ifBlank { null } ?: "Firma Autorizada"

    var absolutePath by remember(filePath) { mutableStateOf<String?>(null) }
    LaunchedEffect(filePath) {
        absolutePath = onResolvePath(filePath)
    }

    val hasSignature = !absolutePath.isNullOrEmpty()

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .background(
                    color = if (hasSignature) BrandSignatureBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(
                    width = 1.dp,
                    color = if (hasSignature) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { onDrawSignature?.invoke() }
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (hasSignature) {
                AsyncImage(
                    model = absolutePath,
                    contentDescription = "Firma digital",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Gesture,
                        contentDescription = "Firmar",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Haz clic aquí para firmar",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isEditing) {
            val editParts = editValue.split("|")
            var labelText by remember(editValue) { mutableStateOf(editParts.getOrNull(0) ?: "Firma de Validación") }
            var subtitleText by remember(editValue) { mutableStateOf(editParts.getOrNull(1) ?: "Firma Autorizada") }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = {
                        labelText = it
                        onEditValueChange("$labelText|$subtitleText")
                    },
                    placeholder = { Text("Firma de Validación") },
                    label = { Text("Etiqueta principal", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
                OutlinedTextField(
                    value = subtitleText,
                    onValueChange = {
                        subtitleText = it
                        onEditValueChange("$labelText|$subtitleText")
                    },
                    placeholder = { Text("Firma Autorizada") },
                    label = { Text("Subtítulo aclaratorio", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCancelEdit) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onSaveEdit) {
                        Text("Guardar")
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).clickable { onStartEdit() }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = signatureLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar etiquetas de firma",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = signatureSubtitle,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                TextButton(
                    onClick = { onDrawSignature?.invoke() },
                    modifier = Modifier.height(30.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = if (hasSignature) Icons.Default.Draw else Icons.Default.Gesture,
                        contentDescription = "Firmar",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (hasSignature) "Editar dibujo" else "Firmar ahora",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
