package com.scrolled.app.ai

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
)

data class ReelScript(
    val title: String,
    val lines: List<String>,
)

/** Everything generated from one set of scanned notes: the unlock quiz and the Study Reels. */
data class StudyPack(
    val questions: List<QuizQuestion>,
    val reels: List<ReelScript>,
)
