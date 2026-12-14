package com.example.csvtango

import com.example.csvtango.data.Card
import com.example.csvtango.data.DEFAULT_SINGLE_WORD_TOPIC
import com.example.csvtango.data.LEGACY_SINGLE_WORDS_ID
import com.example.csvtango.data.Topic
import com.example.csvtango.data.migrateSingleWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SingleWordMigrationTest {

    private val card = Card(jp = "学校", kana = "がっこう", ko = "학교", bookmarked = true)

    private val csvTopic = Topic(id = "csv", title = "N5", cards = listOf(card), createdAt = 1L)

    private val legacy = Topic(id = LEGACY_SINGLE_WORDS_ID, title = "개별 단어", cards = listOf(card), createdAt = 2L)

    @Test
    fun legacySingleWordsBecomeDefaultTopic() {
        val migrated = migrateSingleWords(listOf(csvTopic, legacy))

        assertEquals(csvTopic, migrated[0])
        val single = migrated[1]
        assertTrue(single.singleWord)
        assertEquals(DEFAULT_SINGLE_WORD_TOPIC, single.title)
        // id 와 단어(북마크 포함)는 그대로 남아 마지막 위치·시험 기록이 이어진다.
        assertEquals(LEGACY_SINGLE_WORDS_ID, single.id)
        assertEquals(listOf(card), single.cards)
        assertFalse(migrated[0].singleWord)
    }

    @Test
    fun migrationRunsOnlyOnce() {
        val once = migrateSingleWords(listOf(csvTopic, legacy))
        val renamed = once.map { if (it.singleWord) it.copy(title = "음식") else it }

        assertSame(renamed, migrateSingleWords(renamed))
    }

    @Test
    fun nothingToMigrateKeepsList() {
        val topics = listOf(csvTopic)
        assertSame(topics, migrateSingleWords(topics))
    }
}
