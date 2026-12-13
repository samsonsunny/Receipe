package com.samson.receipe.data

import androidx.room.withTransaction
import com.samson.receipe.sync.RecipeDto
import com.samson.receipe.sync.RecipePayload
import com.samson.receipe.sync.SyncApi
import com.samson.receipe.sync.SyncSettings
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RecipeRepository(
    private val database: ReceipeDatabase,
    private val dao: RecipeDao,
    private val api: SyncApi,
    private val settings: SyncSettings,
) {
    private val syncMutex = Mutex()

    val baseUrl: String get() = settings.baseUrl
    val token: String get() = settings.token
    val isConfigured: Boolean get() = settings.isConfigured
    val cursor: Long get() = settings.cursor

    fun observeRecipes(): Flow<List<Recipe>> =
        dao.observeActive().map { entities -> entities.map { it.toRecipe() } }

    fun observeRecipe(id: String): Flow<Recipe?> =
        dao.observeById(id).map { entity -> entity?.toRecipe() }

    suspend fun addRecipe(title: String, ingredients: String, instructions: String) {
        val now = System.currentTimeMillis()
        val entity = RecipeEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            ingredients = ingredients.trim(),
            instructions = instructions.trim(),
            createdAt = now,
            updatedAt = now,
            deleted = false,
            pending = true,
        )
        dao.upsert(entity)
        runCatching { sync() }
    }

    suspend fun deleteRecipe(id: String) {
        val existing = dao.getById(id) ?: return
        dao.upsert(
            existing.copy(
                deleted = true,
                updatedAt = System.currentTimeMillis(),
                pending = true,
            ),
        )
        runCatching { sync() }
    }

    fun updateSettings(baseUrl: String, token: String) {
        val previousBaseUrl = settings.baseUrl
        settings.save(baseUrl, token)
        if (settings.baseUrl != previousBaseUrl) {
            settings.cursor = 0
        }
    }

    suspend fun sync() {
        syncMutex.withLock {
            if (!settings.isConfigured) {
                return@withLock
            }

            val baseUrl = settings.baseUrl.trimEnd('/')
            val token = settings.token

            val pull = api.list(baseUrl, token, settings.cursor)
            database.withTransaction {
                pull.recipes.forEach { applyServer(it) }
            }
            settings.cursor = pull.cursor

            for (entity in dao.getPending()) {
                val pushed = runCatching {
                    if (entity.deleted) {
                        api.delete(baseUrl, token, entity.id)
                    } else {
                        api.put(baseUrl, token, entity.id, entity.toPayload())
                    }
                }
                if (pushed.isSuccess) {
                    dao.markPushed(entity.id)
                }
            }

            val pullAfterPush = api.list(baseUrl, token, settings.cursor)
            database.withTransaction {
                pullAfterPush.recipes.forEach { applyServer(it) }
            }
            settings.cursor = pullAfterPush.cursor
        }
    }

    private suspend fun applyServer(dto: RecipeDto) {
        val local = dao.getById(dto.id)
        val serverUpdated = Instant.parse(dto.updatedAt).toEpochMilli()
        when {
            local == null -> if (!dto.deleted) {
                dao.upsert(dto.toEntity(pending = false))
            }

            dto.deleted -> dao.hardDelete(dto.id)
            serverUpdated >= local.updatedAt -> dao.upsert(dto.toEntity(pending = false))
            else -> Unit
        }
    }
}

fun RecipeEntity.toRecipe(): Recipe = Recipe(
    id = id,
    title = title,
    ingredients = ingredients,
    instructions = instructions,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun RecipeDto.toEntity(pending: Boolean): RecipeEntity = RecipeEntity(
    id = id,
    title = title,
    ingredients = ingredients,
    instructions = instructions,
    createdAt = Instant.parse(createdAt).toEpochMilli(),
    updatedAt = Instant.parse(updatedAt).toEpochMilli(),
    deleted = deleted,
    pending = pending,
)

fun RecipeEntity.toPayload(): RecipePayload = RecipePayload(
    title = title,
    ingredients = ingredients,
    instructions = instructions,
    createdAt = Instant.ofEpochMilli(createdAt).toString(),
    updatedAt = Instant.ofEpochMilli(updatedAt).toString(),
    deleted = deleted,
)
