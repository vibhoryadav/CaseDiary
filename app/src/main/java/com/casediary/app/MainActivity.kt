package com.casediary.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.casediary.app.ui.CaseDiaryApp
import com.casediary.app.ui.theme.CaseDiaryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as CaseDiaryApplication).appContainer
        setContent {
            CaseDiaryTheme {
                CaseDiaryApp(appContainer = appContainer)
            }
        }
    }
}
