package com.samson.receipe.data

data class Recipe(
    val id: String,
    val title: String,
    val ingredients: String,
    val instructions: String,
    val createdAt: Long,
    val updatedAt: Long,
)
