package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AraiMode
import com.example.data.model.QuizQuestion
import com.example.data.model.ToolType
import com.example.ui.ToolUiState
import com.example.ui.components.MarkdownText
import com.example.ui.components.ThinkingPulseRow
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareTextIntent

private fun toolIcon(type: ToolType): ImageVector = when (type) {
    ToolType.SUMMARIZER -> Icons.Rounded.Summarize
    ToolType.TRANSLATOR -> Icons.Rounded.Translate
    ToolType.CODE_HELPER -> Icons.Rounded.Code
    ToolType.QUIZ_MAKER -> Icons.Rounded.Quiz
    ToolType.WRITER -> Icons.Rounded.Create
    ToolType.BRAINSTORM -> Icons.Rounded.Lightbulb
    ToolType.SOLVER -> Icons.Rounded.Calculate
    ToolType.STORY -> Icons.AutoMirrored.Rounded.MenuBook
}

@Composable
fun ToolsScreen(
    toolState: ToolUiState,
    speakingKey: String?,
    onOpenTool: (ToolType) -> Unit,
    onCloseTool: () -> Unit,
    onRunTextTool: (ToolType, String, String, AraiMode) -> Unit,
    onRunQuizTool: (String, String, Int) -> Unit,
    onSelectQuizAnswer: (Int, Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onResetQuiz: () -> Unit,
    onSaveToChat: (String, String, String, AraiMode) -> Unit,
    onToggleSpeech: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTool = toolState.selectedTool
    if (activeTool != null) {
        BackHandler { onCloseTool() }
        ToolWorkspace(
            tool = activeTool,
            toolState = toolState,
            isSpeaking = speakingKey == "tool_${activeTool.id}",
            onBack = onCloseTool,
            onRunTextTool = onRunTextTool,
            onRunQuizTool = onRunQuizTool,
            onSelectQuizAnswer = onSelectQuizAnswer,
            onSubmitQuiz = onSubmitQuiz,
            onResetQuiz = onResetQuiz,
            onSaveToChat = onSaveToChat,
            onToggleSpeech = onToggleSpeech,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = "ARAI++ Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Classic smart tools for studying, building, writing & creating.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolType.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { tool ->
                            ToolHubCard(
                                tool = tool,
                                accentColor = if (pair.indexOf(tool) == 0 && tool.ordinal % 4 < 2) {
                                    MaterialTheme.colorScheme.primary
                                } else if (tool.ordinal % 3 == 0) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                },
                                onClick = { onOpenTool(tool) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolHubCard(
    tool: ToolType,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(148.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("tool_card_${tool.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Icon(
                        imageVector = toolIcon(tool),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Text(
                    text = tool.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun ToolWorkspace(
    tool: ToolType,
    toolState: ToolUiState,
    isSpeaking: Boolean,
    onBack: () -> Unit,
    onRunTextTool: (ToolType, String, String, AraiMode) -> Unit,
    onRunQuizTool: (String, String, Int) -> Unit,
    onSelectQuizAnswer: (Int, Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onResetQuiz: () -> Unit,
    onSaveToChat: (String, String, String, AraiMode) -> Unit,
    onToggleSpeech: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by rememberSaveable(tool.id) { mutableStateOf("") }
    var optionOne by rememberSaveable(tool.id) { mutableStateOf(defaultOptionOne(tool)) }
    var optionTwo by rememberSaveable(tool.id) { mutableStateOf(defaultOptionTwo(tool)) }
    var quizCount by rememberSaveable(tool.id) { mutableIntStateOf(5) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tool_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Studio"
                )
            }
            Icon(
                imageVector = toolIcon(tool),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val primaryChoices = getPrimaryChoices(tool)
                    if (primaryChoices.isNotEmpty()) {
                        Text(
                            text = getPrimaryLabel(tool),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            primaryChoices.forEach { choice ->
                                FilterChip(
                                    selected = optionOne == choice,
                                    onClick = { optionOne = choice },
                                    label = { Text(choice) }
                                )
                            }
                        }
                    }

                    val secondaryChoices = getSecondaryChoices(tool)
                    if (secondaryChoices.isNotEmpty()) {
                        Text(
                            text = getSecondaryLabel(tool),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            secondaryChoices.forEach { choice ->
                                FilterChip(
                                    selected = optionTwo == choice,
                                    onClick = { optionTwo = choice },
                                    label = { Text(choice) }
                                )
                            }
                        }
                    }

                    if (tool == ToolType.QUIZ_MAKER) {
                        Text(
                            text = "Questions",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 5, 7).forEach { count ->
                                FilterChip(
                                    selected = quizCount == count,
                                    onClick = { quizCount = count },
                                    label = { Text("$count Qs") }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text(getInputLabel(tool)) },
                        placeholder = { Text(getInputPlaceholder(tool)) },
                        minLines = if (tool == ToolType.QUIZ_MAKER || tool == ToolType.BRAINSTORM) 2 else 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tool_input_field")
                    )

                    Button(
                        onClick = {
                            if (tool == ToolType.QUIZ_MAKER) {
                                onRunQuizTool(inputText.trim(), optionOne, quizCount)
                            } else {
                                val (prompt, summary, mode) = buildToolPrompt(
                                    tool,
                                    inputText.trim(),
                                    optionOne,
                                    optionTwo
                                )
                                onRunTextTool(tool, prompt, summary, mode)
                            }
                        },
                        enabled = inputText.isNotBlank() && !toolState.isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("tool_run_button")
                    ) {
                        if (toolState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Working…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(getButtonLabel(tool))
                        }
                    }
                }
            }

            // Error
            if (toolState.errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = toolState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Quiz Output
            if (tool == ToolType.QUIZ_MAKER && toolState.quizQuestions.isNotEmpty()) {
                item {
                    InteractiveQuizPanel(
                        questions = toolState.quizQuestions,
                        selections = toolState.quizSelections,
                        submitted = toolState.quizSubmitted,
                        onSelect = onSelectQuizAnswer,
                        onSubmit = onSubmitQuiz,
                        onReset = onResetQuiz
                    )
                }
            }

            // Text / Streaming Output
            if (tool != ToolType.QUIZ_MAKER && (toolState.isLoading || toolState.outputText.isNotBlank())) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ARAI++ Result",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (toolState.outputText.isNotBlank()) {
                                    Row {
                                        IconButton(onClick = {
                                            copyToClipboard(context, tool.title, toolState.outputText)
                                        }) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy result",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            onToggleSpeech("tool_${tool.id}", toolState.outputText)
                                        }) {
                                            Icon(
                                                if (isSpeaking) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                                contentDescription = if (isSpeaking) "Stop reading" else "Read aloud",
                                                tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            shareTextIntent(context, "ARAI++ — ${tool.title}", toolState.outputText)
                                        }) {
                                            Icon(
                                                Icons.Rounded.Share,
                                                contentDescription = "Share result",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (toolState.outputText.isBlank()) {
                                ThinkingPulseRow()
                            } else {
                                MarkdownText(markdown = toolState.outputText)
                                if (toolState.isLoading) {
                                    Spacer(Modifier.height(6.dp))
                                    ThinkingPulseRow(label = "Streaming…")
                                }
                            }
                            if (!toolState.isLoading && toolState.outputText.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        onSaveToChat(
                                            toolState.lastPromptSummary.ifBlank { tool.title },
                                            toolState.lastPromptSummary.ifBlank { "${tool.title}: $inputText" },
                                            toolState.outputText,
                                            modeForTool(tool)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Continue in Chat")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveQuizPanel(
    questions: List<QuizQuestion>,
    selections: Map<Int, Int>,
    submitted: Boolean,
    onSelect: (Int, Int) -> Unit,
    onSubmit: () -> Unit,
    onReset: () -> Unit
) {
    val score = questions.indices.count { idx -> selections[idx] == questions[idx].correctIndex }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (submitted) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Score: $score / ${questions.size}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    OutlinedButton(onClick = onReset, shape = RoundedCornerShape(10.dp)) {
                        Text("Retry")
                    }
                }
            }
        }

        questions.forEachIndexed { qIdx, q ->
            val picked = selections[qIdx]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Q${qIdx + 1}. ${q.question}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    q.options.forEachIndexed { oIdx, option ->
                        val isPicked = picked == oIdx
                        val isCorrect = oIdx == q.correctIndex
                        val bg = when {
                            submitted && isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                            submitted && isPicked && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                            isPicked -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val border = when {
                            submitted && isCorrect -> MaterialTheme.colorScheme.tertiary
                            submitted && isPicked && !isCorrect -> MaterialTheme.colorScheme.error
                            isPicked -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !submitted) { onSelect(qIdx, oIdx) },
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            border = BorderStroke(1.dp, border)
                        ) {
                            Text(
                                text = "${('A' + oIdx)}. $option",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                    if (submitted && q.explanation.isNotBlank()) {
                        Text(
                            text = "Note: ${q.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        if (!submitted) {
            Button(
                onClick = onSubmit,
                enabled = selections.size == questions.size,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Check Answers (${selections.size}/${questions.size})")
            }
        }
    }
}

private fun defaultOptionOne(tool: ToolType): String = when (tool) {
    ToolType.SUMMARIZER -> "Key Bullets"
    ToolType.TRANSLATOR -> "Hindi"
    ToolType.CODE_HELPER -> "Kotlin"
    ToolType.QUIZ_MAKER -> "Medium"
    ToolType.WRITER -> "Essay"
    ToolType.BRAINSTORM -> "Robotics Project"
    ToolType.SOLVER -> "Step-by-Step"
    ToolType.STORY -> "Sci-Fi"
}

private fun defaultOptionTwo(tool: ToolType): String = when (tool) {
    ToolType.CODE_HELPER -> "Write"
    ToolType.WRITER -> "Friendly"
    ToolType.STORY -> "Short"
    else -> ""
}

private fun getPrimaryLabel(tool: ToolType): String = when (tool) {
    ToolType.SUMMARIZER -> "Summary Format"
    ToolType.TRANSLATOR -> "Target Language"
    ToolType.CODE_HELPER -> "Language"
    ToolType.QUIZ_MAKER -> "Difficulty"
    ToolType.WRITER -> "Format"
    ToolType.BRAINSTORM -> "Focus Area"
    ToolType.SOLVER -> "Explanation Depth"
    ToolType.STORY -> "Genre"
}

private fun getPrimaryChoices(tool: ToolType): List<String> = when (tool) {
    ToolType.SUMMARIZER -> listOf("Key Bullets", "One-Line TL;DR", "Study Notes")
    ToolType.TRANSLATOR -> listOf("Hindi", "English", "Spanish", "French", "Japanese", "German", "Bengali", "Tamil", "Arabic")
    ToolType.CODE_HELPER -> listOf("Kotlin", "Python", "Arduino C++", "JavaScript", "HTML/CSS", "Java")
    ToolType.QUIZ_MAKER -> listOf("Easy", "Medium", "Hard")
    ToolType.WRITER -> listOf("Essay", "Email", "Speech", "Paragraph", "Application")
    ToolType.BRAINSTORM -> listOf("Robotics Project", "Art Concept", "App Idea", "Science Fair", "YouTube Video")
    ToolType.SOLVER -> listOf("Step-by-Step", "Quick Answer", "With Formula")
    ToolType.STORY -> listOf("Sci-Fi", "Mystery", "Adventure", "Fantasy", "Heartwarming")
}

private fun getSecondaryLabel(tool: ToolType): String = when (tool) {
    ToolType.CODE_HELPER -> "Action"
    ToolType.WRITER -> "Tone"
    ToolType.STORY -> "Length"
    else -> ""
}

private fun getSecondaryChoices(tool: ToolType): List<String> = when (tool) {
    ToolType.CODE_HELPER -> listOf("Write", "Debug", "Explain", "Optimize")
    ToolType.WRITER -> listOf("Friendly", "Formal", "Creative", "Concise")
    ToolType.STORY -> listOf("Short", "Medium", "Epic")
    else -> emptyList()
}

private fun getInputLabel(tool: ToolType): String = when (tool) {
    ToolType.SUMMARIZER -> "Paste text or notes"
    ToolType.TRANSLATOR -> "Text to translate"
    ToolType.CODE_HELPER -> "Describe task or paste code"
    ToolType.QUIZ_MAKER -> "Quiz topic"
    ToolType.WRITER -> "Topic or key points"
    ToolType.BRAINSTORM -> "Theme or materials you have"
    ToolType.SOLVER -> "Enter math, physics, or logic problem"
    ToolType.STORY -> "Story premise or characters"
}

private fun getInputPlaceholder(tool: ToolType): String = when (tool) {
    ToolType.SUMMARIZER -> "Paste a chapter, article, or messy notes…"
    ToolType.TRANSLATOR -> "Hello! I am building a robot with Arduino."
    ToolType.CODE_HELPER -> "e.g., Blink an LED smoothly using PWM on Arduino Uno…"
    ToolType.QUIZ_MAKER -> "e.g., Newton's Laws of Motion, Robotics Sensors…"
    ToolType.WRITER -> "e.g., Leave application for science exhibition…"
    ToolType.BRAINSTORM -> "e.g., Ultrasonic sensor + servo motor + cardboard…"
    ToolType.SOLVER -> "e.g., Solve 2x^2 - 5x + 2 = 0"
    ToolType.STORY -> "e.g., A 9th class inventor whose sketch comes alive…"
}

private fun getButtonLabel(tool: ToolType): String = when (tool) {
    ToolType.SUMMARIZER -> "Summarize Now"
    ToolType.TRANSLATOR -> "Translate"
    ToolType.CODE_HELPER -> "Run Code Helper"
    ToolType.QUIZ_MAKER -> "Generate Quiz"
    ToolType.WRITER -> "Write Draft"
    ToolType.BRAINSTORM -> "Spark Ideas"
    ToolType.SOLVER -> "Solve Problem"
    ToolType.STORY -> "Create Story"
}

private fun modeForTool(tool: ToolType): AraiMode = when (tool) {
    ToolType.CODE_HELPER -> AraiMode.APP_BUILDER
    ToolType.SOLVER, ToolType.QUIZ_MAKER, ToolType.SUMMARIZER -> AraiMode.STUDY
    ToolType.STORY, ToolType.BRAINSTORM -> AraiMode.ART
    else -> AraiMode.CLASSIC
}

private fun buildToolPrompt(
    tool: ToolType,
    input: String,
    opt1: String,
    opt2: String
): Triple<String, String, AraiMode> = when (tool) {
    ToolType.SUMMARIZER -> Triple(
        "Summarize the following text in the format '$opt1'. Preserve accuracy and key facts:\n\n$input",
        "Summarize ($opt1): ${input.take(50)}",
        AraiMode.STUDY
    )
    ToolType.TRANSLATOR -> Triple(
        "Translate the following text naturally into $opt1. Provide the translation first, followed by a brief pronunciation or nuance note if helpful:\n\n$input",
        "Translate to $opt1: ${input.take(50)}",
        AraiMode.CLASSIC
    )
    ToolType.CODE_HELPER -> Triple(
        "Using $opt1, please $opt2 the following code or task. Explain clearly and include clean fenced code blocks:\n\n$input",
        "Code ($opt1 • $opt2): ${input.take(50)}",
        if (opt1.contains("Arduino", ignoreCase = true)) AraiMode.ROBOTICS else AraiMode.APP_BUILDER
    )
    ToolType.WRITER -> Triple(
        "Write a polished $opt1 with a $opt2 tone based on the following details:\n\n$input",
        "$opt1 ($opt2): ${input.take(50)}",
        AraiMode.CLASSIC
    )
    ToolType.BRAINSTORM -> Triple(
        "Brainstorm 6 creative, practical, standout ideas for '$opt1' using this theme/context:\n\n$input\n\nInclude difficulty, materials/tools needed, and a wow-factor tip for each.",
        "Ideas ($opt1): ${input.take(50)}",
        if (opt1.contains("Robot", ignoreCase = true)) AraiMode.ROBOTICS else if (opt1.contains("Art", ignoreCase = true)) AraiMode.ART else AraiMode.APP_BUILDER
    )
    ToolType.SOLVER -> Triple(
        "Solve the following problem using the '$opt1' style. Clearly verify the final answer at the end:\n\n$input",
        "Solve: ${input.take(50)}",
        AraiMode.STUDY
    )
    ToolType.STORY -> Triple(
        "Write an engaging $opt2 $opt1 story inspired by this premise. Give it a memorable title:\n\n$input",
        "$opt1 Story: ${input.take(50)}",
        AraiMode.ART
    )
    ToolType.QUIZ_MAKER -> Triple(input, "Quiz: $input", AraiMode.STUDY)
}
