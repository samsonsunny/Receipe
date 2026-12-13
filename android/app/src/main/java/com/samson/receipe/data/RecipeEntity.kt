package com.samson.receipe.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "recipes", indices = [Index("updatedAt")])
data class RecipeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val ingredients: String,
    val instructions: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean,
    val pending: Boolean,
)
