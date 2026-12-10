package com.hfcypm.reader.core.model

/** One dictionary entry from the bundled ECDICT-derived word database. */
data class WordEntry(
    val word: String,
    val phonetic: String = "",
    val translation: String = "",
    val definition: String = "",
    val tags: String = "",
    val collins: Int = 0,
    val frq: Int = 0,
    val exchange: String = "",
)

/** Exam-bucket tags used by ECDICT, mapped to readable labels. */
object ExamTags {
    val labels: Map<String, String> = mapOf(
        "zk" to "中考",
        "gk" to "高考",
        "ky" to "考研",
        "cet4" to "CET-4",
        "cet6" to "CET-6",
        "toefl" to "TOEFL",
        "ielts" to "IELTS",
        "gre" to "GRE",
        "oxford" to "牛津",
        "collins" to "柯林斯",
    )

    fun labelsOf(tags: String): List<String> = tags
        .split('/', ' ', ',')
        .filter { it.isNotBlank() }
        .map { labels[it.lowercase()] ?: it.uppercase() }
}

/** The learner's self-declared vocabulary level; drives graded highlighting. */
enum class VocabularyLevel {
    BEGINNER,
    HIGH_SCHOOL,
    CET4,
    CET6,
    IELTS_TOEFL,
    GRE,
}

/** Review grades for the SM-2 flashcard flow. */
enum class ReviewGrade(val quality: Int) {
    AGAIN(1),
    HARD(3),
    GOOD(4),
    EASY(5),
}

/** A saved word with its original sentence context plus SM-2 review state. */
data class UserWord(
    val word: String,
    val sentence: String = "",
    val bookTitle: String = "",
    val addedAt: Long = 0L,
    val repetitions: Int = 0,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val dueAt: Long = 0L,
)
