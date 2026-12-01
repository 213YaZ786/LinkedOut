package com.linkedout.app.feature.debug

import androidx.compose.ui.graphics.Color
import com.linkedout.app.feature.BarAction
import com.linkedout.app.ui.component.BarTitle
import com.linkedout.app.ui.component.FloatingTopBar
import com.linkedout.app.ui.component.plus
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import com.linkedout.app.ui.component.navigationBarBottom
import androidx.compose.foundation.shape.RoundedCornerShape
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
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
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

    // Ported from MTGA's DiagnosticsScreen: the bar folds away going down and returns going up, the list full screen
    // (https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/diagnostics/DiagnosticsScreen.kt#DiagnosticsScreen).
    // A page that fits does not fold it (pageCanScroll, read at each drag).
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/AppBar.kt#enterAlwaysScrollBehavior
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(canScroll = { pageCanScroll(listState) })
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // The page's ground is painted under the whole app, see MainActivity.
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        // The NavHost's own Scaffold already stands clear of the status and
        // navigation bars. A nested Scaffold applies them a second time, which
        // is where the empty band above and below the content came from. The
        // list below owns them once, in its content padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            FloatingTopBar(
                scrollBehavior = scrollBehavior,
                title = { BarTitle("Activity log") },
                navigationIcon = { BarAction(LinkedOutIcons.ArrowBack, "Back", onBack) },
                actions = { BarAction(LinkedOutIcons.Delete, "Clear", log::clear) }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = LocalReadableInset.current,
                end = LocalReadableInset.current,
                bottom = 12.dp + navigationBarBottom()
            ).plus(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "actions") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
            }
            }

            // The last page line, the empty line and each entry fade in and out through animateItem, the entries with a
            // stable key (the entry has no id of its own: its time, kind and text, and its rank among identical ones).
            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/samples/src/main/java/androidx/compose/foundation/samples/LazyDslSamples.kt#AnimateItemSample
            // not ported: AnimateItemSample (its "Add new item" and "Shuffle" Buttons, the list of strings and Column, the rows here are the log's entries and a request adds them)
            lastBody?.let { body ->
                item(key = "lastpage") {
                Text(
                    "Last page received: ${body.url}, ${body.text.length} characters.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.animateItem().padding(horizontal = 16.dp, vertical = 4.dp)
                )
                }
            }

            if (entries.isEmpty()) {
                item(key = "empty") {
                Text(
                    "Nothing recorded yet. Open an account or scroll for older posts, then " +
                        "come back here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.animateItem().padding(horizontal = 24.dp, vertical = 24.dp)
                )
                }
            } else {
                    items(keyed, key = { it.first }) { (_, entry) ->
                        ZoneSurface(
                            modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 12.dp),
                            shape = RoundedCornerShape(16.dp),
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
