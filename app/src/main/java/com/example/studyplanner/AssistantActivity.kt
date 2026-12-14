
package com.example.studyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.studyplanner.ai.AgentSession
import com.example.studyplanner.ai.ChatLine
import com.example.studyplanner.ui.theme.StudyPlannerTheme
import kotlinx.coroutines.launch

private val chatLineSaver =
    listSaver<SnapshotStateList<ChatLine>, String>(
        save = { lines ->
            lines.flatMap {
                listOf(it.fromUser.toString(), it.text)
            }
        },
        restore = { saved ->
            mutableStateListOf<ChatLine>().apply {
                saved.chunked(2).forEach { pair ->
                    if (pair.size == 2) {
                        add(ChatLine(pair[0].toBoolean(), pair[1]))
                    }
                }
            }
        }
    )

class AssistantActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            StudyPlannerTheme {
                AssistantScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantScreen() {

    val context = LocalContext.current
    val session = remember {
        AgentSession(context.applicationContext)
    }

    val messages = rememberSaveable(saver = chatLineSaver) {
        mutableStateListOf<ChatLine>().apply {
            addAll(session.history())
        }
    }

    var input by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var actionResults by rememberSaveable {
        mutableStateOf(emptyList<String>())
    }
    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    fun sendMessage(message: String) {
        if (message.isBlank() || isLoading) return

        val userMessage = message.trim()

        messages.add(ChatLine(true, userMessage))
        input = ""
        actionResults = emptyList()
        errorMessage = null

        scope.launch {
            isLoading = true

            try {
                val result = session.send(userMessage)

                messages.add(ChatLine(false, result.reply))
                actionResults = result.results

            } catch (e: Exception) {
                errorMessage = e.message ?: "Something went wrong."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(messages.size, isLoading) {
        val lastIndex = messages.size +
                if (isLoading) 1 else 0

        if (lastIndex > 0) {
            listState.animateScrollToItem(lastIndex - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Study Assistant",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Your personal study helper",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            session.clear()
                            messages.clear()
                            actionResults = emptyList()
                            errorMessage = null
                        }
                    ) {
                        Text("Clear")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text("Type your message...")
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                sendMessage(input)
                            }
                        )
                    )

                    Spacer(Modifier.width(8.dp))

                    Button(
                        onClick = { sendMessage(input) },
                        enabled = input.isNotBlank() && !isLoading,
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 14.dp
                        )
                    ) {
                        Text("Send")
                    }
                }
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {

            Spacer(Modifier.height(12.dp))

            if (messages.isEmpty()) {
                WelcomeMessage()

                Spacer(Modifier.height(16.dp))

                Text(
                    "Try asking:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                val suggestions = listOf(
                    "Show my tasks",
                    "Plan my study day",
                    "Add a new task"
                )

                suggestions.forEach { suggestion ->
                    AssistChip(
                        onClick = {
                            sendMessage(suggestion)
                        },
                        label = { Text(suggestion) },
                        enabled = !isLoading
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {

                itemsIndexed(messages) { _, message ->
                    ChatBubble(message)
                }

                if (isLoading) {
                    item {
                        AssistantBubble("Thinking...")
                    }
                }

                if (actionResults.isNotEmpty()) {
                    item {
                        ActionResults(actionResults)
                    }
                }

                if (errorMessage != null) {
                    item {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeMessage() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Hello! 👋",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "I'm your Study Assistant.",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "I can help you organize your tasks and study plan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChatBubble(message: ChatLine) {
    if (message.fromUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 4.dp
                ),
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Text(
                    text = message.text,
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    } else {
        AssistantBubble(message.text)
    }
}

@Composable
private fun AssistantBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 4.dp,
                bottomEnd = 18.dp
            ),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(14.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ActionResults(results: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Text(
            "Action results",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        results.forEach { result ->
            Text(
                text = result,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
    }
}
