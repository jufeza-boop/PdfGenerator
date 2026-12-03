package com.example.data

import androidx.compose.ui.geometry.Offset
import com.squareup.moshi.JsonClass
import java.util.Locale

sealed class SyncState {
    object Idle : SyncState()
    data class Syncing(val step: String, val progress: Float, val log: String) : SyncState()
    data class Success(val summary: String, val sheetsUrls: List<String> = emptyList(), val driveUrl: String = "") : SyncState()
    data class Error(val message: String) : SyncState()
}

data class SketchStroke(val points: List<Offset>)

// Structured content for complex blocks
@JsonClass(generateAdapter = true)
data class TableBlockContent(
    val title: String = "",
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChecklistBlockContent(
    val title: String = "",
    val items: List<ChecklistItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChecklistItem(val text: String, val checked: Boolean)

@JsonClass(generateAdapter = true)
data class ChecklistTableBlockContent(
    val title: String = "",
    val headers: List<String> = emptyList(), // e.g. ["SI", "NO", "NP"]
    val rows: List<ChecklistTableRow> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChecklistTableRow(val text: String, val selectedIndex: Int)

@JsonClass(generateAdapter = true)
data class ProjectData(
    val uuid: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val reportLabel: String = "REPORTE DE PROYECTO",
    val showHeaderLabel: Boolean = true,
    val showHeaderDate: Boolean = true,
    val headerCompany: String = "Nombre de la empresa",
    val headerCompanySub: String = "",
    val headerTitle: String = "INFORME DE VISITA A OBRA",
    val showHeaderBox: Boolean = true,
    val showHeaderTitle: Boolean = true,
    val visits: List<VisitData> = emptyList(),
    val blocks: List<BlockData> = emptyList(),
    val visitSortField: String = VisitSortField.DATE.name,
    val visitSortAscending: Boolean = true
)

enum class VisitSortField {
    DATE,
    NAME
}

/**
 * Ordena una lista de visitas según el criterio y sentido configurados,
 * usando desempate determinista para mantener coherencia entre UI, JSON y PDF.
 */
fun List<VisitData>.sortedByConfig(sortFieldName: String, ascending: Boolean): List<VisitData> {
    val field = VisitSortField.entries.find { it.name == sortFieldName } ?: VisitSortField.DATE
    val comparator = when (field) {
        VisitSortField.DATE -> if (ascending) {
            compareBy<VisitData> { it.date }
                .thenBy { it.title.lowercase(Locale.getDefault()) }
                .thenBy { it.uuid }
        } else {
            compareByDescending<VisitData> { it.date }
                .thenByDescending { it.title.lowercase(Locale.getDefault()) }
                .thenBy { it.uuid }
        }
        VisitSortField.NAME -> if (ascending) {
            compareBy<VisitData> { it.title.lowercase(Locale.getDefault()) }
                .thenBy { it.date }
                .thenBy { it.uuid }
        } else {
            compareByDescending<VisitData> { it.title.lowercase(Locale.getDefault()) }
                .thenByDescending { it.date }
                .thenBy { it.uuid }
        }
    }
    return sortedWith(comparator)
}

/**
 * Devuelve las visitas del proyecto ordenadas según la configuración guardada,
 * opcionalmente filtradas por categoría ("VISIT" o "DOCUMENTATION").
 */
fun ProjectData.sortedVisits(category: String? = null): List<VisitData> {
    val filtered = if (category == null) visits else visits.filter { it.category == category }
    return filtered.sortedByConfig(visitSortField, visitSortAscending)
}

@JsonClass(generateAdapter = true)
data class VisitData(
    val uuid: String,
    val title: String,
    val date: Long,
    val notes: String,
    val category: String = "VISIT" // "VISIT" o "DOCUMENTATION"
)

@JsonClass(generateAdapter = true)
data class BlockData(
    val uuid: String,
    val type: String,
    val content: String,
    val sequence: Int,
    val isHalfWidth: Boolean = false,
    val visitUuid: String? = null
)

@JsonClass(generateAdapter = true)
data class CustomTemplateData(
    val uuid: String,
    val name: String,
    val target: String, // "PROJECT" or "VISIT"
    val blocks: List<BlockData> = emptyList(),
    val headerCompany: String = "",
    val headerCompanySub: String = "",
    val headerTitle: String = ""
)

@JsonClass(generateAdapter = true)
data class ManifestData(
    val version: Int = 1,
    val projects: List<ManifestEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ManifestEntry(
    val uuid: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class TrashEntry(
    val uuid: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long
)

@JsonClass(generateAdapter = true)
data class TrashData(
    val version: Int = 1,
    val projects: List<TrashEntry> = emptyList()
)

// Legacy compatibility for Enums used in UI
enum class BlockType {
    TEXT, IMAGE, SIGNATURE, TITLE, FOOTER, TABLE, CHECKLIST, CHECKLIST_TABLE
}

// Legacy formats for migration
@JsonClass(generateAdapter = true)
data class ProjectSyncData(
    val project: ProjectSyncEntity,
    val blocks: List<BlockSyncEntity>
)

@JsonClass(generateAdapter = true)
data class ProjectSyncEntity(
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val reportLabel: String = "REPORTE DE PROYECTO",
    val showHeaderLabel: Boolean = true,
    val showHeaderDate: Boolean = true,
    val headerCompany: String = "Nombre de la empresa",
    val headerCompanySub: String = "",
    val headerTitle: String = "INFORME DE VISITA A OBRA",
    val showHeaderBox: Boolean = true,
    val showHeaderTitle: Boolean = true
)

@JsonClass(generateAdapter = true)
data class BlockSyncEntity(
    val type: String,
    val content: String,
    val sequence: Int,
    val isHalfWidth: Boolean = false
)

/**
 * Representa un proyecto detectado al escanear una carpeta para importación (estilo Eclipse).
 */
data class DetectedImportProject(
    val folderPath: String,
    val project: ProjectData,
    val alreadyExistsInWorkspace: Boolean,
    val isFromCurrentWorkspace: Boolean
)
