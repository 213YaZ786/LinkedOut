package com.linkedout.app.feature.storage

import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.linkedout.app.ui.component.pageCanScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.linkedout.app.ui.component.ZoneAlertDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.linkedout.app.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.EmptyZone
import com.linkedout.app.ui.component.FloatingFrame
import com.linkedout.app.ui.component.FloatingTop
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.BoldIconButton
import com.linkedout.app.ui.component.QuietButton
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.androidx.compose.koinViewModel

/**
 * What the app has saved so posts can be read with no network.
 *
 * Ported from MTGA's SavedMediaScreen
 * (https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/media/SavedMediaScreen.kt#SavedMediaScreen).
 * A lazy grid of small pictures, an account's heading above its media: with thousands of saved videos only the
 * cells in view exist, each picture is decoded at the size of its cell (Coil reads the size from the layout), and
 * a video shows its saved still, never a frame decoded for the grid. A tap opens the post.
 *
 * The copies sit in the app's own folder, which Android 11 and later keep out of the Files app. The account's
 * "Delete copies" and the post's bin delete part of it, the bar's bin (LinkedOut's own, MTGA has none) deletes
 * every file after a confirmation.
 * not ported: the manual saves note (LinkedOut has no saves made by hand, so every copy is the app's own)
 */
@Composable
fun SavedMediaScreen(
    onBack: () -> Unit,
    onOpenPost: (postId: String, handle: String) -> Unit,
    viewModel: SavedMediaViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    SavedMediaContent(
        state = state,
        onOpenPost = onOpenPost,
        deletePost = viewModel::deletePost,
        deleteAccount = viewModel::deleteAccount,
        deleteAll = viewModel::deleteAll
    )
}

/**
 * [SavedMediaScreen]'s page without its view model, its deletes handed in under the view model's own names, as
 * SearchContent beside SearchScreen, so the screenshot test draws the real screen. Ported from LinkedOut's own
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/storage/SavedMediaScreen.kt#SavedMediaScreen
 * "Saved media" bare and pinned in FloatingFrame's top, the grid scrolling under it and fading out, as LinkedOut's
 * SearchScreen.kt:139-144, from Frontr's
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
 * No bar and no arrow: the system back leaves the page. The bar's Delete all is the grid's first row, in the error colour,
 * there only while something is saved; its confirmation is unchanged.
 * not ported: SearchScreen (Frontr's search page: only its frame and pinned title are taken).
 */
@Composable
internal fun SavedMediaContent(
    state: SavedMediaUiState,
    onOpenPost: (postId: String, handle: String) -> Unit,
    deletePost: (String) -> Unit,
    deleteAccount: (String) -> Unit,
    deleteAll: () -> Unit
) {
    val context = LocalContext.current
    var confirmAll by remember { mutableStateOf(false) }
    // Every fade and cross fade reads the theme's effects springs, the way out on the fast one (Suite U19, 2026-12-03).
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
    val motionScheme = MaterialTheme.motionScheme

    // LinkedOut's previous screen, kept as it was: nothing else in the app clears the offline copies
    // (https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/storage/SavedMediaScreen.kt#L72-L95).
    if (confirmAll) {
        ZoneAlertDialog(
            onDismissRequest = { confirmAll = false },
            refuseObscuredTaps = true,
            title = { Text("Delete every saved file?") },
            text = { Text("The posts stay") },
            confirmButton = {
                BoldButton(filled = true, onClick = {
                    confirmAll = false
                    deleteAll()
                }) { Text("Delete") }
            },
            dismissButton = { QuietButton(onClick = { confirmAll = false }) { Text("Cancel") } }
        )
    }

    // The grid's state is made here, so the title's drag scrolls it from the first frame on.
    val gridState = rememberLazyGridState()
    FloatingFrame(
        bottom = navigationBarBottom(),
        scroll = gridState,
        softEdge = true,
        top = { FloatingTop("Saved media") }
    ) { padding ->
        // The folder being read, the empty text and the grid cross, the draft's "state" case.
        // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
        // not ported: crossfadeSample (the sample's function; its Text pages are the screen's own states here)
        // not ported: "A" and "B" (the sample's own pages)
        val screen = when {
            state.rows.isNotEmpty() -> "Grid"
            state.loading -> "Reading"
            else -> "Nothing"
        }
        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
        Crossfade(targetState = screen, modifier = Modifier.fillMaxSize(), animationSpec = motionScheme.defaultEffectsSpec()) { contentState ->
            when (contentState) {
            "Reading" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Reading the folder",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp)
                )
            }
            // The state alone, one title and one instruction (requests.md point 58).
            // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/storage/SavedMediaScreen.kt#SavedMediaScreen
            "Nothing" -> EmptyZone(
                title = "Nothing saved yet",
                message = "Turn on saving in Settings, Media",
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = LocalReadableInset.current)
            )
            else -> {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(CELL_MIN),
                modifier = Modifier.fillMaxSize(),
                // Horizontal padding rather than a narrower grid, so a drag in
                // the margins of a wide window scrolls too. One side gutter, PageGutter, set once here.
                contentPadding = PaddingValues(
                    start = LocalReadableInset.current + PageGutter,
                    end = LocalReadableInset.current + PageGutter,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(GAP),
                verticalArrangement = Arrangement.spacedBy(GAP)
            ) {
                // The bar's Delete all, the page's first row: the grid exists only while something is saved, so the
                // button is there only then. In the error colour, its confirmation unchanged. LinkedOut's own row of the
                // count, a full span item, as the "total" item below:
                // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/storage/SavedMediaScreen.kt#SavedMediaScreen
                // not ported: SavedMediaScreen (the screen is this file's own, only its full span row is taken)
                item(key = "deleteAll", span = { GridItemSpan(maxLineSpan) }, contentType = "deleteAll") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        BoldButton(onClick = { confirmAll = true }) {
                            val errorTint = LocalGlass.current?.errorTint ?: MaterialTheme.colorScheme.error
                            Icon(LinkedOutIcons.Delete, contentDescription = null, tint = errorTint)
                            Text(
                                "Delete all",
                                color = errorTint,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }

                item(key = "total", span = { GridItemSpan(maxLineSpan) }, contentType = "total") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                        // The count and the size cross through nothing when they change, the draft's "pill" case.
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
                        // not ported: simpleAnimatedContentSample (the sample's function; its AnimatedContent is used inline)
                        // not ported: foo, bar, baz (the sample's own demo functions)
                        AnimatedContent(
                            state.fileCount,
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                            transitionSpec = {
                                (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                                    .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() }))
                            }
                        ) { files ->
                            Text(
                                pluralStringResource(R.plurals.saved_files, files, files),
                                style = MaterialTheme.typography.titleMedium,
                                color = LocalGlass.current?.headingTint ?: MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                        AnimatedContent(
                            state.appBytes,
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                            transitionSpec = {
                                (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                                    .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() }))
                            }
                        ) { bytes ->
                            if (bytes > 0) {
                                Text(
                                    Formatter.formatShortFileSize(context, bytes) + " in the app's folder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                items(
                    state.rows,
                    key = { it.key },
                    span = { row ->
                        if (row is SavedCell) GridItemSpan(1) else GridItemSpan(maxLineSpan)
                    },
                    contentType = {
                        when (it) {
                            is SavedHeader -> "header"
                            is SavedPostBar -> "post"
                            is SavedCell -> "cell"
                        }
                    }
                ) { row ->
                    // A post deleted or a page read slides the rest into place and fades the cells in and out.
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/samples/src/main/java/androidx/compose/foundation/samples/LazyDslSamples.kt#AnimateItemSample
                    // not ported: animateItemSample (the sample's function; its Add and Shuffle buttons and Text items are its own)
                    when (row) {
                        is SavedHeader -> AccountHeader(row, { deleteAccount(row.handle) }, Modifier.animateItem(motionScheme.defaultEffectsSpec(), motionScheme.defaultSpatialSpec(), motionScheme.defaultEffectsSpec()))
                        is SavedPostBar -> PostBar(row, { onOpenPost(row.postId, row.handle) }, { deletePost(row.postId) }, Modifier.animateItem(motionScheme.defaultEffectsSpec(), motionScheme.defaultSpatialSpec(), motionScheme.defaultEffectsSpec()))
                        is SavedCell -> Cell(row, { onOpenPost(row.postId, row.handle) }, Modifier.animateItem(motionScheme.defaultEffectsSpec(), motionScheme.defaultSpatialSpec(), motionScheme.defaultEffectsSpec()))
                    }
                }
            }
            }
            }
        }
    }
}

