package com.example.ui.menu

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Menu
import com.example.data.MenuItem
import com.example.data.MenuRepository
import com.example.data.MenuThemeTag
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class MenuViewModel(
    private val repository: MenuRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _snackbarEvents = Channel<String>(Channel.BUFFERED)
    val snackbarEvents = _snackbarEvents.receiveAsFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val menusState: StateFlow<UiState<List<Menu>>> = repository.observeMenus(currentUserId)
        .map<List<Menu>, UiState<List<Menu>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing menus", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat daftar menu."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedMenuId = MutableStateFlow<String?>(null)

    val selectedMenu: StateFlow<Menu?> = combine(menusState, _selectedMenuId) { state, requestedId ->
        val menus = (state as? UiState.Success)?.data ?: return@combine null
        if (menus.isEmpty()) return@combine null
        menus.firstOrNull { it.id == requestedId } ?: menus.first()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    val itemsState: StateFlow<UiState<List<MenuItem>>> = selectedMenu
        .flatMapLatest { menu ->
            if (menu == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMenuItems(currentUserId, menu.id)
                    .map<List<MenuItem>, UiState<List<MenuItem>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing items for menu ${menu.id}", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat item menu."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _onlyWithLinks = MutableStateFlow(false)
    val onlyWithLinks: StateFlow<Boolean> = _onlyWithLinks.asStateFlow()

    fun selectMenu(menuId: String) {
        _selectedMenuId.value = menuId
        _selectedCategory.value = "Semua"
        _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun toggleOnlyWithLinks() {
        _onlyWithLinks.value = !_onlyWithLinks.value
    }

    fun emitMessage(message: String) {
        viewModelScope.launch {
            _snackbarEvents.send(message)
        }
    }

    fun createMenu(
        title: String,
        description: String,
        accessLink: String,
        themeTag: MenuThemeTag,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createMenu(title, description, accessLink, themeTag)
            _isSaving.value = false
            result.onSuccess { newId ->
                _selectedMenuId.value = newId
                _snackbarEvents.send("Menu \"$title\" berhasil dibuat.")
                onComplete(true)
            }.onFailure { err ->
                _snackbarEvents.send(err.localizedMessage ?: "Gagal membuat menu.")
                onComplete(false)
            }
        }
    }

    fun updateMenu(
        menuId: String,
        title: String,
        description: String,
        accessLink: String,
        themeTag: MenuThemeTag,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateMenu(menuId, title, description, accessLink, themeTag)
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.send("Menu \"$title\" diperbarui.")
                onComplete(true)
            }.onFailure { err ->
                _snackbarEvents.send(err.localizedMessage ?: "Gagal memperbarui menu.")
                onComplete(false)
            }
        }
    }

    fun deleteMenu(menu: Menu) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteMenu(menu.id)
            _isSaving.value = false
            result.onSuccess {
                if (_selectedMenuId.value == menu.id) {
                    _selectedMenuId.value = null
                }
                _snackbarEvents.send("Menu \"${menu.title}\" telah dihapus.")
            }.onFailure { err ->
                _snackbarEvents.send(err.localizedMessage ?: "Gagal menghapus menu.")
            }
        }
    }

    fun addMenuItem(
        menuId: String,
        name: String,
        description: String,
        category: String,
        priceLabel: String,
        accessLink: String,
        available: Boolean,
        sortOrder: Long,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addMenuItem(
                menuId = menuId,
                name = name,
                description = description,
                category = category,
                priceLabel = priceLabel,
                accessLink = accessLink,
                available = available,
                sortOrder = sortOrder
            )
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.send("Item \"$name\" ditambahkan.")
                onComplete(true)
            }.onFailure { err ->
                _snackbarEvents.send(err.localizedMessage ?: "Gagal menambahkan item.")
                onComplete(false)
            }
        }
    }

    fun updateMenuItem(
        menuId: String,
        itemId: String,
        name: String,
        description: String,
        category: String,
        priceLabel: String,
        accessLink: String,
        available: Boolean,
        sortOrder: Long,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateMenuItem(
                menuId = menuId,
                itemId = itemId,
                name = name,
                description = description,
                category = category,
                priceLabel = priceLabel,
                accessLink = accessLink,
                available = available,
                sortOrder = sortOrder
            )
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.send("Item \"$name\" diperbarui.")
                onComplete(true)
            }.onFailure { err ->
                _snackbarEvents.send(err.localizedMessage ?: "Gagal memperbarui item.")
                onComplete(false)
            }
        }
    }

    fun toggleItemAvailability(menuId: String, item: MenuItem) {
        viewModelScope.launch {
            val nextState = !item.available
            val result = repository.toggleItemAvailability(menuId, item.id, nextState)
            result.onFailure { err ->
                _snackbarEvents.send(err.localizedMessage ?: "Gagal mengubah status item.")
            }
        }
    }

    fun deleteMenuItem(menuId: String, item: MenuItem) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteMenuItem(menuId, item.id)
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.send("Item \"${item.name}\" dihapus.")
            }.onFailure { err ->
                _snackbarEvents.send(err.localizedMessage ?: "Gagal menghapus item.")
            }
        }
    }

    private companion object {
        const val TAG = "MenuVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
