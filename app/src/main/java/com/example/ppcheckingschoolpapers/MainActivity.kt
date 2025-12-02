package com.example.ppcheckingschoolpapers

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ppcheckingschoolpapers.ui.PPCheckingApp
import com.example.ppcheckingschoolpapers.ui.theme.PPCheckingSchoolPapersTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PPCheckingSchoolPapersTheme {
                PPCheckingApp()
            }
        }
    }
}