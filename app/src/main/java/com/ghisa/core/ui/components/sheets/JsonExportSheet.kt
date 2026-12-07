package com.ghisa.core.ui.components.sheets

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import com.ghisa.core.designsystem.AppSpacing
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.core.ui.components.IconBubble
import java.io.OutputStreamWriter

/**
 * Shared export sheet: copy a JSON [report] to the clipboard or save it as [fileName].
 * Used by the History day export and the Stats summary export.
 */
@Composable
fun JsonExportSheet(
    title: String,
    report: String,
    fileName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { destinationUri ->
            try {
                context.contentResolver.openOutputStream(destinationUri)?.use { stream ->
                    OutputStreamWriter(stream, Charsets.UTF_8).use { writer -> writer.write(report) }
                }
                Toast.makeText(context, "Export saved", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Couldn't save the export file", Toast.LENGTH_SHORT).show()
            }
        }
        onDismiss()
    }

    AppModalSheet(
        title = title,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
        ) {
            ExportOptionRow(
                title = "Copy JSON to clipboard",
                subtitle = "Copies plain JSON text, ready to paste.",
                icon = Icons.Default.ContentCopy,
                isFirst = true,
                isLast = false,
                onClick = {
                    scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Ferrea JSON", report))) }
                    Toast.makeText(context, "JSON copied to clipboard", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            )

            ExportOptionRow(
                title = "Save as .json file",
                subtitle = "Saves a .json file to your device storage or cloud.",
                icon = Icons.Default.Description,
                isFirst = false,
                isLast = true,
                onClick = { createDocumentLauncher.launch(fileName) }
            )
        }
    }
}

@Composable
private fun ExportOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val itemShape = SegmentedShapes.segmentedShape(
        exposedTop = isFirst,
        exposedBottom = isLast,
        exposedLeft = true,
        exposedRight = true
    )

    Surface(
        onClick = onClick,
        shape = itemShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        ListItem(
            content = {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            },
            supportingContent = {
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            },
            leadingContent = { IconBubble(icon = icon) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}
