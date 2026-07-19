package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.data.database.AppDatabase
import com.example.data.repository.GiftRepository
import com.example.ui.GiftGeniusApp
import com.example.ui.GiftGeniusViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize SQLite Room database & Repository safely using application context
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = GiftRepository(database.giftDao(), database.reminderDao())

        // Initialize our central ViewModel with our factory pattern
        val viewModel: GiftGeniusViewModel by viewModels {
            GiftGeniusViewModel.provideFactory(application, repository)
        }

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GiftGeniusApp(viewModel = viewModel)
                }
            }
        }
    }
}
