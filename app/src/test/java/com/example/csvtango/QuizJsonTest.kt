package com.example.csvtango

import com.example.csvtango.data.Card
import com.example.csvtango.data.QuizJson
import com.example.csvtango.data.QuizQuestion
import com.example.csvtango.data.QuizResult
import com.example.csvtango.data.QuizSession
import com.example.csvtango.data.SavedQuiz
import com.example.csvtango.data.StudyCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuizJsonTest {

    private val questions = listOf(
        QuizQuestion(StudyCard(Card("学校", "がっこう", "학교", exJp = "学校に行く"), "t1", 0)),
        QuizQuestion(StudyCard(Card("コーヒー", "こーひー", "커피"), "t1", 1)),
        QuizQuestion(StudyCard(Card("山", "やま", "산"), "t2", 4)),
    )

    @Test
    fun `푼 문제와 채점 대기 중인 답까지 그대로 되돌린다`() {
        val session = QuizSession(
            title = "N3 · 일상",
            questions = questions,
            results = listOf(QuizResult(questions[0], "がっこう", true)),
            pending = QuizResult(questions[1], "こひ", false),
        )

        val restored = QuizJson.read(QuizJson.write(SavedQuiz(session, combined = true)))

        assertEquals(SavedQuiz(session, combined = true), restored)
        assertEquals(1, restored!!.session.index)
    }

    @Test
    fun `이미 끝난 시험은 이어 볼 것이 없다`() {
        val session = QuizSession(
            title = "끝",
            questions = questions.take(1),
            results = listOf(QuizResult(questions[0], "がっこう", true)),
        )
        assertNull(QuizJson.read(QuizJson.write(SavedQuiz(session, combined = false))))
    }

    @Test
    fun `깨진 저장은 무시한다`() {
        assertNull(QuizJson.read("{not json"))
        assertNull(QuizJson.read("""{"questions":[{"jp":"山","kana":"やま"}],"results":[{"q":5}]}"""))
    }
}
