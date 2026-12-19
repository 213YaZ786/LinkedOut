package com.linkedout.app.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Which folder, with the option of a new one.
 *
 * A dialog rather than a screen, and a row of choices rather than a column of
 * switches, the way every other choice in this app is made. [everything] is
 * the row that means no folder at all, which on Home is the whole stream. An
 * account always lands in a folder, so it passes null and gets folders only.
 *
 * The new folder's name field is the kit's DialogNameField, Done creates, as in
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/ui/component/FolderDialog.kt#FolderDialog
 * (its Tick and Choice rows are MTGA's own look, not ported: LinkedOut keeps its Choice with GlassRadio).
 */
@Composable
fun FolderDialog(
    title: String,
    folders: List<String>,
    selected: String?,
    /** The "no folder at all" row, or null when every choice is a folder. */
    everything: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    /** Views offered after the folders, never created or deleted here. */
    extras: List<String> = emptyList()
) {
    var creating by remember { mutableStateOf(false) }
    val nameState = rememberDialogNameState()
    val name = nameState.text.toString()

    ZoneAlertDialog(
        onDismissRequest = onDismiss,
        // "New folder" while creating, as Frontr's title.
        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/FolderDialog.kt#FolderDialog
        title = { Text(if (creating) "New folder" else title, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ZoneGap)
            ) {
                if (creating) {
                    // The field alone: the title says what it is for.
                    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/FolderDialog.kt#FolderDialog
                    DialogNameField(nameState, "Folder name", onDone = { if (name.isNotBlank()) onSelect(name.trim()) })
                } else {
                    everything?.let { Choice(it, selected == null) { onSelect(null) } }
                    folders.forEach { folder ->
                        Choice(folder, selected == folder) { onSelect(folder) }
                    }
                    extras.forEach { extra -> Choice(extra, selected == extra) { onSelect(extra) } }
                    QuietButton(onClick = { creating = true }) { Text("New folder") }
                }
            }
        },
        confirmButton = {
            if (creating) {
                BoldButton(
                    onClick = { onSelect(name.trim()) },
                    enabled = name.isNotBlank(),
                    filled = true
                ) { Text("Create") }
            } else {
                QuietButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (creating) QuietButton(onClick = { creating = false }) { Text("Back") }
        }
    )
}

@Composable
private fun Choice(label: String, chosen: Boolean, onChoose: () -> Unit) {
    val haptics = rememberHaptics()
    val choose: () -> Unit = {
        haptics.tick()
        onChoose()
    }
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = chosen, onClick = choose)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassRadio(selected = chosen, onClick = choose)
        Text(label, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(start = 8.dp))
    }
}
