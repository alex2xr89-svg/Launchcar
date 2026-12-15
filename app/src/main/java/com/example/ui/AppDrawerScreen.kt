package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.launcher.AppEntry
import com.example.launcher.LauncherUiState
import kotlinx.coroutines.launch

@Composable
fun AppDrawerScreen(
    uiState: LauncherUiState,
    focusSearchTrigger: Int,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onSearchChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onNavigateBackHome: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val pinnedSet = remember(uiState.settings.pinnedPackages) {
        uiState.settings.pinnedPackages.toSet()
    }

    LaunchedEffect(focusSearchTrigger) {
        if (focusSearchTrigger > 0) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val sectionFirstIndex = remember(uiState.filteredApps) {
        val map = mutableMapOf<Char, Int>()
        uiState.filteredApps.forEachIndexed { index, app ->
            if (!map.containsKey(app.sectionLetter)) {
                map[app.sectionLetter] = index
            }
        }
        map
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
    ) {
        val isWideCarScreen = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideCarScreen) 1100.dp else 680.dp)
                .align(Alignment.Center)
                .padding(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onNavigateBackHome,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("drawer_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Text(
                    text = stringResource(R.string.drawer_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (isWideCarScreen) {
                    SearchBarSurface(
                        query = uiState.searchQuery,
                        focusRequester = focusRequester,
                        onSearchChange = onSearchChange,
                        onClearSearch = onClearSearch,
                        onGoAction = { uiState.filteredApps.firstOrNull()?.let(onLaunchApp) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Text(
                    text = stringResource(R.string.drawer_count_format, uiState.allVisibleApps.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }

            if (!isWideCarScreen) {
                Spacer(modifier = Modifier.height(8.dp))
                SearchBarSurface(
                    query = uiState.searchQuery,
                    focusRequester = focusRequester,
                    onSearchChange = onSearchChange,
                    onClearSearch = onClearSearch,
                    onGoAction = { uiState.filteredApps.firstOrNull()?.let(onLaunchApp) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.isLoading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.drawer_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    uiState.filteredApps.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.drawer_empty_search, uiState.searchQuery),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    }

                    isWideCarScreen -> {
                        Row(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Adaptive(minSize = 156.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                items(
                                    items = uiState.filteredApps,
                                    key = { it.uniqueKey }
                                ) { app ->
                                    CarDrawerAppTile(
                                        app = app,
                                        isPinned = app.packageName in pinnedSet,
                                        showIcons = uiState.settings.showIcons,
                                        loadIcon = loadIcon,
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onAppLongClick(app) }
                                    )
                                }
                            }

                            if (uiState.searchQuery.isEmpty() && uiState.availableSections.size > 4) {
                                AlphabetIndexRail(
                                    sections = uiState.availableSections,
                                    onSelectSection = { letter ->
                                        sectionFirstIndex[letter]?.let { idx ->
                                            coroutineScope.launch {
                                                gridState.scrollToItem(idx)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .padding(start = 8.dp)
                                )
                            }
                        }
                    }

                    else -> {
                        Row(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(bottom = 24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                items(
                                    items = uiState.filteredApps,
                                    key = { it.uniqueKey }
                                ) { app ->
                                    DrawerAppRow(
                                        app = app,
                                        isPinned = app.packageName in pinnedSet,
                                        showIcons = uiState.settings.showIcons,
                                        loadIcon = loadIcon,
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onAppLongClick(app) }
                                    )
                                }
                            }

                            if (uiState.searchQuery.isEmpty() && uiState.availableSections.size > 4) {
                                AlphabetIndexRail(
                                    sections = uiState.availableSections,
                                    onSelectSection = { letter ->
                                        sectionFirstIndex[letter]?.let { idx ->
                                            coroutineScope.launch {
                                                listState.scrollToItem(idx)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBarSurface(
    query: String,
    focusRequester: FocusRequester,
    onSearchChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onGoAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onGoAction() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("drawer_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = onClearSearch,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("drawer_clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_search_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlphabetIndexRail(
    sections: List<Char>,
    onSelectSection: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        sections.forEach { letter ->
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 22.dp)
                    .clickable { onSelectSection(letter) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
