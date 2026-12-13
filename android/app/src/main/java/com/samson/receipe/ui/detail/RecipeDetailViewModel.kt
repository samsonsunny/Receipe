package com.samson.receipe.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samson.receipe.data.Recipe
import com.samson.receipe.data.RecipeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class RecipeDetailViewModel(repository: RecipeRepository, id: String) : ViewModel() {
    val recipe: StateFlow<Recipe?> = repository.observeRecipe(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
