package com.fbuild.builder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.fbuild.builder.data.ProjectRepository
import com.fbuild.builder.ui.EditorScreen
import com.fbuild.builder.ui.HomeScreen
import com.fbuild.builder.ui.PreviewScreen
import com.fbuild.builder.ui.theme.FBuildTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as FBuildApp).repository
        setContent {
            FBuildTheme {
                AppNav(repo)
            }
        }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data class Editor(val projectId: String) : Screen
    data class Preview(val projectId: String) : Screen
}

@Composable
private fun AppNav(repo: ProjectRepository) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    when (val s = screen) {
        Screen.Home -> HomeScreen(
            repo = repo,
            onOpenEditor = { screen = Screen.Editor(it) },
            onOpenPreview = { screen = Screen.Preview(it) }
        )
        is Screen.Editor -> EditorScreen(
            repo = repo,
            projectId = s.projectId,
            onBack = { screen = Screen.Home },
            onPreview = { screen = Screen.Preview(s.projectId) }
        )
        is Screen.Preview -> PreviewScreen(
            repo = repo,
            projectId = s.projectId,
            onBack = { screen = Screen.Editor(s.projectId) }
        )
    }
}
