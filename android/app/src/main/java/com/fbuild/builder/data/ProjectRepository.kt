package com.fbuild.builder.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.fbuild.builder.dataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.util.UUID

/** Хранилище проектов на DataStore (JSON-массив в preferences). */
class ProjectRepository(private val context: Context) {

    private val keyProjects = stringPreferencesKey("projects_json")
    private val keyCurrent = stringPreferencesKey("current_project_id")

    fun observeProjects(): Flow<List<Project>> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyProjects] ?: return@map emptyList()
        try {
            val arr = JSONArray(raw)
            List(arr.length()) { Project.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getAll(): List<Project> = observeProjects().first()

    suspend fun getById(id: String): Project? = getAll().firstOrNull { it.id == id }

    suspend fun save(project: Project) {
        val list = getAll().toMutableList()
        val idx = list.indexOfFirst { it.id == project.id }
        project.updatedAt = System.currentTimeMillis()
        if (idx >= 0) list[idx] = project else list.add(project)
        persist(list)
    }

    suspend fun delete(id: String) {
        persist(getAll().filter { it.id != id })
    }

    suspend fun duplicate(id: String) {
        val p = getById(id) ?: return
        save(
            p.copy(
                id = UUID.randomUUID().toString(),
                name = p.name + " (копия)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setCurrent(id: String) {
        context.dataStore.edit { it[keyCurrent] = id }
    }

    suspend fun getCurrentId(): String? = context.dataStore.data.first()[keyCurrent]

    private suspend fun persist(list: List<Project>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        context.dataStore.edit { it[keyProjects] = arr.toString() }
    }
}
