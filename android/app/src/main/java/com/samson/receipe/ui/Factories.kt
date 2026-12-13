package com.samson.receipe.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.samson.receipe.data.RecipeRepository
import com.samson.receipe.ui.add.AddRecipeViewModel
import com.samson.receipe.ui.detail.RecipeDetailViewModel
import com.samson.receipe.ui.kitchen.KitchenViewModel

@Composable
fun kitchenViewModel(repository: RecipeRepository): KitchenViewModel =
    viewModel(factory = viewModelFactory { initializer { KitchenViewModel(repository) } })

@Composable
fun addRecipeViewModel(repository: RecipeRepository): AddRecipeViewModel =
    viewModel(factory = viewModelFactory { initializer { AddRecipeViewModel(repository) } })

@Composable
fun recipeDetailViewModel(repository: RecipeRepository, id: String): RecipeDetailViewModel =
    viewModel(
        key = id,
        factory = viewModelFactory { initializer { RecipeDetailViewModel(repository, id) } },
    )
