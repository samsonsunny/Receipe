package com.samson.receipe.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes WHERE deleted = 0 ORDER BY createdAt DESC")
    fun observeActive(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id AND deleted = 0 LIMIT 1")
    fun observeById(id: String): Flow<RecipeEntity?>

    @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecipeEntity?

    @Query("SELECT * FROM recipes WHERE pending = 1")
    suspend fun getPending(): List<RecipeEntity>

    @Upsert
    suspend fun upsert(entity: RecipeEntity)

    @Query("UPDATE recipes SET pending = 0 WHERE id = :id")
    suspend fun markPushed(id: String)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun hardDelete(id: String)
}
