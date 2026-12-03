package com.kultri.bucetagram

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kultri.bucetagram.ui.BucetagramRoot
import com.kultri.bucetagram.ui.theme.BucetagramTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BucetagramTheme {
                BucetagramRoot()
            }
        }
    }
}
