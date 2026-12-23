package com.linkedout.app.feature.debug

import com.linkedout.app.ui.component.FloatingFrame
import com.linkedout.app.ui.component.FloatingTop
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.rememberLazyListState
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.ui.component.ZoneSurface
import com.linkedout.app.ui.component.rememberHaptics
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.navigation.LocalReadableInset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import com.linkedout.app.ui.component.pageCanScroll
import com.linkedout.app.ui.component.EmptyZone
import com.linkedout.app.ui.component.PageGutter
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.linkedout.app.core.debug.LogExporter
import com.linkedout.app.core.debug.RequestLog
import com.linkedout.app.ui.icon.LinkedOutIcons
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.WindowInsets

/**
 * Every request and its result, exportable as a text file.
 *
 * The point is that a bug report can carry evidence rather than a description.
 * Nothing here leaves the device unless you export it and send it yourself.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebugLogScreen(onBack: () -> Unit) {
    val log: RequestLog = koinInject()
    val exporter: LogExporter = koinInject()
    val entries by log.entries.collectAsState()
    val lastBody by log.lastBody.collectAsState()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    val stamp = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    // Newest first, each with its key: counted from the oldest, so a new entry never renames the ones before it.
    val keyed = remember(entries) {
        val seen = HashMap<RequestLog.Entry, Int>()
        entries.map { entry ->
            val rank = (seen[entry] ?: 0) + 1
            seen[entry] = rank
            "${entry.atMillis}-${entry.kind}-${entry.url.hashCode()}-${entry.outcome.hashCode()}-$rank" to entry
        }.asReversed()
    }

    // "Activity log" bare and pinned in FloatingFrame's top, the page scrolling under it and fading out, as LinkedOut's
    // SearchScreen.kt:139-144, from Frontr's
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
    // No bar and no arrow: the system back leaves the page (onBack stays for the NavHost). The bar's Clear joined the
    // page's first row of actions, last and in the error colour; the snackbar floats in the frame's overlay.
    // not ported: SearchScreen's field, results, MediaViewer and focusRequester (the log has its own rows).
    val listState = rememberLazyListState()
    val motion = MaterialTheme.motionScheme
    FloatingFrame(
        bottom = navigationBarBottom(),
        scroll = listState,
        softEdge = true,
        top = { FloatingTop("Activity log") },
        // The Scaffold's snackbar slot went with the bar: the host floats at the bottom, above the navigation bar.
        overlay = { SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = navigationBarBottom())) }
    ) { padding ->
        // Nothing recorded: the state alone under the title, one title and one instruction (requests.md point 58).
        // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/debug/DebugLogScreen.kt#DebugLogScreen
        if (entries.isEmpty()) {
            EmptyZone(
                title = "Nothing recorded yet",
                // One short line, as Frontr's: https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/debug/DebugLogScreen.kt#DebugLogScreen
                message = "Open a profile",
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = LocalReadableInset.current)
            )
            return@FloatingFrame
        }
        // One side gutter, PageGutter, set once here: the title's row, the actions and the entries start on the same
        // line (requests.md point 59).
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Horizontal padding rather than a narrower list, so a drag in
            // the margins of a wide window scrolls too.
            contentPadding = PaddingValues(
                start = PageGutter + LocalReadableInset.current,
                end = PageGutter + LocalReadableInset.current,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "actions") {
            // A flow, centred, so the four buttons wrap at 200 % text or on a narrow phone instead of being cut.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoldButton(onClick = {
                    clipboard.setText(AnnotatedString(log.render()))
                    haptics.done()
                    scope.launch { snackbar.showSnackbar("Log copied") }
                }) { Text("Copy all") }

                BoldButton(onClick = {
                    scope.launch {
                        val name = "linkedout-log-${System.currentTimeMillis()}.txt"
                        exporter.exportText(name, log.render())
                            .onSuccess { snackbar.showSnackbar("Saved to $it") }
                            .onFailure { snackbar.showSnackbar("Could not save the file") }
                    }
                }) { Text("Save to Downloads") }

                // Only offered once a page has actually arrived. Saving the
                // page LinkedIn sent is the only way to tell a reader looking
                // in the wrong place from markup that never arrived, since the
                // app runs none of the page's script and a browser runs all of
                // it.
                lastBody?.let { body ->
                    BoldButton(onClick = {
                        scope.launch {
                            val name = "linkedout-page-${System.currentTimeMillis()}.html"
                            exporter.exportText(name, body.text)
                                .onSuccess { snackbar.showSnackbar("Saved to $it") }
                                .onFailure { snackbar.showSnackbar("Could not save the file") }
                        }
                    }) { Text("Save page") }
                }

                // The bar's Clear, last in the row and in the error colour: it empties the log at once.
                BoldButton(onClick = log::clear) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            }
            }

            // The last page line, the empty line and each entry fade in and out through animateItem, the entries with a
            // stable key (the entry has no id of its own: its time, kind and text, and its rank among identical ones).
            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/samples/src/main/java/androidx/compose/foundation/samples/LazyDslSamples.kt#AnimateItemSample
            // not ported: AnimateItemSample (its "Add new item" and "Shuffle" Buttons, the list of strings and Column, the rows here are the log's entries and a request adds them)
            lastBody?.let { body ->
                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                item(key = "lastpage") {
                Text(
                    "Last page received: ${body.url}, ${body.text.length} characters",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).padding(vertical = 4.dp)
                )
                }
            }

            run {
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    items(keyed, key = { it.first }) { (_, entry) ->
                        ZoneSurface(
                            modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    "${stamp.format(Date(entry.atMillis))}  ${entry.kind}  ${entry.outcome}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    entry.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val meta = buildList {
                                    entry.httpStatus?.let { add("http $it") }
                                    entry.durationMillis?.let { add("${it}ms") }
                                    entry.bodyBytes?.let { add("$it bytes") }
                                }
                                if (meta.isNotEmpty()) {
                                    // Joined with a comma, as AOSP Dialer's CallLogEntryText.java joinSecondaryTextComponents (https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/dialer/calllogutils/CallLogEntryText.java).
                                    Text(
                                        meta.joinToString(", "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                entry.detail?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }
}
