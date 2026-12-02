package com.linkedout.app.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.link.ClearUrls
import com.linkedout.app.core.link.LinkCleaner
import com.linkedout.app.core.link.LinkWarnings
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.DialogPane
import com.linkedout.app.ui.component.QuietButton
import com.linkedout.app.ui.component.ZoneSurface
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT for the user's yes (requests.md point 63), nothing of app/src/main changes: what Expand tells in the link
 * sheet. The sheet is a Dialog, which Robolectric does not draw, so its content is drawn in the same DialogPane the app
 * wraps it in, over the screen's ground: the host in large type with its registrable domain in bold (LinkWarnings.host),
 * the cleaned address (LinkCleaner, ClearUrls) in its zone, the buttons. LinkSheet's LinkButtons and LinkAction are
 * private, so a FlowRow of the app's own BoldButton and QuietButton stands for them (balanced rows and the group's label
 * size are not drawn).
 * Pictures: link_sheet_expand_draft (lnkd.in/eAbC12x with Expand), link_sheet_expanded_draft (after Expand, the address
 * replaced by https://www.example.com/article, Expand gone since example.com is no shortener),
 * link_sheet_no_address_draft ("lnkd.in gives no address"), link_sheet_unreached_draft ("lnkd.in could not be reached"),
 * link_sheet_plain_draft (https://www.example.com/page, no Expand); phone and tablet, light and dark, with
 * _edge_font200 and _edge_narrow. Every line is bodyMedium.
 * Ported from LinkSheet:
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/core/link/LinkSheet.kt#LinkSheet
 * not ported: LinkSheet's state (shown, expanding, nothingMore, the scope and the resolver call), copy and share, the
 * haptics, LinkButtons and its measuring, levelColor and harmonize (the warning dots are drawn in the theme's outline),
 * the "Tracking was removed" note
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class LinkSheetExpandDraftScreenshotTest : ScreenshotBase() {

    private val short = "https://lnkd.in/eAbC12x"

    @Test
    fun expand() = capture("link_sheet_expand_draft") { Sheet(short, expand = true, line = null) }

    @Test
    fun expandEdge() = captureEdge("link_sheet_expand_draft") { Sheet(short, expand = true, line = null) }

    @Test
    fun expanded() = capture("link_sheet_expanded_draft") { Sheet("https://www.example.com/article", expand = false, line = null) }

    @Test
    fun expandedEdge() = captureEdge("link_sheet_expanded_draft") { Sheet("https://www.example.com/article", expand = false, line = null) }

    @Test
    fun noAddress() = capture("link_sheet_no_address_draft") { Sheet(short, expand = true, line = "lnkd.in gives no address") }

    @Test
    fun noAddressEdge() = captureEdge("link_sheet_no_address_draft") { Sheet(short, expand = true, line = "lnkd.in gives no address") }

    @Test
    fun unreached() = capture("link_sheet_unreached_draft") { Sheet(short, expand = true, line = "lnkd.in could not be reached") }

    @Test
    fun unreachedEdge() = captureEdge("link_sheet_unreached_draft") { Sheet(short, expand = true, line = "lnkd.in could not be reached") }

    @Test
    fun plain() = capture("link_sheet_plain_draft") { Sheet("https://www.example.com/page", expand = false, line = null) }

    @Test
    fun plainEdge() = captureEdge("link_sheet_plain_draft") { Sheet("https://www.example.com/page", expand = false, line = null) }

    // LinkSheet's pane, with the address on show given instead of the state that finds it.
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun Sheet(shown: String, expand: Boolean, line: String?) {
        val clean = LinkCleaner.clean(shown)
        val found = ClearUrls.inspect(shown)
        val host = LinkWarnings.host(clean)
        val warnings = LinkWarnings.of(clean, found).sortedByDescending { it.level.ordinal }
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.widthIn(min = 280.dp, max = 560.dp)) {
                DialogPane {
                    Column(
                        Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val domain = MaterialTheme.colorScheme.onSurface
                        val subdomain = MaterialTheme.colorScheme.onSurfaceVariant
                        Text(
                            buildAnnotatedString {
                                if (host == null) append(clean)
                                else {
                                    withStyle(SpanStyle(color = subdomain, fontWeight = FontWeight.Normal)) { append(host.subdomain) }
                                    withStyle(SpanStyle(color = domain, fontWeight = FontWeight.Bold)) { append(host.domain) }
                                }
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        warnings.forEach { warning ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = 7.dp).size(10.dp).background(MaterialTheme.colorScheme.outline, CircleShape))
                                Text(
                                    warning.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }
                        ZoneSurface(shape = ShapeDefaults.Large, modifier = Modifier.fillMaxWidth()) {
                            SelectionContainer {
                                Text(
                                    clean,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 8,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                        if (line != null) {
                            Text(
                                line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 3
                        ) {
                            QuietButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Copy") }
                            QuietButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Share") }
                            if (expand) QuietButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Expand") }
                        }
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 2
                        ) {
                            QuietButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Cancel") }
                            BoldButton(onClick = {}, filled = true, modifier = Modifier.weight(1f)) { Text("Open") }
                        }
                    }
                }
            }
        }
    }
}
