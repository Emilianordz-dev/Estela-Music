package com.estela.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.estela.music.ui.EstelaApp
import com.estela.music.ui.theme.EstelaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EstelaTheme {
                Surface {
                    EstelaApp()
                }
            }
        }
    }
}
