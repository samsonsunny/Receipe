package com.samson.receipe.ui.kitchen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samson.receipe.data.Recipe
import com.samson.receipe.data.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SyncState { Idle, NotConfigured, Syncing, Synced, Failed }

class KitchenViewModel(private val repository: RecipeRepository) : ViewModel() {
    val recipes: StateFlow<List<Recipe>> = repository.observeRecipes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    init {
        sync()
    }

    fun sync() {
        viewModelScope.launch {
            if (!repository.isConfigured) {
                _syncState.value = SyncState.NotConfigured
                return@launch
            }
            _syncState.value = SyncState.Syncing
            val result = runCatching { repository.sync() }
            _syncState.value = if (result.isSuccess) SyncState.Synced else SyncState.Failed
        }
    }

    fun delete(recipe: Recipe) {
        viewModelScope.launch { repository.deleteRecipe(recipe.id) }
    }

    fun currentBaseUrl(): String = repository.baseUrl

    fun currentToken(): String = repository.token

    fun saveSettings(baseUrl: String, token: String) {
        repository.updateSettings(baseUrl, token)
        sync()
    }
}
