package com.samson.receipe

import android.content.Context
import androidx.room.Room
import com.samson.receipe.data.ReceipeDatabase
import com.samson.receipe.data.RecipeRepository
import com.samson.receipe.sync.SyncApi
import com.samson.receipe.sync.SyncSettings
import com.samson.receipe.sync.createHttpClient

class AppContainer(context: Context) {
    private val database = Room.databaseBuilder(
        context,
        ReceipeDatabase::class.java,
        "receipe.db",
    ).build()

    private val settings = SyncSettings(context)
    private val httpClient = createHttpClient()
    private val syncApi = SyncApi(httpClient)

    val repository = RecipeRepository(
        database = database,
        dao = database.recipeDao(),
        api = syncApi,
        settings = settings,
    )
}
