package mk.display.app.ui.quiz

import mk.display.app.R

/*
 * The question options are the server's ids and the site's Macedonian labels,
 * copied from src/lib/recommend.js. They are declared here rather than fetched
 * because /api/quiz-options returns only brands and budgets — the other five
 * questions are fixed in the recommender itself.
 *
 * If a new option is added there, it has to be added here too. The ids are
 * what the scoring reads, so they must match exactly.
 */

data class Choice(val id: String, val label: String)

val DISTANCE_CHOICES = listOf(
    Choice("do-2", "До 2 метри"),
    Choice("2-2.5", "2 – 2,5 метри"),
    Choice("2.5-3", "2,5 – 3 метри"),
    Choice("3-3.5", "3 – 3,5 метри"),
    Choice("nad-3.5", "Над 3,5 метри"),
)

val LIGHT_CHOICES = listOf(
    Choice("svetla", "Многу прозорци и директно сонце"),
    Choice("umerena", "Умерена светлина"),
    Choice("temna", "Темна соба или можам да ја затемнам"),
)

val USE_CHOICES = listOf(
    Choice("filmovi", "Филмови и серии навечер"),
    Choice("sport", "Спорт и дневна програма"),
    Choice("gejming", "Гејминг"),
    Choice("meshano", "Мешано"),
)

val PRIORITY_CHOICES = listOf(
    Choice("slika", "Квалитет на слика"),
    Choice("golemina", "Голем екран"),
    Choice("gejming", "Гејминг можности"),
    Choice("smart", "Smart функции и апликации"),
)

val SIZE_CHOICES = listOf(32, 43, 50, 55, 65, 75, 85, 98, 100)

/** The order the questions are asked in. */
enum class QuizStep(val titleRes: Int) {
    DISTANCE(R.string.quiz_q_distance),
    SIZE(R.string.quiz_q_size),
    LIGHT(R.string.quiz_q_light),
    USE(R.string.quiz_q_use),
    PRIORITY(R.string.quiz_q_priority),
    GAMING(R.string.quiz_q_gaming),
    BUDGET(R.string.quiz_q_budget),
    BRANDS(R.string.quiz_q_brands),
}
