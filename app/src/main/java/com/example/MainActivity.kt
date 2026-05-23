package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainLayout
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AnalyzerViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val systemDark = isSystemInDarkTheme()
      var darkTheme by remember { mutableStateOf(systemDark) }

      MyApplicationTheme(darkTheme = darkTheme) {
        val viewModel: AnalyzerViewModel = viewModel()
        MainLayout(
          viewModel = viewModel,
          darkTheme = darkTheme,
          onToggleTheme = { darkTheme = !darkTheme }
        )
      }
    }
  }
}
