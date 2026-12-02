package com.scrolled.app.ai

import kotlin.random.Random

/**
 * Builds a 3-question micro-quiz and Study Reels entirely on-device, without any API key.
 * Questions are fill-in-the-blank items made from the most informative sentences in the notes,
 * with distractors drawn from other key terms in the same notes.
 */
object OfflineGenerator {

    private val stopWords = setOf(
        "about", "above", "after", "again", "against", "also", "although", "among", "because",
        "been", "before", "being", "below", "between", "both", "called", "cannot", "could",
        "does", "doing", "down", "during", "each", "either", "every", "from", "further", "have",
        "having", "here", "into", "itself", "just", "known", "like", "made", "make", "many",
        "more", "most", "much", "must", "only", "other", "over", "same", "should", "since",
        "some", "such", "than", "that", "their", "them", "then", "there", "these", "they",
        "this", "those", "through", "under", "until", "upon", "used", "uses", "using", "very",
        "were", "what", "when", "where", "which", "while", "will", "with", "within", "without",
        "would", "your", "yours", "into", "onto", "page", "notes", "example", "following",
    )

    private val fallbackDistractors = listOf(
        "structure", "function", "energy", "process", "system", "pressure", "velocity",
        "network", "variable", "protocol", "reaction", "element", "equation", "frequency",
    )

    fun generate(raw: String, random: Random = Random(System.nanoTime())): StudyPack {
        val sentences = splitSentences(raw)
        val allWords = Regex("[A-Za-z][A-Za-z\\-]{3,}").findAll(raw).map { it.value }.toList()
        val keywords = allWords.filter { it.lowercase() !in stopWords }
        val freq = keywords.groupingBy { it.lowercase() }.eachCount()
        val pool = keywords.distinctBy { it.lowercase() }

        val scored = sentences
            .map { s -> s to scoreSentence(s, freq) }
            .sortedByDescending { it.second }
            .map { it.first }

        val usedAnswers = mutableSetOf<String>()
        val questions = mutableListOf<QuizQuestion>()
        for (sentence in scored) {
            if (questions.size == 3) break
            val q = clozeFrom(sentence, freq, pool, usedAnswers, random) ?: continue
            questions += q
        }
        // Not enough usable sentences: fall back to "which term appears in your notes" items.
        while (questions.size < 3) {
            questions += recognitionQuestion(pool, usedAnswers, random, raw)
        }

        return StudyPack(questions = questions, reels = buildReels(sentences, freq))
    }

    private fun splitSentences(raw: String): List<String> {
        val parts = raw.split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.replace(Regex("\\s+"), " ").trim().trimStart('-', '•', '*', ' ') }
            .filter { s -> s.length in 25..280 && s.count { it.isLetter() } >= 18 }
        if (parts.size >= 3) return parts
        // Notes without punctuation: chunk into ~14-word pieces.
        val words = raw.replace(Regex("\\s+"), " ").trim().split(" ")
        return (parts + words.chunked(14).map { it.joinToString(" ") })
            .filter { it.length >= 25 }
            .distinct()
    }

    private fun scoreSentence(s: String, freq: Map<String, Int>): Int =
        Regex("[A-Za-z][A-Za-z\\-]{3,}").findAll(s)
            .map { it.value.lowercase() }
            .filter { it !in stopWords }
            .sumOf { (freq[it] ?: 0) + it.length / 3 }

    private fun clozeFrom(
        sentence: String,
        freq: Map<String, Int>,
        pool: List<String>,
        used: MutableSet<String>,
        random: Random,
    ): QuizQuestion? {
        val candidates = Regex("[A-Za-z][A-Za-z\\-]{4,}").findAll(sentence)
            .map { it.value }
            .filter { it.lowercase() !in stopWords && it.lowercase() !in used }
            .toList()
        val answer = candidates.maxByOrNull { (freq[it.lowercase()] ?: 0) * 2 + it.length } ?: return null
        val blanked = sentence.replaceFirst(Regex("\\b${Regex.escape(answer)}\\b"), "_____")
        if (blanked == sentence) return null
        used += answer.lowercase()

        val distractors = pickDistractors(answer, pool, random)
        val options = (distractors + answer).shuffled(random)
        return QuizQuestion(
            question = "Fill in the blank:\n$blanked",
            options = options,
            answerIndex = options.indexOf(answer),
            explanation = "From your notes: \"$sentence\"",
        )
    }

    private fun pickDistractors(answer: String, pool: List<String>, random: Random): List<String> {
        val others = pool.filter { !it.equals(answer, ignoreCase = true) }
            .sortedBy { kotlin.math.abs(it.length - answer.length) + random.nextInt(4) }
            .take(3)
            .toMutableList()
        val fill = fallbackDistractors.shuffled(random).iterator()
        while (others.size < 3 && fill.hasNext()) {
            val f = fill.next()
            if (!f.equals(answer, true) && others.none { it.equals(f, true) }) others += f
        }
        return others.map { matchCase(it, answer) }
    }

    private fun matchCase(word: String, like: String): String =
        if (like.first().isUpperCase()) word.replaceFirstChar { it.uppercase() } else word.lowercase()

    private fun recognitionQuestion(
        pool: List<String>,
        used: MutableSet<String>,
        random: Random,
        raw: String,
    ): QuizQuestion {
        val answer = pool.firstOrNull { it.lowercase() !in used } ?: pool.firstOrNull() ?: "notes"
        used += answer.lowercase()
        val lowerRaw = raw.lowercase()
        val wrong = fallbackDistractors.filter { it !in lowerRaw }.shuffled(random).take(3)
        val options = (wrong + answer).shuffled(random)
        return QuizQuestion(
            question = "Which of these key terms appears in the notes you just studied?",
            options = options,
            answerIndex = options.indexOf(answer),
            explanation = "\"$answer\" is one of the key terms in your notes.",
        )
    }

    private fun buildReels(sentences: List<String>, freq: Map<String, Int>): List<ReelScript> {
        if (sentences.isEmpty()) return emptyList()
        return sentences.take(18).chunked(3).mapIndexed { i, group ->
            val topic = group.flatMap { s ->
                Regex("[A-Za-z][A-Za-z\\-]{4,}").findAll(s).map { it.value }.toList()
            }.filter { it.lowercase() !in stopWords }
                .maxByOrNull { freq[it.lowercase()] ?: 0 }
            ReelScript(
                title = topic?.replaceFirstChar { it.uppercase() } ?: "Key idea ${i + 1}",
                lines = group,
            )
        }
    }
}
