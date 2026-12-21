# Study Planner

An Android app (Kotlin) that helps university students organize their subjects, tasks and study time.
FNI-421 Mobile Computing — Ain Shams University, FCIS.

## Project Abstract

The 2-page ACM abstract for this project:
[Study Planner ACM Abstract (DOCX)](Study_Planner_ACM_Abstract.docx)
[Study Planner ACM Abstract (PDF)](./Study_Planner_ACM_Abstract.pdf)

## Phase 2

### What Phase 2 adds

| Requirement | What we built |
|---|---|
| **Agentic Support** | An AI assistant (Gemini) that **controls the app**: it adds subjects, adds / edits / deletes tasks, marks them done, and saves an AI study plan in the database |
| **Flutter** | A separate **Study Timer** (Pomodoro) app in [`flutter_study_timer/`](flutter_study_timer/) |
| **Stretch** | **JUnit** tests for the AI reply parser and **Mockito** tests for the action executor, plus Room database tests on the emulator |

### How the AI agent works

1. The student writes a message in the **Assistant** screen (or taps **Generate with AI** in **Study Plan**).
2. `AgentSession` sends it to **Gemini** with the rules, today's date and the student's subjects and tasks (`PromptBuilder`).
3. Gemini answers with JSON: a short reply + a list of **actions**.
4. `ActionParser` turns the JSON into actions, and `ActionExecutor` runs them on the **Room** database.
5. Every screen reads the database, so Subjects, Tasks, Calendar and Study Plan update by themselves.

Actions: `ADD_SUBJECT`, `ADD_TASK`, `UPDATE_TASK`, `DELETE_TASK`, `SET_DONE`, `SAVE_PLAN`.

If a Gemini model is busy (503 / 429 / timeout), `GeminiClient` tries the next model in its list,
so the student only sees an error if all models are busy.

### Team

| Member | Phase 2 part |
|---|---|
| Loay | Database v2 (study sessions table + migration), API key setup, starter files, database tests |
| Salma | Gemini client, prompt builder, agent session (chat history), Assistant / Plan buttons |
| Aya | Action parser and executor (the agent's control) + JUnit and Mockito tests |
| Farida | Assistant chat screen |
| Sayed | Study Plan screen + Mockito tests |
| Nour | Flutter Study Timer app + widget tests |

## How to run

### 1. Add your Gemini API key

The key is **not** in the repo. Each member uses their own key:

1. Get a free key from [Google AI Studio](https://aistudio.google.com/apikey).
2. Open `local.properties` in the project root (it is ignored by Git) and add one line:
   ```
   GEMINI_API_KEY=your_key_here
   ```
3. **Sync** Gradle, then **Build → Rebuild Project** (the key is copied into `BuildConfig` at build time).

Never put the key in code and never commit `local.properties`.

### 2. Run the Android app

Open the project in Android Studio and press **Run**.
From the **Subjects** screen: **Assistant** opens the AI chat, **Plan** opens the AI study plan.

### 3. Run the tests

```bash
# JUnit + Mockito (on the computer, no emulator needed)
./gradlew testDebugUnitTest

# Room database tests (emulator must be running)
./gradlew connectedDebugAndroidTest
```

| Test file | Type | Tests |
|---|---|---|
| `ActionParserTest` | JUnit | 18 |
| `ActionExecutorTest` | Mockito | 17 |
| `ActionExecutorMockitoTest` | Mockito | 5 |
| `DatabaseTest` | Instrumented (emulator) | 7 |

### 4. Run the Flutter Study Timer

```bash
cd flutter_study_timer
flutter pub get
flutter test
flutter run
```

More details in [`flutter_study_timer/README.md`](flutter_study_timer/README.md).