package com.example.model

enum class StudyTopic(
    val label: String,
    val subtitle: String,
    val starterPrompt: String
) {
    MATH(
        label = "Math",
        subtitle = "Step-by-step proofs & equations",
        starterPrompt = "Walk me through solving quadratic equations using completing the square with an example."
    ),
    SCIENCE(
        label = "Science",
        subtitle = "Physics, chemistry & biology",
        starterPrompt = "Explain the stages of cellular respiration and how ATP is produced."
    ),
    HISTORY(
        label = "History",
        subtitle = "Timelines, context & analysis",
        starterPrompt = "Summarize the key causes and turning points of the Industrial Revolution."
    ),
    SUMMARIES(
        label = "Summaries",
        subtitle = "Distill notes & readings fast",
        starterPrompt = "Create a concise study cheat-sheet template for reviewing a dense textbook chapter."
    )
}

enum class StudyHubView {
    CHAT,
    FORMULA_VAULT
}

enum class FormulaSubject(val label: String, val shortLabel: String) {
    MATH("Mathematics", "Math"),
    PHYSICS("Physics", "Physics"),
    CHEMISTRY("Chemistry", "Chemistry"),
    BIOLOGY("Biology", "Biology")
}

data class StudyFormula(
    val id: String,
    val subject: FormulaSubject,
    val chapter: String,
    val title: String,
    val expression: String,
    val notes: String = "",
    val isCustomSaved: Boolean = false
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val topicLabel: String? = null,
    val imagePath: String? = null,
    val isImageGeneration: Boolean = false,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

data class StudyChatSession(
    val id: String,
    val title: String = "New Study Chat",
    val topic: StudyTopic? = null,
    val messages: List<ChatMessage> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class AppScreen {
    STUDY_HUB,
    VAULT_GATE,
    VAULT_SPACE,
    YOUTUBE_ONLY
}

enum class VaultTab(val label: String) {
    STUDY_WEB("Study Web"),
    WHATSAPP("WhatsApp"),
    LINKS("Links"),
    MEDIA_NOTES("Media")
}

enum class MediaSubTab(val label: String) {
    PHOTOS("Photos"),
    NOTES("Notes")
}

data class VaultLink(
    val id: String,
    val title: String,
    val url: String,
    val subtitle: String = "",
    val isPinnedDefault: Boolean = false
)

data class VaultPhoto(
    val id: String,
    val fileName: String,
    val filePath: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val createdAt: Long
)

data class VaultNote(
    val id: String,
    val title: String,
    val content: String,
    val updatedAt: Long
)

data class VaultConfig(
    val registered: Boolean = false,
    val username: String = "",
    val secretCode: String = DEFAULT_SECRET_CODE,
    val youtubeCode: String = DEFAULT_YOUTUBE_CODE,
    val studyWebUrl: String = DEFAULT_STUDY_WEB_URL
) {
    companion object {
        const val DEFAULT_SECRET_CODE = "#STUDY#2026"
        const val DEFAULT_YOUTUBE_CODE = "#YT#2026"
        const val DEFAULT_STUDY_WEB_URL = "https://study-web.ai.studio"
        const val DEFAULT_WHATSAPP_WEB_URL = "https://web.whatsapp.com"
        const val DEFAULT_YOUTUBE_URL = "https://m.youtube.com"
    }
}
