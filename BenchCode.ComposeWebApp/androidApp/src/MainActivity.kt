package org.codebench.composewebapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.codebench.composewebapp.ui.preview.MockupDemo

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            App()
        }
    }
}

@Preview(name = "BenchCode — компьютер", widthDp = 1440, heightDp = 900)
@Preview(name = "BenchCode — телефон", widthDp = 390, heightDp = 844)
@Composable
fun AppAndroidPreview() {
    MockupDemo()
}
