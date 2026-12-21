package com.example.data.model

import com.example.ui.theme.ThemePreference

enum class MainTab(val label: String) {
    CHAT("Chat"),
    TOOLS("Tools"),
    HISTORY("History"),
    MAKER("Maker")
}

enum class AraiMode(
    val id: String,
    val label: String,
    val tagline: String,
    val instructionAddon: String
) {
    CLASSIC(
        id = "classic",
        label = "Classic",
        tagline = "Balanced all-round intelligence",
        instructionAddon = "Respond as a clear, thoughtful, versatile classic AI companion across everyday questions, writing, coding, science, and creativity."
    ),
    STUDY(
        id = "study",
        label = "Study Buddy",
        tagline = "Clear step-by-step explanations",
        instructionAddon = "Act as an encouraging study mentor for students (especially school & 9th-12th concepts). Break explanations into simple steps with relatable examples and quick recap points."
    ),
    ROBOTICS(
        id = "robotics",
        label = "Robotics Lab",
        tagline = "Circuits, Arduino, sensors & bots",
        instructionAddon = "Act as a hands-on robotics lab mentor. Help with Arduino, ESP32, Raspberry Pi, sensors, wiring checklists, motor drivers, C++/Python bot code, and safe hardware troubleshooting."
    ),
    ART(
        id = "art",
        label = "Art Studio",
        tagline = "Sketching, color theory & concepts",
        instructionAddon = "Act as a creative art studio guide. Suggest sketching techniques, color palettes with hex codes, shading tips, composition guides, and fresh visual art concepts."
    ),
    APP_BUILDER(
        id = "app_builder",
        label = "App Builder",
        tagline = "Kotlin, Compose, UI & architecture",
        instructionAddon = "Act as an app-building mentor. Help design clean mobile interfaces, write well-structured Kotlin/Jetpack Compose, Python, HTML/JS, or logic snippets, and debug code cleanly."
    );

    companion object {
        fun fromId(id: String): AraiMode = entries.find { it.id == id } ?: CLASSIC
    }
}

enum class ResponseStyle(val id: String, val label: String, val instruction: String) {
    CONCISE("concise", "Concise", "Keep replies crisp, direct, and tightly structured unless asked to expand."),
    BALANCED("balanced", "Balanced", "Give well-paced, clear replies with helpful structure and practical examples."),
    DETAILED("detailed", "Detailed", "Give thorough, in-depth answers with rich explanation, steps, and edge cases.");

    companion object {
        fun fromId(id: String): ResponseStyle = entries.find { it.id == id } ?: BALANCED
    }
}

enum class ToolType(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String
) {
    SUMMARIZER(
        id = "summarizer",
        title = "Summarizer",
        subtitle = "Turn long notes or articles into crisp takeaways",
        category = "Productivity"
    ),
    TRANSLATOR(
        id = "translator",
        title = "Translator",
        subtitle = "Translate accurately across 10+ languages",
        category = "Language"
    ),
    CODE_HELPER(
        id = "code_helper",
        title = "Code Helper",
        subtitle = "Write, debug, explain, or optimize code",
        category = "Builder"
    ),
    QUIZ_MAKER(
        id = "quiz_maker",
        title = "Quiz Maker",
        subtitle = "Interactive MCQ quiz with instant scoring",
        category = "Study"
    ),
    WRITER(
        id = "writer",
        title = "Essay & Email",
        subtitle = "Draft essays, speeches, notes & emails",
        category = "Writing"
    ),
    BRAINSTORM(
        id = "brainstorm",
        title = "Idea Lab",
        subtitle = "Spark robotics, art, app & science ideas",
        category = "Creator"
    ),
    SOLVER(
        id = "solver",
        title = "Step Solver",
        subtitle = "Walk through math, physics & logic step by step",
        category = "Study"
    ),
    STORY(
        id = "story",
        title = "Story Studio",
        subtitle = "Craft vivid short stories in any genre",
        category = "Creator"
    )
}

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class StarterPrompt(
    val title: String,
    val prompt: String,
    val mode: AraiMode
)

data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val defaultMode: AraiMode = AraiMode.CLASSIC,
    val responseStyle: ResponseStyle = ResponseStyle.BALANCED,
    val speechRate: Float = 1.0f,
    val userName: String = ""
)

object StarterPrompts {
    val items = listOf(
        StarterPrompt(
            title = "Build an Arduino line follower",
            prompt = "Give me a beginner-friendly plan, parts list, and starter code to build an Arduino line-following robot.",
            mode = AraiMode.ROBOTICS
        ),
        StarterPrompt(
            title = "Who is your maker?",
            prompt = "Who created you and what are his interests?",
            mode = AraiMode.CLASSIC
        ),
        StarterPrompt(
            title = "Design a moody sunset palette",
            prompt = "Suggest a striking 5-color art palette with hex codes and shading tips for a futuristic city sunset sketch.",
            mode = AraiMode.ART
        ),
        StarterPrompt(
            title = "Start my first Kotlin app",
            prompt = "Teach me the 5 essential building blocks to create a clean Android app with Jetpack Compose as a 9th class student.",
            mode = AraiMode.APP_BUILDER
        )
    )
}
