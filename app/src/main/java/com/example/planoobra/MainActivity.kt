package com.example.planoobra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.planoobra.data.local.PlanoObraDatabase
import com.example.planoobra.navigation.AppNav
import com.example.planoobra.ui.theme.PlanoObraTheme // Import do tema novo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) {
            PlanoObraDatabase.getInstance(applicationContext).openHelper.writableDatabase
        }
        setContent {
            PlanoObraTheme { // Chamando o tema novo
                AppNav()
            }
        }
    }
}