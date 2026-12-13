package com.samson.receipe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.samson.receipe.ui.ReceipeNavHost
import com.samson.receipe.ui.theme.ReceipeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as ReceipeApp).container
        setContent {
            ReceipeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ReceipeNavHost(container)
                }
            }
        }
    }
}
