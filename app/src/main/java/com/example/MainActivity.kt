package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.PanelPreferencesRepository
import com.example.ui.PanelViewModel
import com.example.ui.ShanviPanelApp
import com.example.ui.theme.ShanviPanelTheme

class MainActivity : ComponentActivity() {

    private val panelViewModel: PanelViewModel by viewModels {
        PanelViewModel.Factory(PanelPreferencesRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            ShanviPanelTheme {
                ShanviPanelApp(viewModel = panelViewModel)
            }
        }
    }
}
