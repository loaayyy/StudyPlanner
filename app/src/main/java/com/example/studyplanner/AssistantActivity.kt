package com.example.studyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import com.example.studyplanner.ui.theme.StudyPlannerTheme

// Starter (Loay): empty screen. Farida replaces this file with the real chat screen.
class AssistantActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudyPlannerTheme { Text("AI Assistant") } }
    }
}