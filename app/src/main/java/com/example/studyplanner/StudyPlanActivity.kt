package com.example.studyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.studyplanner.ai.AgentSession
import com.example.studyplanner.data.AppDatabase
import com.example.studyplanner.data.PlanItem
import com.example.studyplanner.data.StudySessionDao
import com.example.studyplanner.ui.theme.StudyPlannerTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/** Sayed (M5): shows the AI study plan and lets the user generate a new one. */
class StudyPlanActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionDao = AppDatabase.getInstance(this).studySessionDao()
        val agent = AgentSession(this)

        setContent {
            StudyPlannerTheme {
                StudyPlanRoute(
                    sessionDao = sessionDao,
                    agent = agent,
                    onBack = { finish() }
                )
            }
        }
    }
}

/** The message sent to the AI when the user taps "Generate with AI". */
private const val PLAN_REQUEST =
    "Make me a study plan for my unfinished tasks before their deadlines and save it."

/** Talks to the database and the AI and holds the screen state; the UI itself is in [StudyPlanScreen]. */
@Composable
fun StudyPlanRoute(
    sessionDao: StudySessionDao,
    agent: AgentSession,
    onBack: () -> Unit
) {
    // Room Flow: the list updates by itself when a plan is saved or a task is deleted.
    val plan by remember { sessionDao.getUpcoming(System.currentTimeMillis()) }
        .collectAsState(initial = emptyList())

    var loading by remember { mutableStateOf(false) }
    var reply by rememberSaveable { mutableStateOf("") }   // survives rotation
    val scope = rememberCoroutineScope()

    StudyPlanScreen(
        plan = plan,
        loading = loading,
        reply = reply,
        onBack = onBack,
        onGenerate = {
            loading = true
            reply = ""
            scope.launch {
                reply = try {
                    val result = agent.send(PLAN_REQUEST)
                    // The AI's text, then one ✓ / ✗ line per action
                    (listOf(result.reply) + result.results)
                        .filter { it.isNotBlank() }
                        .joinToString("\n")
                } catch (e: Exception) {
                    "Something went wrong: ${e.message}"
                }
                loading = false
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyPlanScreen(
    plan: List<PlanItem>,
    loading: Boolean,
    reply: String,
    onBack: () -> Unit,
    onGenerate: () -> Unit
) {
    val dayFormat = remember { SimpleDateFormat("EEEE, d MMM", Locale.US) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.US) }

    // Group the sessions by day, keeping their time order
    val days = plan.groupBy { dayFormat.format(Date(it.startTime)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Study Plan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Generate button (shows a loading circle while waiting for the AI)
            item {
                Button(
                    onClick = onGenerate,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Generating…")
                    } else {
                        Text("Generate with AI")
                    }
                }
            }

            // 2. The AI's reply and the result lines
            if (reply.isNotBlank()) {
                item {
                    Text(text = reply, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // 3. Empty state
            if (plan.isEmpty()) {
                item {
                    Text(
                        text = "No study plan yet — tap \"Generate with AI\".",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            }

            // 4. The sessions, grouped by day
            days.forEach { (day, sessions) ->
                item(key = "day_$day") {
                    Text(
                        text = day,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(sessions, key = { it.id }) { session ->
                    SessionCard(session = session, timeFormat = timeFormat)
                }
            }
        }
    }
}

/** One study session: time, task, subject and note. */
@Composable
fun SessionCard(session: PlanItem, timeFormat: SimpleDateFormat) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${timeFormat.format(Date(session.startTime))} – ${timeFormat.format(Date(session.endTime))}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = session.taskTitle,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
            Text(text = session.subjectName, style = MaterialTheme.typography.bodySmall)
            if (session.note.isNotBlank()) {
                Text(text = session.note, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StudyPlanScreenPreview() {
    val hour = 60 * 60 * 1000L
    StudyPlannerTheme {
        StudyPlanScreen(
            plan = listOf(
                PlanItem(1, 18 * hour, 19 * hour, "Revise chapter 3", "Quiz 2", "Mobile Computing"),
                PlanItem(2, 20 * hour, 21 * hour, "", "Sheet 4", "Data Mining")
            ),
            loading = false,
            reply = "Here is your plan!\n✓ Saved a study plan with 2 sessions",
            onBack = {},
            onGenerate = {}
        )
    }
}