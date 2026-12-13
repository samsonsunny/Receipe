package com.samson.receipe.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [RecipeEntity::class], version = 1, exportSchema = false)
abstract class ReceipeDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
}
