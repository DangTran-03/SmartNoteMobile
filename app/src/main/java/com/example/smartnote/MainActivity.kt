package com.example.smartnote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.smartnote.ui.screens.ThemeCheckScreen
import com.example.smartnote.ui.screens.dashboard.DashboardScreen
import com.example.smartnote.ui.theme.SmartNoteTheme
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartnote.ui.common.ViewModelFactory
import com.example.smartnote.ui.navigation.AppNavHost
import com.example.smartnote.ui.screens.dashboard.DashboardScreen
import com.example.smartnote.ui.theme.SmartNoteTheme
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = ViewModelFactory((application as SmartNoteApp).container)
        setContent {
            SmartNoteTheme {
                //DashboardScreen(viewModel = viewModel(factory = factory))
                AppNavHost(factory)
            }
        }
    }
}
