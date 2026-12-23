package com.linkedout.app.feature.search

import com.linkedout.app.ui.component.GlassSearchField
import com.linkedout.app.ui.component.FloatingFrame
import com.linkedout.app.ui.component.FloatingTop
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import com.linkedout.app.navigation.LocalReadableInset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.linkedout.app.core.media.MediaDownloader
import com.linkedout.app.core.model.MediaItem
import com.linkedout.app.core.model.Post
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.feature.media.MediaViewer
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.R
import com.linkedout.app.ui.component.PageGutter
import androidx.compose.ui.res.pluralStringResource
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.ui.component.BoldIconButton
import com.linkedout.app.ui.component.QuietButton

/**
 * Search through every post saved on this phone, instantly and offline.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
 * (Frontr's :66-87: the screen hands its view model, downloader and settings to SearchContent).
 */
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenPost: (Post) -> Unit,
    onOpenProfile: (String, AccountKind) -> Unit,
    viewModel: SearchViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val typed by viewModel.typed.collectAsState()
    val downloader: MediaDownloader = koinInject()
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    val recentSearchQueries by viewModel.recentSearchQueries.collectAsState()
    // A read post's text dimmed among the results as in the feeds (point 71); unknown until the file is read.
    val readPosts: ReadPosts = koinInject()
    val read by readPosts.state.collectAsState()
    SearchContent(
        state = state,
        typed = typed,
        showCounts = settings.showCounts,
        onQueryChange = viewModel::setQuery,
        onOpenPost = onOpenPost,
        onOpenProfile = onOpenProfile,
        onDownload = { item, post -> downloader.download(item, post.authorHandle, post.permalink) },
        recentSearchQueries = recentSearchQueries,
        onSearchTriggered = viewModel::onSearchTriggered,
        onRemoveItemClick = viewModel::onRemoveItemClick,
        onClearRecentSearches = viewModel::clearRecentSearches,
        readIds = if (read.ready) read.ids else emptySet()
    )
}

/**
 * [SearchScreen] without its view model, downloader and settings: the same field, hint and results, drawn from what it
 * is given, so the screenshot test draws the real screen; [focusRequest] is off on the JVM (no keyboard there).
 * "Search" bare and the field under it, both pinned in FloatingFrame's top as Settings' title; the results scroll under
 * the pair and fade out. No bar, no back arrow, no count line (the count is in the field). The typed words are marked
 * in the cards (PostCard's marks). Frontr's SearchContent, :89-220, ported from
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
 * not ported: Frontr's IconButton for Clear (LinkedOut's own 48 dp round tap target, no Material control), onOpenUser
 * (a LinkedIn card names one author, opened through onOpenProfile).
 * not ported: expressive, standard (MotionScheme's own schemes: the springs are read from MaterialTheme.motionScheme).
 */
