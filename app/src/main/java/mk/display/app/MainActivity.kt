package mk.display.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import mk.display.app.ui.DisplayMkApp
import mk.display.app.ui.theme.DisplayMkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DisplayMkTheme {
                DisplayMkApp()
            }
        }
    }
}
