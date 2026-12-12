package com.example.drunker

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.drunker.ui.ui.DrunkerTheme

@Composable
fun App(container: AppContainer) {
    DrunkerTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            // Aqui depois entra o AppNavGraph recebendo os repositories do container
            Text(
                text = "Drunker conectado ao AppContainer!",
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}