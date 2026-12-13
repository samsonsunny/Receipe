package com.samson.receipe.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.samson.receipe.AppContainer
import com.samson.receipe.ui.add.AddRecipeScreen
import com.samson.receipe.ui.add.addRecipeViewModel
import com.samson.receipe.ui.detail.RecipeDetailScreen
import com.samson.receipe.ui.detail.recipeDetailViewModel
import com.samson.receipe.ui.kitchen.KitchenScreen
import com.samson.receipe.ui.kitchen.kitchenViewModel

@Composable
fun ReceipeNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val repository = container.repository

    NavHost(navController = navController, startDestination = "kitchen") {
        composable("kitchen") {
            KitchenScreen(
                viewModel = kitchenViewModel(repository),
                onAdd = { navController.navigate("add") },
                onOpenRecipe = { id -> navController.navigate("recipe/$id") },
            )
        }
        composable("add") {
            AddRecipeScreen(
                viewModel = addRecipeViewModel(repository),
                onClose = { navController.popBackStack() },
            )
        }
        composable(
            route = "recipe/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            RecipeDetailScreen(
                viewModel = recipeDetailViewModel(repository, id),
                onBack = { navController.popBackStack() },
            )
        }
    }
}