@Composable
internal fun SearchContent(
    state: SearchUiState,
    typed: String,
    showCounts: Boolean,
    onQueryChange: (String) -> Unit,
    onOpenPost: (Post) -> Unit,
    onOpenProfile: (String, AccountKind) -> Unit,
    onDownload: (MediaItem, Post) -> Unit,
    focusRequest: Boolean = true,
    recentSearchQueries: List<String> = emptyList(),
    onSearchTriggered: (String) -> Unit = {},
    onRemoveItemClick: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    readIds: Set<String> = emptySet()
) {
    val uriHandler = LocalUriHandler.current
    val focus = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var viewing by remember { mutableStateOf<Pair<Post, Int>?>(null) }

    if (focusRequest) LaunchedEffect(Unit) { focusRequester.requestFocus() }

    viewing?.let { (post, index) ->
        MediaViewer(
            postId = post.id,
            media = post.media,
            startIndex = index,
            onDownload = { onDownload(it, post) },
            onDismiss = { viewing = null }
        )
    }

    val listState = rememberLazyListState()
    // One line, only for a state: nothing saved, or no match; the count is in the field.
    val hint = when {
        !state.loaded -> null
        state.savedCount == 0 -> "Nothing saved yet"
        typed.isBlank() -> null
        state.results.isEmpty() -> "No saved post matches"
        else -> null
    }
    val placeholder = if (state.loaded && state.savedCount > 0) {
        pluralStringResource(
            R.plurals.search_saved_posts, state.savedCount,
            java.text.NumberFormat.getIntegerInstance().format(state.savedCount)
        )
    } else "Search"

    FloatingFrame(
        bottom = 0.dp,
        scroll = listState,
        softEdge = true,
        top = {
            FloatingTop("Search")
            GlassSearchField(
                value = typed,
                onValueChange = onQueryChange,
                placeholder = placeholder,
                onCard = false,
                // The Clear icon grows in and out with the field's end, so the field does not jump at the first letter.
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
                // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver (the sample's clickable Box toggling `visible`, its corner radius transition; the icon shows by the typed text)
                trailingIcon = {
                    AnimatedVisibility(
                        visible = typed.isNotEmpty(),
                        // The fade on the theme's default effects spring, the width on its default spatial spring (Suite U19).
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                            expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                            shrinkHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec())
                    ) {
                        // A tap target of 48 dp in the field's glass, without a Material icon button.
                        Icon(
                            LinkedOutIcons.Close,
                            contentDescription = "Clear",
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onQueryChange("") }
                                .padding(12.dp)
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // A search is remembered when it is submitted, as NiA's onSearchTriggered on the keyboard's action.
                keyboardActions = KeyboardActions(onSearch = {
                    onSearchTriggered(typed)
                    focus.clearFocus()
                }),
                focusRequester = focusRequester,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PageGutter)
            )
        }
    ) { padding ->
        val motion = MaterialTheme.motionScheme
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Horizontal padding rather than a narrower list, so a drag in
            // the margins of a wide window scrolls too.
            contentPadding = PaddingValues(
                start = LocalReadableInset.current,
                end = LocalReadableInset.current,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding()
            )
        ) {
            // The hint, under the field, placed with animateItem as the posts are.
            if (hint != null) {
                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                item(key = "status") {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                    )
                }
            }

            // The field empty: the recent searches, as NiA's EmptyQuery state draws RecentSearchesBody; none, nothing.
            // https://github.com/android/nowinandroid/blob/main/feature/search/impl/src/main/kotlin/com/google/samples/apps/nowinandroid/feature/search/impl/SearchScreen.kt#SearchScreen
            // not ported: SearchScreen's other states (SearchNotReadyBody, EmptySearchResultBody, SearchResultBody: the
            // hint and the results below), its SearchToolbar (the field above) and its view model's collection
            if (typed.isBlank() && recentSearchQueries.isNotEmpty()) {
                item(key = "recent") {
                    RecentSearchesBody(
                        recentSearchQueries = recentSearchQueries,
                        onClearRecentSearches = onClearRecentSearches,
                        onRecentSearchClicked = {
                            onQueryChange(it)
                            onSearchTriggered(it)
                            focus.clearFocus()
                        },
                        onRemoveItemClick = onRemoveItemClick,
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                        modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                    )
                }
            }

            // Each result keeps its key and glides to its new place when the query changes the list.
            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/samples/src/main/java/androidx/compose/foundation/samples/LazyDslSamples.kt#AnimateItemSample
            // not ported: AnimateItemSample (its "Add new item" and "Shuffle" Buttons, the list of strings and Column, the rows here are the posts and the query moves them)
            items(state.results, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    read = post.id in readIds,
                    onClick = {
                        focus.clearFocus()
                        onOpenPost(post)
                    },
                    onOpenLink = { uriHandler.openUri(it) },
                    onDownload = { onDownload(it, post) },
                    showStats = showCounts,
                    onOpenProfile = { handle, kind ->
                        focus.clearFocus()
                        onOpenProfile(handle, kind)
                    },
                    onOpenMedia = { index -> viewing = post to index },
                    marks = typed,
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                )
            }
        }
    }
}

/**
 * The recent searches under an empty field (point 71): Now in Android's RecentSearchesBody (its bold title, then each
 * query a row whose tap searches it again, the clear action), each row Bluesky's SearchHistoryItem (the query, then a
 * round action "Remove <q>" at its end) and Bluesky's "Clear all" under the title's list; rows on the page's gutter.
 * https://github.com/android/nowinandroid/blob/main/feature/search/impl/src/main/kotlin/com/google/samples/apps/nowinandroid/feature/search/impl/SearchScreen.kt#RecentSearchesBody
 * https://github.com/bluesky-social/social-app/blob/main/src/screens/Search/components/SearchHistory.tsx#SearchHistory
 * not ported: NiA's IconButton for the clear (the kit's QuietButton "Clear all" instead, under the list), its inner
 * LazyColumn (the rows are one item of the page's list) and headlineSmall (bodyLarge, the field's own size)
 * not ported: SearchHistory's selectedProfiles, RecentProfileItem and onProfileClick (LinkedOut searches its saved
 * posts: the typed text alone is kept)
 * not ported: parseHistoryEntry and countActiveFilters (LinkedOut's search has no filters), the analytics metric
 * not ported: Prompt.Basic (Clear all asks nothing: the words are the reader's own, typed again at no cost)
 */
@Composable
private fun RecentSearchesBody(
    recentSearchQueries: List<String>,
    onClearRecentSearches: () -> Unit,
    onRecentSearchClicked: (String) -> Unit,
    onRemoveItemClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = PageGutter),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Recent searches",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
        recentSearchQueries.forEach { recentSearch ->
            SearchHistoryItem(
                q = recentSearch,
                onPress = { onRecentSearchClicked(recentSearch) },
                onRemove = { onRemoveItemClick(recentSearch) }
            )
        }
        QuietButton(onClick = onClearRecentSearches, modifier = Modifier.padding(top = 8.dp)) {
            Text("Clear all")
        }
    }
}

/**
 * One recent search, Bluesky's SearchHistoryItem: the whole query a button that searches it again ("Search for <q>"),
 * the round remove action at its end ("Remove <q>").
 * https://github.com/bluesky-social/social-app/blob/main/src/screens/Search/components/SearchHistory.tsx#SearchHistoryItem
 * not ported: SearchHistoryItem's filter count chip (no filters here)
 */
@Composable
private fun SearchHistoryItem(q: String, onPress: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.large)
                .clickable(onClickLabel = "Search for $q", onClick = onPress)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(q, style = MaterialTheme.typography.bodyLarge)
        }
        BoldIconButton(onClick = onRemove) {
            Icon(LinkedOutIcons.Close, contentDescription = "Remove $q")
        }
    }
}
