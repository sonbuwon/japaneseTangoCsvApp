package com.example.csvtango.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * 진행 중인 단어 시험을 기기에 저장해 둔다.
 * 시험 도중 앱을 나가도 다음에 켰을 때 이어서 볼 수 있게 한다.
 */
class QuizStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): SavedQuiz? = prefs.getString(KEY_QUIZ, null)?.let(QuizJson::read)

    fun save(saved: SavedQuiz) {
        prefs.edit { putString(KEY_QUIZ, QuizJson.write(saved)) }
    }

    fun clear() {
        prefs.edit { remove(KEY_QUIZ) }
    }

    private companion object {
        const val PREFS = "jp-quiz-v1"
        const val KEY_QUIZ = "inProgress"
    }
}

/** 저장해 둔 시험과, 그것이 종합 시험인지. (그만둘 때 돌아갈 화면을 정한다) */
data class SavedQuiz(
    val session: QuizSession,
    val combined: Boolean,
)

/** [SavedQuiz] 를 JSON 문자열로 바꾸고 되돌린다. */
object QuizJson {

    fun write(saved: SavedQuiz): String {
        val session = saved.session
        // 결과·채점 대기 중인 답은 문제 번호로만 가리켜 카드를 두 번 적지 않는다.
        return JSONObject().apply {
            put("title", session.title)
            put("combined", saved.combined)
            put("questions", JSONArray().apply { session.questions.forEach { put(it.card.toJson()) } })
            put(
                "results",
                JSONArray().apply {
                    session.results.forEachIndexed { i, r -> put(r.toJson(i)) }
                },
            )
            session.pending?.let { put("pending", it.toJson(session.results.size)) }
        }.toString()
    }

    /** 읽을 수 없거나 이미 끝난 시험이면 null. */
    fun read(raw: String): SavedQuiz? = try {
        val json = JSONObject(raw)
        val questionsJson = json.getJSONArray("questions")
        val questions = (0 until questionsJson.length()).map { QuizQuestion(questionsJson.getJSONObject(it).toStudyCard()) }
        val resultsJson = json.optJSONArray("results") ?: JSONArray()
        val results = (0 until resultsJson.length()).map { resultsJson.getJSONObject(it).toResult(questions) }
        val pending = json.optJSONObject("pending")?.toResult(questions)
        val session = QuizSession(json.optString("title"), questions, results, pending)
        if (questions.isEmpty() || session.finished) null
        else SavedQuiz(session, json.optBoolean("combined"))
    } catch (e: JSONException) {
        null
    } catch (e: IndexOutOfBoundsException) {
        null
    }

    private fun QuizResult.toJson(index: Int) = JSONObject().apply {
        put("q", index)
        put("input", input)
        put("correct", correct)
    }

    private fun JSONObject.toResult(questions: List<QuizQuestion>) = QuizResult(
        question = questions[getInt("q")],
        input = optString("input"),
        correct = optBoolean("correct"),
    )

    private fun StudyCard.toJson() = JSONObject().apply {
        put("topicId", topicId)
        put("index", index)
        put("jp", card.jp)
        put("kana", card.kana)
        put("ko", card.ko)
        put("exJp", card.exJp)
        put("exKana", card.exKana)
        put("exKo", card.exKo)
    }

    private fun JSONObject.toStudyCard() = StudyCard(
        card = Card(
            jp = optString("jp"),
            kana = optString("kana"),
            ko = optString("ko"),
            exJp = optString("exJp"),
            exKana = optString("exKana"),
            exKo = optString("exKo"),
        ),
        topicId = optString("topicId"),
        index = optInt("index"),
    )
}
