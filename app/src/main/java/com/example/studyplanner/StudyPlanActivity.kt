package com.example.studyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import com.example.studyplanner.ui.theme.StudyPlannerTheme

// Starter (Loay): empty screen. Sayed replaces this file with the real Study Plan screen.
class StudyPlanActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudyPlannerTheme { Text("Study Plan") } }
    }
}