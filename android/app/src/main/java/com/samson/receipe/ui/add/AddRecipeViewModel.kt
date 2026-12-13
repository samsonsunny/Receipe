package com.samson.receipe.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samson.receipe.data.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddRecipeForm(
    val title: String = "",
    val ingredients: String = "",
    val instructions: String = "",
    val saving: Boolean = false,
) {
    val canSave: Boolean get() = title.isNotBlank() && !saving
}

class AddRecipeViewModel(private val repository: RecipeRepository) : ViewModel() {
    private val _form = MutableStateFlow(AddRecipeForm())
    val form: StateFlow<AddRecipeForm> = _form.asStateFlow()

    fun setTitle(value: String) = _form.update { it.copy(title = value) }

    fun setIngredients(value: String) = _form.update { it.copy(ingredients = value) }

    fun setInstructions(value: String) = _form.update { it.copy(instructions = value) }

    fun save(onSaved: () -> Unit) {
        val current = _form.value
        if (!current.canSave) return
        _form.value = current.copy(saving = true)
        viewModelScope.launch {
            repository.addRecipe(current.title, current.ingredients, current.instructions)
            _form.update { it.copy(saving = false) }
            onSaved()
        }
    }
}
