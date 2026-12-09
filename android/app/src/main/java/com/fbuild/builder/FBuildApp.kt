package com.fbuild.builder

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.fbuild.builder.data.ProjectRepository

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fbuild_prefs")

class FBuildApp : Application() {
    lateinit var repository: ProjectRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ProjectRepository(this)
    }
}
