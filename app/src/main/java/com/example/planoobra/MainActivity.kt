package com.example.planoobra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.planoobra.data.di.OfflineFirstContainer
import com.example.planoobra.navigation.AppNav
import com.example.planoobra.ui.theme.PlanoObraTheme // Import do tema novo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val offlineFirst = OfflineFirstContainer.getInstance(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            offlineFirst.database.openHelper.writableDatabase
            offlineFirst.syncManager.sincronizarTudo()
        }
        setContent {
            PlanoObraTheme { // Chamando o tema novo
                AppNav()
            }
        }
    }
}