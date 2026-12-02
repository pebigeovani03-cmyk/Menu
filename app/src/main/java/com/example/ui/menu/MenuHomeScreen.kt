package com.example.ui.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Menu
import com.example.data.MenuItem
import com.example.data.MenuThemeTag
import com.example.ui.auth.signOutUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuHomeScreen(
    viewModel: MenuViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val menusState by viewModel.menusState.collectAsStateWithLifecycle()
    val selectedMenu by viewModel.selectedMenu.collectAsStateWithLifecycle()
    val itemsState by viewModel.itemsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val onlyWithLinks by viewModel.onlyWithLinks.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var showMenuEditor by remember { mutableStateOf(false) }
    var menuBeingEdited by remember { mutableStateOf<Menu?>(null) }
    var menuPendingDelete by remember { mutableStateOf<Menu?>(null) }

    var showItemEditor by remember { mutableStateOf(false) }
    var itemBeingEdited by remember { mutableStateOf<MenuItem?>(null) }
    var itemPendingDelete by remember { mutableStateOf<MenuItem?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val menus = (menusState as? UiState.Success)?.data.orEmpty()
    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()

    val categories = remember(allItems) {
        listOf("Semua") + allItems.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    val filteredItems = remember(allItems, searchQuery, selectedCategory, onlyWithLinks) {
        allItems.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true) ||
                item.accessLink.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "Semua" ||
                item.category.equals(selectedCategory, ignoreCase = true)
            val matchesLink = !onlyWithLinks || item.accessLink.isNotBlank()
            matchesSearch && matchesCategory && matchesLink
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestaurantMenu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            menuBeingEdited = null
                            showMenuEditor = true
                        },
                        modifier = Modifier.testTag("add_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_menu)
                        )
                    }
                    IconButton(
                        onClick = {
                            signOutUser(credentialManager, scope)
                        },
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.cd_sign_out)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedMenu != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        itemBeingEdited = null
                        showItemEditor = true
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null
                        )
                    },
                    text = { Text(stringResource(R.string.add_item)) },
                    modifier = Modifier.testTag("add_item_fab")
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 720.dp

            when (val mState = menusState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.widthIn(max = 460.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Tidak Dapat Memuat Menu",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = mState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    if (menus.isEmpty()) {
                        EmptyMenusState(
                            onCreateFirstMenu = {
                                menuBeingEdited = null
                                showMenuEditor = true
                            }
                        )
                    } else if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            MenuDirectorySidebar(
                                menus = menus,
                                selectedMenuId = selectedMenu?.id,
                                onSelectMenu = { viewModel.selectMenu(it.id) },
                                onCreateMenu = {
                                    menuBeingEdited = null
                                    showMenuEditor = true
                                },
                                modifier = Modifier
                                    .width(290.dp)
                                    .fillMaxHeight()
                            )
                            HorizontalDivider(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            ActiveMenuContent(
                                menus = menus,
                                selectedMenu = selectedMenu,
                                itemsState = itemsState,
                                filteredItems = filteredItems,
                                allItems = allItems,
                                categories = categories,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                onlyWithLinks = onlyWithLinks,
                                showInlineMenuStrip = false,
                                onSelectMenu = { viewModel.selectMenu(it.id) },
                                onEditMenu = { menu ->
                                    menuBeingEdited = menu
                                    showMenuEditor = true
                                },
                                onDeleteMenu = { menu -> menuPendingDelete = menu },
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleOnlyWithLinks = viewModel::toggleOnlyWithLinks,
                                onAddItem = {
                                    itemBeingEdited = null
                                    showItemEditor = true
                                },
                                onEditItem = { item ->
                                    itemBeingEdited = item
                                    showItemEditor = true
                                },
                                onToggleItemAvailability = { menu, item ->
                                    viewModel.toggleItemAvailability(menu.id, item)
                                },
                                onDeleteItem = { item -> itemPendingDelete = item },
                                onOpenLink = { url ->
                                    LinkUtils.openExternalLink(context, url) { err ->
                                        viewModel.emitMessage(err)
                                    }
                                },
                                onCopyLink = { label, url ->
                                    if (LinkUtils.copyToClipboard(context, label, url)) {
                                        viewModel.emitMessage("Tautan disalin ke papan klip.")
                                    }
                                },
                                onShareMenu = { menu, items ->
                                    LinkUtils.shareMenuSummary(context, menu, items)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        ActiveMenuContent(
                            menus = menus,
                            selectedMenu = selectedMenu,
                            itemsState = itemsState,
                            filteredItems = filteredItems,
                            allItems = allItems,
                            categories = categories,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            onlyWithLinks = onlyWithLinks,
                            showInlineMenuStrip = true,
                            onSelectMenu = { viewModel.selectMenu(it.id) },
                            onEditMenu = { menu ->
                                menuBeingEdited = menu
                                showMenuEditor = true
                            },
                            onDeleteMenu = { menu -> menuPendingDelete = menu },
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSelectCategory = viewModel::selectCategory,
                            onToggleOnlyWithLinks = viewModel::toggleOnlyWithLinks,
                            onAddItem = {
                                itemBeingEdited = null
                                showItemEditor = true
                            },
                            onEditItem = { item ->
                                itemBeingEdited = item
                                showItemEditor = true
                            },
                            onToggleItemAvailability = { menu, item ->
                                viewModel.toggleItemAvailability(menu.id, item)
                            },
                            onDeleteItem = { item -> itemPendingDelete = item },
                            onOpenLink = { url ->
                                LinkUtils.openExternalLink(context, url) { err ->
                                    viewModel.emitMessage(err)
                                }
                            },
                            onCopyLink = { label, url ->
                                if (LinkUtils.copyToClipboard(context, label, url)) {
                                    viewModel.emitMessage("Tautan disalin ke papan klip.")
                                }
                            },
                            onShareMenu = { menu, items ->
                                LinkUtils.shareMenuSummary(context, menu, items)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (showMenuEditor) {
        MenuEditorSheet(
            editingMenu = menuBeingEdited,
            isSaving = isSaving,
            onDismiss = { if (!isSaving) showMenuEditor = false },
            onSave = { title, description, accessLink, themeTag ->
                val target = menuBeingEdited
                if (target == null) {
                    viewModel.createMenu(title, description, accessLink, themeTag) { ok ->
                        if (ok) showMenuEditor = false
                    }
                } else {
                    viewModel.updateMenu(target.id, title, description, accessLink, themeTag) { ok ->
                        if (ok) showMenuEditor = false
                    }
                }
            }
        )
    }

    if (showItemEditor && selectedMenu != null) {
        val currentMenu = selectedMenu!!
        val nextSortOrder = (allItems.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
        MenuItemEditorSheet(
            editingItem = itemBeingEdited,
            existingCategories = categories.filter { it != "Semua" },
            defaultSortOrder = nextSortOrder,
            isSaving = isSaving,
            onDismiss = { if (!isSaving) showItemEditor = false },
            onSave = { name, description, category, priceLabel, accessLink, available, sortOrder ->
                val target = itemBeingEdited
                if (target == null) {
                    viewModel.addMenuItem(
                        menuId = currentMenu.id,
                        name = name,
                        description = description,
                        category = category,
                        priceLabel = priceLabel,
                        accessLink = accessLink,
                        available = available,
                        sortOrder = sortOrder
                    ) { ok ->
                        if (ok) showItemEditor = false
                    }
                } else {
                    viewModel.updateMenuItem(
                        menuId = currentMenu.id,
                        itemId = target.id,
                        name = name,
                        description = description,
                        category = category,
                        priceLabel = priceLabel,
                        accessLink = accessLink,
                        available = available,
                        sortOrder = sortOrder
                    ) { ok ->
                        if (ok) showItemEditor = false
                    }
                }
            }
        )
    }

    menuPendingDelete?.let { menu ->
        AlertDialog(
            onDismissRequest = { menuPendingDelete = null },
            title = { Text("Hapus Menu?") },
            text = {
                Text("Menu \"${menu.title}\" beserta seluruh item di dalamnya akan dihapus permanen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMenu(menu)
                        menuPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_menu_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { menuPendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }

    val activeMenu = selectedMenu
    if (itemPendingDelete != null && activeMenu != null) {
        val item = itemPendingDelete!!
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = { Text("Hapus Item?") },
            text = {
                Text("Hapus \"${item.name}\" dari menu \"${activeMenu.title}\"?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMenuItem(activeMenu.id, item)
                        itemPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_item_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun EmptyMenusState(
    onCreateFirstMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_menu_hero),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }
            Text(
                text = "Belum Ada Menu",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Buat menu pertama Anda untuk mulai menambahkan item secara dinamis, mengedit harga atau kategori, dan menyisipkan tautan akses.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onCreateFirstMenu,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_first_menu_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.create_first_menu))
            }
        }
    }
}

@Composable
private fun MenuDirectorySidebar(
    menus: List<Menu>,
    selectedMenuId: String?,
    onSelectMenu: (Menu) -> Unit,
    onCreateMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daftar Menu (${menus.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onCreateMenu) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Baru")
            }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(menus, key = { it.id }) { menu ->
                val isSelected = menu.id == selectedMenuId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMenu(menu) }
                        .testTag("sidebar_menu_${menu.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = menu.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (menu.accessLink.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = menu.accessLink,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun ActiveMenuContent(
    menus: List<Menu>,
    selectedMenu: Menu?,
    itemsState: UiState<List<MenuItem>>,
    filteredItems: List<MenuItem>,
    allItems: List<MenuItem>,
    categories: List<String>,
    searchQuery: String,
    selectedCategory: String,
    onlyWithLinks: Boolean,
    showInlineMenuStrip: Boolean,
    onSelectMenu: (Menu) -> Unit,
    onEditMenu: (Menu) -> Unit,
    onDeleteMenu: (Menu) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleOnlyWithLinks: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (MenuItem) -> Unit,
    onToggleItemAvailability: (Menu, MenuItem) -> Unit,
    onDeleteItem: (MenuItem) -> Unit,
    onOpenLink: (String) -> Unit,
    onCopyLink: (String, String) -> Unit,
    onShareMenu: (Menu, List<MenuItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    val menu = selectedMenu ?: return

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showInlineMenuStrip) {
            item(key = "menu_switcher") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(menus, key = { it.id }) { m ->
                        val active = m.id == menu.id
                        FilterChip(
                            selected = active,
                            onClick = { onSelectMenu(m) },
                            label = {
                                Text(
                                    text = m.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = if (active) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("menu_selector_chip")
                        )
                    }
                }
            }
        }

        item(key = "menu_header_card") {
            MenuHeaderCard(
                menu = menu,
                itemCount = allItems.size,
                linkCount = allItems.count { it.accessLink.isNotBlank() },
                onEditMenu = { onEditMenu(menu) },
                onDeleteMenu = { onDeleteMenu(menu) },
                onOpenMenuLink = { onOpenLink(menu.accessLink) },
                onCopyMenuLink = { onCopyLink(menu.title, menu.accessLink) },
                onShareMenu = { onShareMenu(menu, allItems) }
            )
        }

        item(key = "search_and_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Cari item, kategori, atau tautan...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_items_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = onlyWithLinks,
                        onClick = onToggleOnlyWithLinks,
                        label = { Text("Ada Tautan") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("filter_with_links_chip")
                    )

                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory.equals(cat, ignoreCase = true),
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        when (itemsState) {
            is UiState.Loading -> {
                item(key = "items_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item(key = "items_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = itemsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (allItems.isEmpty()) {
                    item(key = "empty_items") {
                        EmptyItemsCard(onAddItem = onAddItem)
                    }
                } else if (filteredItems.isEmpty()) {
                    item(key = "no_filter_matches") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Tidak ada item yang cocok",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Coba ubah kata kunci pencarian atau pilih kategori lain.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredItems, key = { it.id }) { item ->
                        MenuItemCard(
                            item = item,
                            onEdit = { onEditItem(item) },
                            onDelete = { onDeleteItem(item) },
                            onToggleAvailable = { onToggleItemAvailability(menu, item) },
                            onOpenLink = { onOpenLink(item.accessLink) },
                            onCopyLink = { onCopyLink(item.name, item.accessLink) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuHeaderCard(
    menu: Menu,
    itemCount: Int,
    linkCount: Int,
    onEditMenu: () -> Unit,
    onDeleteMenu: () -> Unit,
    onOpenMenuLink: () -> Unit,
    onCopyMenuLink: () -> Unit,
    onShareMenu: () -> Unit
) {
    val themeTag = MenuThemeTag.fromRaw(menu.themeTag)
    val gradientColors = when (themeTag) {
        MenuThemeTag.WARM -> listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        )
        MenuThemeTag.FRESH -> listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.surfaceVariant
        )
        MenuThemeTag.BOLD -> listOf(
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.tertiary
        )
        MenuThemeTag.MINIMAL -> listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.surface
        )
    }
    val usesLightContent = themeTag == MenuThemeTag.WARM || themeTag == MenuThemeTag.BOLD
    val titleColor = if (usesLightContent) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (usesLightContent) {
        Color.White.copy(alpha = 0.86f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = menu.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = titleColor
                    )
                    if (menu.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = menu.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = subtitleColor
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onShareMenu,
                        modifier = Modifier.testTag("share_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share_menu),
                            tint = titleColor
                        )
                    }
                    IconButton(
                        onClick = onEditMenu,
                        modifier = Modifier.testTag("edit_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_menu),
                            tint = titleColor
                        )
                    }
                    IconButton(
                        onClick = onDeleteMenu,
                        modifier = Modifier.testTag("delete_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_menu),
                            tint = titleColor
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatPill(label = "$itemCount Item", usesLightContent = usesLightContent)
                StatPill(label = "$linkCount Tautan Item", usesLightContent = usesLightContent)
            }

            if (menu.accessLink.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = menu.accessLink,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onCopyMenuLink,
                            modifier = Modifier.testTag("copy_menu_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_link),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenMenuLink,
                            modifier = Modifier.testTag("open_menu_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.cd_open_link),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEditMenu)
                        .testTag("insert_menu_link_prompt")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLink,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.insert_link_menu),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    usesLightContent: Boolean
) {
    Surface(
        shape = CircleShape,
        color = if (usesLightContent) {
            Color.White.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (usesLightContent) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun EmptyItemsCard(
    onAddItem: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Menu ini masih kosong",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Tambahkan item menu pertama Anda beserta harga, kategori, dan tautan akses jika diperlukan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onAddItem,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_add_item_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.add_item))
            }
        }
    }
}

@Composable
private fun MenuItemCard(
    item: MenuItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleAvailable: () -> Unit,
    onOpenLink: () -> Unit,
    onCopyLink: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.available) 1f else 0.72f)
            .testTag("menu_item_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (!item.available) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = "Habis",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (item.priceLabel.isNotBlank()) {
                        Text(
                            text = item.priceLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Switch(
                        checked = item.available,
                        onCheckedChange = { onToggleAvailable() },
                        modifier = Modifier.testTag("toggle_available_${item.id}")
                    )
                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_item),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = item.accessLink.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLink)
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.accessLink,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onCopyLink,
                            modifier = Modifier.testTag("copy_item_link_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_link),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenLink,
                            modifier = Modifier.testTag("open_item_link_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.cd_open_link),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
