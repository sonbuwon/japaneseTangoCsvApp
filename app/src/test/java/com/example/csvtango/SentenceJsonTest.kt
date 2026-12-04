package com.example.csvtango

import com.example.csvtango.data.Sentence
import com.example.csvtango.data.SentenceJson
import com.example.csvtango.data.SentenceSession
import com.example.csvtango.data.Term
import com.example.csvtango.data.unspaced
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SentenceJsonTest {

    @Test
    fun `세트 이름과 문장, 단어, 문법을 읽는다`() {
        val parsed = SentenceJson.read(
            """
            {
              "set": "N3 문장 01",
              "sentences": [
                {
                  "no": 1,
                  "japanese": "私 は 学校 に 行きます。",
                  "hiragana": "わたし は がっこう に いきます。",
                  "korean": "저는 학교에 갑니다.",
                  "words": [
                    { "japanese": "学校", "hiragana": "がっこう", "korean": "학교" },
                    { "japanese": "行く", "hiragana": "いく", "korean": "가다", "surface": "行きます" }
                  ],
                  "grammar": [
                    { "japanese": "〜に", "hiragana": "〜に", "korean": "~에" }
                  ]
                }
              ]
            }
            """.trimIndent().toByteArray(),
        )

        assertEquals("N3 문장 01", parsed.setName)
        assertEquals(
            listOf(
                Sentence(
                    japanese = "私 は 学校 に 行きます。",
                    hiragana = "わたし は がっこう に いきます。",
                    korean = "저는 학교에 갑니다.",
                    words = listOf(Term("学校", "がっこう", "학교"), Term("行く", "いく", "가다")),
                    grammar = listOf(Term("〜に", "〜に", "~에")),
                ),
            ),
            parsed.sentences,
        )
    }

    @Test
    fun `문장 배열만 있는 파일은 세트 이름이 없다`() {
        val parsed = SentenceJson.parse("""[{ "japanese": "こんにちは。" }]""")

        assertNull(parsed.setName)
        assertEquals(listOf(Sentence("こんにちは。")), parsed.sentences)
    }

    @Test
    fun `BOM 이 붙어 있어도 읽고, 일본어 문장이 없는 항목은 버린다`() {
        val parsed = SentenceJson.parse(
            "\uFEFF" + """{ "sentences": [{ "korean": "뜻만" }, { "japanese": " 水 ", "hiragana": null }, 3] }""",
        )

        assertEquals(listOf(Sentence("水")), parsed.sentences)
    }

    @Test(expected = JSONException::class)
    fun `sentences 배열이 없으면 오류`() {
        SentenceJson.parse("""{ "set": "이름만" }""")
    }

    @Test(expected = JSONException::class)
    fun `JSON 이 아니면 오류`() {
        SentenceJson.parse("일본어,히라가나,한국어")
    }

    @Test
    fun `저장한 JSON 을 다시 읽으면 같은 문장이 나온다`() {
        val sentences = listOf(
            Sentence("雨 が 降る。", "あめ が ふる。", "비가 온다.", listOf(Term("雨", "あめ", "비")), emptyList()),
            Sentence("はい。"),
        )

        assertEquals(sentences, SentenceJson.sentences(SentenceJson.toJson(sentences)))
    }

    @Test
    fun `반각, 전각 공백을 뺀다`() {
        assertEquals("私は学校に行きます。", unspaced("私 は　学校  に 行きます。"))
    }

    @Test
    fun `섞인 순서에서도 원래 위치를 안다`() {
        val sentences = listOf(Sentence("一"), Sentence("二"), Sentence("三"))
        val session = SentenceSession("id", "제목", sentences, order = listOf(2, 0, 1), index = 0, shuffled = true)

        assertEquals(2, session.originalIndex)
        assertEquals(Sentence("三"), session.current)
        assertEquals(3, session.size)
    }

    @Test
    fun `북마크는 저장했다가 그대로 읽어 온다`() {
        val sentences = listOf(
            Sentence("山 に 行く。", bookmarked = true),
            Sentence("海 を 見る。"),
        )
        val restored = SentenceJson.sentences(SentenceJson.toJson(sentences))
        assertEquals(sentences, restored)
    }
}
