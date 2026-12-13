package com.samson.receipe.sync

import kotlinx.serialization.Serializable

@Serializable
data class RecipeDto(
    val id: String,
    val title: String,
    val ingredients: String = "",
    val instructions: String = "",
    val createdAt: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Serializable
data class RecipeListResponse(
    val cursor: Long,
    val recipes: List<RecipeDto>,
)

@Serializable
data class RecipeWriteResponse(
    val cursor: Long,
    val applied: Boolean? = null,
    val recipe: RecipeDto,
)

@Serializable
data class RecipePayload(
    val title: String,
    val ingredients: String,
    val instructions: String,
    val createdAt: String,
    val updatedAt: String,
    val deleted: Boolean,
)