/**
 * An account's name and count above its cells, with the delete of its copies when it has any. A FlowRow: at 200 % text
 * the handle broke inside the word beside the button, so the button goes under the name when both do not fit.
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/foundation/foundation-layout/src/commonMain/kotlin/androidx/compose/foundation/layout/FlowLayout.kt#FlowRow
 * not ported: FlowRow (platform: Compose's own FlowRow is called as it ships)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountHeader(header: SavedHeader, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // No weight: a weighted name would take what the button leaves and never send it to the next line.
        Column {
            Text("@${header.handle}", style = MaterialTheme.typography.titleSmall)
            Text(
                pluralStringResource(R.plurals.saved_files, header.files, header.files) +
                    if (header.appFiles > 0) ", " + Formatter.formatShortFileSize(context, header.appBytes) + " in the app" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (header.appFiles > 0) {
            BoldButton(onClick = onDelete) { Text("Delete copies") }
        }
    }
}

/** A post's line: its file count opens the post, the bin deletes its copies in the app's folder. */
@Composable
private fun PostBar(bar: SavedPostBar, onOpen: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        QuietButton(onClick = onOpen) {
            Text(
                "${bar.files} file${if (bar.files == 1) "" else "s"}" +
                    if (bar.appBytes > 0) ", " + Formatter.formatShortFileSize(context, bar.appBytes) else "",
                color = LocalGlass.current?.headingTint ?: MaterialTheme.colorScheme.primary
            )
        }
        BoldIconButton(onClick = onDelete) {
            Icon(LinkedOutIcons.Delete, contentDescription = "Delete this post's media")
        }
    }
}

/**
 * One saved media. Its picture is drawn by Coil at the cell's size through the isolated decoder like every picture
 * of the app. The cell has a shape (a square, as wide as the grid gives) and no text, so nothing in it can break.
 * With no words of its own, TalkBack gets the media's kind and author, and "Open the post" as what a tap does.
 * A saved file is a photo or a video (OfflineMedia's names), nothing else.
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/Clickable.kt#clickable
 * not ported: clickable (platform: Compose's own clickable is called as it ships)
 */
@Composable
private fun Cell(cell: SavedCell, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val description = (if (cell.video) "Video by @" else "Photo by @") + cell.handle
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClickLabel = "Open the post", onClick = onOpen)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        if (cell.thumb != null) {
            AsyncImage(
                model = cell.thumb,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (cell.video) {
            Icon(
                LinkedOutIcons.Play,
                contentDescription = null,
                tint = if (cell.thumb != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

private val CELL_MIN = 104.dp
// SMS's TileGap (PersonActions.kt), the gap Connection check and Folders took: 4 dp let the cells touch.
private val GAP = 10.dp
