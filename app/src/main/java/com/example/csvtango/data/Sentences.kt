package com.example.csvtango.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 문장을 이루는 단어·문법 항목 하나. */
data class Term(
    val japanese: String,
    val hiragana: String = "",
    val korean: String = "",
)

/**
 * 문장 하나. [japanese]·[hiragana] 는 띄어쓰기(分かち書き)가 들어 있는 원문 그대로 두고,
 * 화면에 보여 줄 때 [unspaced] 로 공백을 뺀다.
 */
data class Sentence(
    val japanese: String,
    val hiragana: String = "",
    val korean: String = "",
    val words: List<Term> = emptyList(),
    val grammar: List<Term> = emptyList(),
    val bookmarked: Boolean = false,
)

/** 문장이 원래 들어 있는 세트와 그 안의 위치. 북마크 모음처럼 여러 세트를 섞어 볼 때 원본을 찾아간다. */
data class SentenceRef(val setId: String, val index: Int)

/** JSON 파일 한 개에서 만들어진 문장 묶음. */
data class SentenceSet(
    val id: String,
    val name: String,
    val sentences: List<Sentence>,
    val createdAt: Long,
)

/**
 * 문장 암기 화면에서 보고 있는 세트와 현재 위치.
 *
 * [order] 는 보여 주는 순서대로 늘어놓은 [sentences] 의 위치. 섞지 않았으면 0, 1, 2…
 * [refs] 는 [sentences] 각각의 원본 위치. 세트 하나를 열었으면 그 세트의 0, 1, 2…
 */
data class SentenceSession(
    val setId: String,
    val title: String,
    val sentences: List<Sentence>,
    val refs: List<SentenceRef> = sentences.indices.map { SentenceRef(setId, it) },
    val order: List<Int> = sentences.indices.toList(),
    val index: Int = 0,
    val shuffled: Boolean = false,
) {
    val size: Int get() = order.size

    /** 지금 보고 있는 문장의 원래(섞기 전) 위치. 마지막 위치를 기억하는 데 쓴다. */
    val originalIndex: Int get() = order[index]

    val current: Sentence get() = sentences[originalIndex]

    val currentRef: SentenceRef get() = refs[originalIndex]
}

private val SPACES = Regex("[ \u3000]+")

/** 반각·전각 공백을 뺀 문자열. 띄어쓰기된 원문을 자연스러운 일본어 문장으로 보여 줄 때 쓴다. */
fun unspaced(text: String): String = text.replace(SPACES, "")

/** JSON 파일에서 읽어 낸 내용. [setName] 은 파일에 `set` 이 있을 때만. */
data class ParsedSentences(val setName: String?, val sentences: List<Sentence>)

/**
 * 문장 JSON ↔ [Sentence].
 *
 * 파일 형식(웹 버전과 같다):
 * `{ "set": "세트명", "sentences": [{ "japanese", "hiragana", "korean", "words": [...], "grammar": [...] }] }`
 * 또는 문장 배열만. 단어·문법 항목은 `{ "japanese", "hiragana", "korean" }`.
 */
object SentenceJson {

    /** 파일 바이트 → 문장. JSON 이 아니거나 `sentences` 배열이 없으면 [JSONException]. */
    fun read(bytes: ByteArray): ParsedSentences = parse(CsvParser.decode(bytes))

    fun parse(text: String): ParsedSentences {
        val body = text.removePrefix("\uFEFF").trim()
        if (body.startsWith("[")) return ParsedSentences(null, sentences(JSONArray(body)))

        val root = JSONObject(body)
        val array = root.optJSONArray("sentences") ?: throw JSONException("\"sentences\" 배열을 찾지 못했습니다")
        return ParsedSentences(root.text("set").ifEmpty { null }, sentences(array))
    }

    /** 일본어 문장이 없는 항목은 버린다. */
    fun sentences(array: JSONArray): List<Sentence> =
        (0 until array.length()).mapNotNull { array.optJSONObject(it)?.toSentence() }

    fun toJson(sentences: List<Sentence>): JSONArray = JSONArray().apply {
        sentences.forEach { s ->
            put(
                JSONObject().apply {
                    put("japanese", s.japanese)
                    put("hiragana", s.hiragana)
                    put("korean", s.korean)
                    put("words", termsToJson(s.words))
                    put("grammar", termsToJson(s.grammar))
                    if (s.bookmarked) put("bookmarked", true)
                },
            )
        }
    }

    private fun termsToJson(terms: List<Term>) = JSONArray().apply {
        terms.forEach { t ->
            put(
                JSONObject().apply {
                    put("japanese", t.japanese)
                    put("hiragana", t.hiragana)
                    put("korean", t.korean)
                },
            )
        }
    }

    private fun JSONObject.toSentence(): Sentence? {
        val japanese = text("japanese")
        if (japanese.isEmpty()) return null
        return Sentence(
            japanese = japanese,
            hiragana = text("hiragana"),
            korean = text("korean"),
            words = terms("words"),
            grammar = terms("grammar"),
            bookmarked = optBoolean("bookmarked"),
        )
    }

    private fun JSONObject.terms(key: String): List<Term> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            val japanese = item.text("japanese")
            if (japanese.isEmpty()) null else Term(japanese, item.text("hiragana"), item.text("korean"))
        }
    }

    /** 문자열 값. 없거나 null 이면 빈 문자열. (optString 은 JSON null 을 "null" 로 돌려준다) */
    private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key).trim()
}
