package com.example.csvtango.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.csvtango.data.BookmarkMilestone
import com.example.csvtango.data.Card
import com.example.csvtango.data.Folder
import com.example.csvtango.data.QuizQuestion
import com.example.csvtango.data.QuizResult
import com.example.csvtango.data.QuizSession
import com.example.csvtango.data.QuizStore
import com.example.csvtango.data.SavedQuiz
import com.example.csvtango.data.Sentence
import com.example.csvtango.data.SentenceRef
import com.example.csvtango.data.SentenceSession
import com.example.csvtango.data.SentenceSet
import com.example.csvtango.data.SentenceStore
import com.example.csvtango.data.StudyCard
import com.example.csvtango.data.StudySession
import com.example.csvtango.data.Topic
import com.example.csvtango.data.TopicStore
import com.example.csvtango.data.isBookmarkMilestone
import com.example.csvtango.data.moveAmong
import kotlin.random.Random

enum class Screen {
    /** 첫 화면. [암기]/[시험] 선택 */
    HOME,

    /** 암기: 폴더·주제 목록. 폴더를 열면 같은 화면에 그 폴더의 주제를 보여 준다 */
    MEMORIZE,

    /** 암기 북마크: [전체 북마크]와 북마크가 있는 주제별 목록. 하나를 고르면 카드 학습으로 간다 */
    BOOKMARKS,
    UPLOAD,
    STUDY,

    /** 시험: [주제 시험] 선택 */
    QUIZ_MENU,

    /** 주제 시험: 목록(주제·북마크) 하나 이상과 옵션 선택. 폴더는 접고 펼 수 있다 */
    QUIZ_SETUP,

    /** 시험: 고른 목록을 하나씩 차례로 보여 주며 목록마다 출제 범위를 정한다 */
    QUIZ_RANGE,

    QUIZ,

    /** 개별 단어 암기: 개별 단어 주제 목록. [+ 주제]로 주제를 만들고, 누르면 그 주제의 단어 목록으로 간다 */
    SINGLE_WORDS,

    /** 개별 단어 주제 하나의 단어 목록. 누르면 카드 학습으로 간다 */
    SINGLE_WORD_TOPIC,

    /** 개별 단어 추가: 열어 둔 주제에 일본어·히라가나·한국어 뜻을 적어 넣는다 */
    SINGLE_WORD_ADD,

    /** 단어 수정: 개별 단어 추가 화면과 같고, 고칠 단어의 내용이 채워져 있다. CSV 단어는 예문 칸도 나온다 */
    WORD_EDIT,

    /** 문장 암기: 문장 세트 목록 */
    SENTENCES,
    SENTENCE_UPLOAD,

    /** 문장 암기: 한 화면에 한 문장. 누르면 풀이(히라가나·뜻·단어·문법)가 펼쳐진다 */
    SENTENCE_STUDY,
}

const val BOOKMARK_TITLE = "★ 북마크"

const val SENTENCE_BOOKMARK_TITLE = "★ 문장 북마크"

/** 문장 북마크 모음의 id. 세트 id 와 겹치지 않는다. 마지막으로 보던 위치를 이 키로 기억한다. */
const val SENTENCE_BOOKMARKS = "__sentence_bookmarks__"

/** 시험 목록으로 북마크를 골랐을 때의 id. 주제 id 와 겹치지 않는다. */
const val BOOKMARK_SOURCE = "__bookmarks__"

/**
 * 주제 시험 화면에서 개별 단어 주제들을 한데 묶어 보여 주는 가상 폴더의 id. 폴더 id 와 겹치지 않는다.
 * 개별 단어 주제는 다른 주제처럼 저장해 카드 학습·북마크·시험을 그대로 쓰지만, 암기 화면의 주제 목록에는 보이지 않는다.
 */
const val SINGLE_WORDS_FOLDER = "__single_words_folder__"

const val SINGLE_WORDS_TITLE = "개별 단어"

/** 주제 시험 화면에서 폴더 밖 주제 묶음을 접고 펼 때 쓰는 키. 폴더 id 와 겹치지 않는다. */
const val NO_FOLDER = "__no_folder__"

class TangoViewModel(app: Application) : AndroidViewModel(app) {

    private val store = TopicStore(app)

    var topics by mutableStateOf(store.load())
        private set

    var folders by mutableStateOf(store.loadFolders())
        private set

    var screen by mutableStateOf(Screen.HOME)
        private set

    /** 암기 화면에서 열어 둔 폴더의 id. null 이면 맨 위(폴더 밖)를 보고 있다. */
    var openFolderId by mutableStateOf<String?>(null)
        private set

    private var sessionState by mutableStateOf<StudySession?>(null)

    /** 지금 학습 중인 목록을 가리키는 키(주제 id·북마크). 마지막으로 보던 카드를 이 키로 기억한다. */
    private var studyKey: String? = null

    /** 학습 중인 카드 묶음. 바뀔 때마다 보고 있는 카드를 기억해 두어, 다음에 열면 그 카드부터 보여 준다. */
    var session: StudySession?
        get() = sessionState
        private set(value) {
            val previous = sessionState?.current
            sessionState = value
            val key = studyKey ?: return
            val card = value?.current ?: return
            if (previous?.topicId != card.topicId || previous.index != card.index) {
                store.savePosition(key, card.topicId, card.index)
            }
        }

    /** 카드가 뒤집혀 있는지. */
    var flipped by mutableStateOf(false)
        private set

    /** 암기 목록의 편집 모드(순서 변경·제목 변경·삭제·폴더 이동). */
    var editing by mutableStateOf(false)

    val bookmarkCount: Int
        get() = topics.sumOf { topic -> topic.cards.count { it.bookmarked } }

    val wordCount: Int
        get() = topics.sumOf { it.cards.size }

    /* ---------------- 화면 전환 ---------------- */

    fun goHome() {
        session = null
        quiz = null
        quizFromStudy = false
        editing = false
        openFolderId = null
        sentenceSession = null
        screen = Screen.HOME
    }

    fun goMemorize() {
        session = null
        studyFromSingleWords = false
        screen = Screen.MEMORIZE
    }

    /** 암기 북마크 목록(전체·주제별). */
    fun goBookmarks() {
        session = null
        editing = false
        screen = Screen.BOOKMARKS
    }

    fun goUpload() {
        editing = false
        screen = Screen.UPLOAD
    }

    fun goQuizMenu() {
        quiz = null
        screen = Screen.QUIZ_MENU
    }

    /** 시험 메뉴에서 [주제 시험]으로 들어온다. 고른 목록 없이, 폴더는 모두 접힌 채로 시작한다. */
    fun startQuizSetup() {
        quizSources = emptySet()
        quizBookmarkTopics = emptySet()
        quizExpandedFolders = emptySet()
        goQuizSetup()
    }

    fun goQuizSetup() {
        quiz = null
        // 북마크가 사라진 주제는 북마크 주제 선택에서 뺀다.
        quizBookmarkTopics = quizBookmarkTopics intersect bookmarkedTopics.map { it.first.id }.toSet()
        // 지워진 주제, 비어 버린 북마크는 선택에서 뺀다.
        val ids = topics.map { it.id }.toSet() + (if (bookmarkCount > 0) setOf(BOOKMARK_SOURCE) else emptySet())
        quizSources = quizSources intersect ids
        screen = Screen.QUIZ_SETUP
    }

    /** 고른 목록 중 [step] 번째의 단어를 보여 주는 범위 지정 화면. 범위가 없거나 맞지 않으면 전체로 둔다. */
    fun goQuizRange(step: Int = 0) {
        val sources = orderedQuizSources
        // 고른 목록이 모두 사라졌으면(주제 삭제·북마크가 모두 해제됨) 목록 선택으로 돌아간다.
        if (sources.isEmpty()) return goQuizSetup()
        val index = step.coerceIn(0, sources.lastIndex)
        val words = quizWords(sources[index])
        quiz = null
        quizRangeStep = index
        val key = quizSourceKey(sources[index])
        val range = quizRanges[key]
        if (words.isNotEmpty() && (range == null || range.last > words.lastIndex)) {
            quizRanges = quizRanges + (key to words.indices)
        }
        screen = Screen.QUIZ_RANGE
    }

    /** 범위 화면의 [다음]. 마지막 목록이면 아무것도 하지 않는다. */
    fun nextQuizRange() {
        if (quizRangeStep < orderedQuizSources.lastIndex) goQuizRange(quizRangeStep + 1)
    }

    /** 뒤로 가기. 화면마다 한 단계 위로 올라간다. */
    fun back() {
        when (screen) {
            Screen.HOME -> Unit
            Screen.MEMORIZE -> if (openFolderId != null) closeFolder() else goHome()
            Screen.BOOKMARKS -> goMemorize()
            Screen.UPLOAD -> goMemorize()
            Screen.STUDY -> when {
                studyFromSingleWords -> goSingleWordTopic()
                studyFromBookmarks -> goBookmarks()
                else -> goMemorize()
            }
            Screen.QUIZ_MENU -> goHome()
            Screen.QUIZ_SETUP -> goQuizMenu()
            Screen.QUIZ_RANGE -> if (quizRangeStep > 0) goQuizRange(quizRangeStep - 1) else goQuizSetup()
            Screen.QUIZ -> leaveQuiz()
            Screen.SINGLE_WORDS -> goHome()
            Screen.SINGLE_WORD_TOPIC -> goSingleWords()
            Screen.SINGLE_WORD_ADD -> goSingleWordTopic()
            Screen.WORD_EDIT -> leaveWordEdit()
            Screen.SENTENCES -> goHome()
            Screen.SENTENCE_UPLOAD -> goSentences()
            Screen.SENTENCE_STUDY -> goSentences()
        }
    }

    /* ---------------- 주제 ---------------- */

    private fun newId(): String = System.currentTimeMillis().toString() + Random.nextInt(0x100000).toString(16)

    fun addTopic(title: String, cards: List<Card>, folderId: String? = null) {
        val topic = Topic(
            id = newId(),
            title = title,
            cards = cards,
            createdAt = System.currentTimeMillis(),
            folderId = folderId?.takeIf { id -> folders.any { it.id == id } },
        )
        update(listOf(topic) + topics)
    }

    /** 주제의 제목·이모티콘·배경색을 바꾼다. [emoji]·[color] 가 null 이면 기본(제목 앞글자·기본 배경)으로 돌린다. */
    fun editTopic(topic: Topic, title: String, emoji: String?, color: Long?) {
        val name = title.trim()
        if (name.isEmpty()) return
        update(topics.map { if (it.id == topic.id) it.copy(title = name, emoji = emoji, color = color) else it })
    }

    fun deleteTopic(topic: Topic) {
        update(topics.filterNot { it.id == topic.id })
        store.clearPosition(topic.id)
        store.clearPosition("$BOOKMARK_SOURCE:${topic.id}")
    }

    /** 모든 주제의 북마크를 해제한다. */
    fun clearBookmarks() {
        update(
            topics.map { topic ->
                topic.copy(cards = topic.cards.map { if (it.bookmarked) it.copy(bookmarked = false) else it })
            },
        )
    }

    /** 같은 폴더(또는 폴더 밖)의 주제들 사이에서 한 칸 위(-1)나 아래(+1)로 옮긴다. */
    fun moveTopic(topic: Topic, delta: Int) {
        val current = topics.find { it.id == topic.id } ?: return
        val folder = folderOf(current)
        val next = topics.moveAmong(current, delta) { it.singleWord == current.singleWord && folderOf(it) == folder }
        if (next !== topics) update(next)
    }

    /** 주제를 다른 폴더로 옮긴다. [folderId] 가 null 이면 폴더 밖으로 꺼낸다. */
    fun moveTopicToFolder(topic: Topic, folderId: String?) {
        if (folderId != null && folders.none { it.id == folderId }) return
        update(topics.map { if (it.id == topic.id) it.copy(folderId = folderId) else it })
    }

    private fun update(next: List<Topic>) {
        topics = next
        store.save(next)
    }

    /* ---------------- 폴더 ---------------- */

    /** 지금 열려 있는 폴더. */
    val openFolder: Folder?
        get() = folders.find { it.id == openFolderId }

    /** 주제가 실제로 들어 있는 폴더의 id. 사라진 폴더를 가리키면 폴더 밖(null)으로 본다. */
    private fun folderOf(topic: Topic): String? =
        topic.folderId?.takeIf { id -> folders.any { it.id == id } }

    /** [folderId] 폴더(null 이면 폴더 밖)에 든 주제들. 목록 순서 그대로. 개별 단어 주제는 넣지 않는다. */
    fun topicsIn(folderId: String?): List<Topic> =
        topics.filter { !it.singleWord && folderOf(it) == folderId }

    /** 단어가 하나라도 있는 개별 단어 주제들. 북마크·시험 목록에서 폴더 밖 주제 뒤에 둔다. */
    private val studyableSingleWordTopics: List<Topic>
        get() = singleWordTopics.filter { it.cards.isNotEmpty() }

    /** 암기 화면에 보이는 주제가 있는지. (개별 단어 주제는 따로 센다) */
    val hasMemorizeTopics: Boolean
        get() = topics.any { !it.singleWord }

    /** 암기 화면에 보이는 순서: 폴더 순서대로 그 안의 주제, 그다음 폴더 밖 주제, 마지막에 개별 단어 주제. */
    val orderedTopics: List<Topic>
        get() = folders.flatMap { topicsIn(it.id) } + topicsIn(null) + studyableSingleWordTopics

    /**
     * [orderedTopics] 를 폴더별로 묶은 것. 폴더 밖 주제는 null 폴더로, 개별 단어 주제는 '개별 단어' 가상 폴더로
     * 묶는다. 빈 폴더는 뺀다.
     */
    val topicGroups: List<Pair<Folder?, List<Topic>>>
        get() = (
            folders.map<Folder, Pair<Folder?, List<Topic>>> { it to topicsIn(it.id) } +
                (null to topicsIn(null)) +
                (Folder(SINGLE_WORDS_FOLDER, SINGLE_WORDS_TITLE, 0L) to studyableSingleWordTopics)
            ).filter { it.second.isNotEmpty() }

    fun enterFolder(folder: Folder) {
        editing = false
        openFolderId = folder.id
    }

    fun closeFolder() {
        editing = false
        openFolderId = null
    }

    fun createFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        updateFolders(folders + Folder(id = newId(), name = trimmed, createdAt = System.currentTimeMillis()))
    }

    fun renameFolder(folder: Folder, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        updateFolders(folders.map { if (it.id == folder.id) it.copy(name = trimmed) else it })
    }

    /** 폴더를 지운다. 안에 있던 주제는 지우지 않고 폴더 밖으로 꺼낸다. */
    fun deleteFolder(folder: Folder) {
        if (topics.any { it.folderId == folder.id }) {
            update(topics.map { if (it.folderId == folder.id) it.copy(folderId = null) else it })
        }
        updateFolders(folders.filterNot { it.id == folder.id })
        if (openFolderId == folder.id) closeFolder()
    }

    /** 폴더 목록에서 한 칸 위(-1)나 아래(+1)로 옮긴다. */
    fun moveFolder(folder: Folder, delta: Int) {
        val current = folders.find { it.id == folder.id } ?: return
        val next = folders.moveAmong(current, delta) { true }
        if (next !== folders) updateFolders(next)
    }

    private fun updateFolders(next: List<Folder>) {
        folders = next
        store.saveFolders(next)
    }

    /* ---------------- 개별 단어 암기 ---------------- */

    /** 개별 단어 주제들. 만든 순서대로. */
    val singleWordTopics: List<Topic>
        get() = topics.filter { it.singleWord }

    /** 개별 단어 암기에서 열어 둔 주제의 id. */
    private var openSingleWordTopicId by mutableStateOf<String?>(null)

    /** 개별 단어 암기에서 열어 둔 주제. 지워졌으면 null. */
    val openSingleWordTopic: Topic?
        get() = openSingleWordTopicId?.let { id -> topics.find { it.id == id && it.singleWord } }

    fun goSingleWords() {
        session = null
        studyFromSingleWords = false
        screen = Screen.SINGLE_WORDS
    }

    /** 개별 단어 주제 하나의 단어 목록을 연다. [topic] 을 주지 않으면 열어 둔 주제로 돌아간다. */
    fun goSingleWordTopic(topic: Topic? = null) {
        if (topic != null) openSingleWordTopicId = topic.id
        session = null
        studyFromSingleWords = false
        screen = if (openSingleWordTopic != null) Screen.SINGLE_WORD_TOPIC else Screen.SINGLE_WORDS
    }

    fun goSingleWordAdd() {
        if (openSingleWordTopic == null) return goSingleWords()
        screen = Screen.SINGLE_WORD_ADD
    }

    /**
     * 개별 단어 주제를 만든다. 이름이 비었거나 같은 이름의 개별 단어 주제가 이미 있으면 만들지 않는다.
     * 만들었으면 null, 아니면 알려 줄 문구.
     */
    fun addSingleWordTopic(title: String): String? {
        val name = title.trim()
        if (name.isEmpty()) return "주제 이름을 입력해 주세요."
        if (singleWordTopics.any { it.title == name }) return "같은 이름의 주제가 이미 있습니다."
        update(topics + Topic(newId(), name, emptyList(), System.currentTimeMillis(), singleWord = true))
        return null
    }

    /** 개별 단어 주제의 이름을 바꾼다. 실패하면 알려 줄 문구. */
    fun renameSingleWordTopic(topic: Topic, title: String): String? {
        val name = title.trim()
        if (name.isEmpty()) return "주제 이름을 입력해 주세요."
        if (singleWordTopics.any { it.id != topic.id && it.title == name }) return "같은 이름의 주제가 이미 있습니다."
        update(topics.map { if (it.id == topic.id) it.copy(title = name) else it })
        return null
    }

    /**
     * 개별 단어 주제들의 순서를 바꾼다. [order] 는 새 순서대로 늘어놓은 주제 id 들이다.
     * 개별 단어 주제가 있던 자리들에 새 순서로 채워 넣으므로 다른 주제의 순서는 그대로다.
     * 지금 있는 개별 단어 주제를 하나씩 빠짐없이 담고 있지 않으면 바꾸지 않는다.
     */
    fun reorderSingleWordTopics(order: List<String>) {
        val current = singleWordTopics
        if (order.size != current.size || order.toSet() != current.map { it.id }.toSet()) return
        if (order == current.map { it.id }) return
        val byId = current.associateBy { it.id }
        val queue = ArrayDeque(order.map { byId.getValue(it) })
        update(topics.map { if (it.singleWord) queue.removeFirst() else it })
    }

    /**
     * 입력한 단어를 다듬는다. 히라가나와 한국어 뜻은 꼭 있어야 하고(시험 채점에 쓴다),
     * 일본어가 비어 있으면 히라가나를 그대로 쓴다. 쓸 수 없으면 null.
     */
    private fun Card.normalized(): Card? {
        val reading = kana.trim()
        val meaning = ko.trim()
        if (reading.isEmpty() || meaning.isEmpty()) return null
        return copy(
            jp = jp.trim().ifEmpty { reading },
            kana = reading,
            ko = meaning,
            exJp = exJp.trim(),
            exKana = exKana.trim(),
            exKo = exKo.trim(),
        )
    }

    /**
     * 열어 둔 주제에 개별 단어를 하나 추가한다. 최근에 추가한 단어가 위에 오도록 맨 앞에 넣는다.
     * 기존 단어들의 자리가 한 칸씩 밀리므로 마지막으로 보던 위치는 잊는다. 추가했으면 true.
     */
    fun addSingleWord(input: Card): Boolean {
        val topic = openSingleWordTopic ?: return false
        val card = input.copy(bookmarked = false).normalized() ?: return false
        update(topics.map { if (it.id == topic.id) it.copy(cards = listOf(card) + it.cards) else it })
        store.clearPosition(topic.id)
        store.clearPosition("$BOOKMARK_SOURCE:${topic.id}")
        return true
    }

    /** 수정 중인 단어의 자리(주제 id, 순서). CSV 주제와 개별 단어 주제 모두. */
    private var editingWord by mutableStateOf<Pair<String, Int>?>(null)

    /** 수정을 플래시 카드에서 시작했는지. 끝나면 그 카드로 돌아간다. */
    private var editFromStudy = false

    /** 수정 중인 단어가 든 주제. 사라졌으면 null. */
    val editingTopic: Topic?
        get() = editingWord?.let { (topicId, _) -> topics.find { it.id == topicId } }

    /** 수정 중인 단어. 사라졌으면 null. */
    val editingCard: Card?
        get() = editingWord?.let { (_, index) -> editingTopic?.cards?.getOrNull(index) }

    /** 열어 둔 개별 단어 주제의 단어 목록에서 [index] 번째 단어를 고친다. */
    fun goSingleWordEdit(index: Int) {
        val topic = openSingleWordTopic ?: return
        if (index !in topic.cards.indices) return
        editingWord = topic.id to index
        editFromStudy = false
        screen = Screen.WORD_EDIT
    }

    /** 플래시 카드에서 지금 보고 있는 단어를 고친다. CSV 단어든 개별 단어든 원래 주제의 카드를 고친다. */
    fun editCurrentCard() {
        val current = session?.current ?: return
        val topic = topics.find { it.id == current.topicId } ?: return
        if (current.index !in topic.cards.indices) return
        editingWord = topic.id to current.index
        editFromStudy = true
        screen = Screen.WORD_EDIT
    }

    /** 수정 화면을 떠난다. 플래시 카드에서 왔으면 그 카드로, 아니면 개별 단어 목록으로. */
    fun leaveWordEdit() {
        editingWord = null
        if (editFromStudy && session != null) {
            flipped = false
            screen = Screen.STUDY
        } else {
            goSingleWordTopic()
        }
    }

    /**
     * 수정 중인 단어의 내용을 [input] 으로 바꾼다. 규칙은 추가와 같고, 북마크는 그대로 둔다.
     * 학습 중인 카드 묶음에도 바로 반영한다. 바꿨으면 true.
     */
    fun updateCard(input: Card): Boolean {
        val (topicId, index) = editingWord ?: return false
        val old = editingCard ?: return false
        val card = input.copy(bookmarked = old.bookmarked).normalized() ?: return false
        update(
            topics.map { t ->
                if (t.id != topicId) t
                else t.copy(cards = t.cards.mapIndexed { i, c -> if (i == index) card else c })
            },
        )
        session?.let { current ->
            fun List<StudyCard>.refreshed() = map { sc ->
                if (sc.topicId == topicId && sc.index == index) sc.copy(card = card.copy(bookmarked = sc.card.bookmarked))
                else sc
            }
            session = current.copy(cards = current.cards.refreshed(), original = current.original?.refreshed())
        }
        return true
    }

    /** 열어 둔 주제의 [index] 번째 단어를 지운다. 뒤 단어들의 자리가 당겨지므로 마지막으로 보던 위치는 잊는다. */
    fun deleteSingleWord(index: Int) {
        val topic = openSingleWordTopic ?: return
        if (index !in topic.cards.indices) return
        update(
            topics.map { t ->
                if (t.id != topic.id) t
                else t.copy(cards = t.cards.filterIndexed { i, _ -> i != index })
            },
        )
        store.clearPosition(topic.id)
        store.clearPosition("$BOOKMARK_SOURCE:${topic.id}")
    }

    /**
     * 열어 둔 개별 단어 주제의 단어 순서를 바꾼다. [order] 는 새 순서대로 늘어놓은 예전 자리(index)들이다.
     * 예전 자리를 하나씩 빠짐없이 담고 있지 않으면 바꾸지 않는다. 순서가 바뀌면 학습 위치는 처음부터로 돌린다.
     */
    fun reorderSingleWords(order: List<Int>) {
        val topic = openSingleWordTopic ?: return
        if (order.sorted() != topic.cards.indices.toList()) return
        if (order == topic.cards.indices.toList()) return
        update(topics.map { t -> if (t.id != topic.id) t else t.copy(cards = order.map { t.cards[it] }) })
        store.clearPosition(topic.id)
        store.clearPosition("$BOOKMARK_SOURCE:${topic.id}")
    }

    /**
     * 열어 둔 개별 단어 주제의 [index] 번째 단어를 다른 개별 단어 주제 [target] 의 맨 앞으로 옮긴다.
     * 북마크 표시는 그대로 가져간다. 두 주제의 학습 위치는 처음부터로 돌린다.
     */
    fun moveSingleWord(index: Int, target: Topic) {
        val topic = openSingleWordTopic ?: return
        if (target.id == topic.id) return
        if (topics.none { it.id == target.id && it.singleWord }) return
        val card = topic.cards.getOrNull(index) ?: return
        update(
            topics.map { t ->
                when (t.id) {
                    topic.id -> t.copy(cards = t.cards.filterIndexed { i, _ -> i != index })
                    target.id -> t.copy(cards = listOf(card) + t.cards)
                    else -> t
                }
            },
        )
        for (id in listOf(topic.id, target.id)) {
            store.clearPosition(id)
            store.clearPosition("$BOOKMARK_SOURCE:$id")
        }
    }

    /** 열어 둔 주제의 단어를 카드로 학습한다. [index] 를 주면 그 단어부터, 아니면 마지막으로 보던 단어부터. */
    fun openSingleWords(index: Int? = null) {
        val topic = openSingleWordTopic ?: return
        if (topic.cards.isEmpty()) return
        start(topic.id, topic.title, topic.studyCards(), fromBookmarks = false)
        studyFromSingleWords = true
        if (index != null) session = session?.let { it.copy(index = index.coerceIn(0, it.cards.lastIndex)) }
    }

    /* ---------------- 문장 암기 ---------------- */

    private val sentenceStore = SentenceStore(app)

    var sentenceSets by mutableStateOf(sentenceStore.load())
        private set

    var sentenceSession by mutableStateOf<SentenceSession?>(null)
        private set

    /** 지금 문장의 풀이(히라가나·뜻·단어·문법)가 펼쳐져 있는지. */
    var sentenceOpen by mutableStateOf(false)
        private set

    fun goSentences() {
        sentenceSession = null
        sentenceOpen = false
        screen = Screen.SENTENCES
    }

    fun goSentenceUpload() {
        editing = false
        screen = Screen.SENTENCE_UPLOAD
    }

    fun addSentenceSet(name: String, sentences: List<Sentence>) {
        if (sentences.isEmpty()) return
        val set = SentenceSet(newId(), name.trim(), sentences, System.currentTimeMillis())
        updateSentenceSets(listOf(set) + sentenceSets)
    }

    fun renameSentenceSet(set: SentenceSet, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        updateSentenceSets(sentenceSets.map { if (it.id == set.id) it.copy(name = trimmed) else it })
    }

    fun deleteSentenceSet(set: SentenceSet) {
        updateSentenceSets(sentenceSets.filterNot { it.id == set.id })
        sentenceStore.clearPosition(set.id)
    }

    /** 목록에서 한 칸 위(-1)나 아래(+1)로 옮긴다. */
    fun moveSentenceSet(set: SentenceSet, delta: Int) {
        val current = sentenceSets.find { it.id == set.id } ?: return
        val next = sentenceSets.moveAmong(current, delta) { true }
        if (next !== sentenceSets) updateSentenceSets(next)
    }

    private fun updateSentenceSets(next: List<SentenceSet>) {
        sentenceSets = next
        sentenceStore.save(next)
    }

    /** 세트를 연다. 마지막으로 보던 문장부터 이어서 보여 준다. */
    fun openSentenceSet(set: SentenceSet) {
        if (set.sentences.isEmpty()) return
        editing = false
        sentenceSession = SentenceSession(
            setId = set.id,
            title = set.name,
            sentences = set.sentences,
            index = sentenceStore.loadPosition(set.id).coerceIn(0, set.sentences.lastIndex),
        )
        sentenceOpen = false
        screen = Screen.SENTENCE_STUDY
    }

    /** 모든 세트에서 북마크한 문장 수. */
    val sentenceBookmarkCount: Int
        get() = sentenceSets.sumOf { set -> set.sentences.count { it.bookmarked } }

    /** 모든 세트에서 북마크한 문장만 모아 본다. 세트 목록 순서대로. */
    fun openSentenceBookmarks() {
        val refs = sentenceSets.flatMap { set ->
            set.sentences.indices.filter { set.sentences[it].bookmarked }.map { SentenceRef(set.id, it) }
        }
        if (refs.isEmpty()) return
        val sentences = refs.map { ref -> sentenceSets.first { it.id == ref.setId }.sentences[ref.index] }
        editing = false
        sentenceSession = SentenceSession(
            setId = SENTENCE_BOOKMARKS,
            title = SENTENCE_BOOKMARK_TITLE,
            sentences = sentences,
            refs = refs,
            index = sentenceStore.loadPosition(SENTENCE_BOOKMARKS).coerceIn(0, sentences.lastIndex),
        )
        sentenceOpen = false
        screen = Screen.SENTENCE_STUDY
    }

    /** 지금 보고 있는 문장의 북마크를 켜거나 끈다. 원본 세트에도 저장한다. */
    fun toggleSentenceBookmark() {
        val current = sentenceSession ?: return
        val ref = current.currentRef
        val on = !current.current.bookmarked
        updateSentenceSets(
            sentenceSets.map { set ->
                if (set.id != ref.setId || ref.index !in set.sentences.indices) set
                else set.copy(
                    sentences = set.sentences.mapIndexed { i, s -> if (i == ref.index) s.copy(bookmarked = on) else s },
                )
            },
        )
        // 화면의 사본에도 반영한다. (풀이를 펼친 상태는 그대로 둔다)
        sentenceSession = current.copy(
            sentences = current.sentences.mapIndexed { i, s ->
                if (i == current.originalIndex) s.copy(bookmarked = on) else s
            },
        )
    }

    /** 모든 문장의 북마크를 해제한다. */
    fun clearSentenceBookmarks() {
        updateSentenceSets(
            sentenceSets.map { set ->
                set.copy(sentences = set.sentences.map { if (it.bookmarked) it.copy(bookmarked = false) else it })
            },
        )
        sentenceStore.clearPosition(SENTENCE_BOOKMARKS)
    }

    fun toggleSentenceOpen() {
        sentenceOpen = !sentenceOpen
    }

    /** 처음/끝에서 반대쪽 문장으로 순환한다. */
    fun moveSentence(step: Int) {
        val current = sentenceSession ?: return
        showSentence(current.copy(index = ((current.index + step) % current.size + current.size) % current.size))
    }

    /** 진행 막대를 끌어 특정 문장으로 바로 이동한다. */
    fun jumpToSentence(index: Int) {
        val current = sentenceSession ?: return
        val next = index.coerceIn(0, current.size - 1)
        if (next != current.index) showSentence(current.copy(index = next))
    }

    /**
     * [섞기]를 켜고 끈다. 켤 때는 매번 새로 섞어 첫 문장부터,
     * 끌 때는 원래 순서로 되돌려 보고 있던 문장의 원래 자리로 간다.
     */
    fun shuffleSentences() {
        val current = sentenceSession ?: return
        showSentence(
            if (current.shuffled) {
                current.copy(order = current.sentences.indices.toList(), index = current.originalIndex, shuffled = false)
            } else {
                current.copy(order = current.sentences.indices.shuffled(), index = 0, shuffled = true)
            },
        )
    }

    /** 문장을 바꿔 보여 주고(풀이는 접은 채로), 그 위치를 원래 순서 기준으로 기억해 둔다. */
    private fun showSentence(next: SentenceSession) {
        sentenceSession = next
        sentenceOpen = false
        sentenceStore.savePosition(next.setId, next.originalIndex)
    }

    /* ---------------- 북마크 ---------------- */

    /** 원본 주제에서 이 카드가 지금 북마크되어 있는지. */
    fun isBookmarked(studyCard: StudyCard): Boolean =
        topics.find { it.id == studyCard.topicId }?.cards?.getOrNull(studyCard.index)?.bookmarked ?: false

    /**
     * 북마크가 늘어 전체 개수가 10개 단위에 닿았을 때 화면 위에 잠깐 띄울 알림.
     * 화면이 보여 준 뒤 [consumeBookmarkMilestone] 으로 지운다. 같은 개수에 다시 닿아도 새로 알린다.
     */
    var bookmarkMilestone by mutableStateOf<BookmarkMilestone?>(null)
        private set

    /** 알림 하나를 보여 준 뒤 호출. 다음 알림이 같은 개수여도 상태가 바뀌도록 비워 둔다. */
    fun consumeBookmarkMilestone() {
        bookmarkMilestone = null
    }

    /** 원본 주제의 카드에 북마크를 켜거나 끈다. 주제가 사라졌으면 아무것도 하지 않는다. */
    private fun setBookmark(studyCard: StudyCard, on: Boolean) {
        val topic = topics.find { it.id == studyCard.topicId } ?: return
        if (studyCard.index !in topic.cards.indices) return
        if (topic.cards[studyCard.index].bookmarked == on) return

        update(
            topics.map { t ->
                if (t.id != topic.id) t
                else t.copy(
                    cards = t.cards.mapIndexed { i, c ->
                        if (i == studyCard.index) c.copy(bookmarked = on) else c
                    },
                )
            },
        )

        // 켤 때만 센다. 끄거나 전체 해제할 때는 알리지 않는다.
        if (on && isBookmarkMilestone(bookmarkCount)) bookmarkMilestone = BookmarkMilestone(bookmarkCount)
    }

    /* ---------------- 학습(암기) ---------------- */

    /** 지금 학습이 북마크 목록에서 시작됐는지. 뒤로 가기에서 돌아갈 화면을 정한다. */
    var studyFromBookmarks by mutableStateOf(false)
        private set

    /** 지금 학습이 개별 단어 암기에서 시작됐는지. 뒤로 가기에서 개별 단어 목록으로 돌아간다. */
    var studyFromSingleWords by mutableStateOf(false)
        private set

    /** 암기 화면에서 마지막으로 연 주제의 id. 기기에 저장해 앱을 다시 켜도 남는다. */
    private var recentTopicId by mutableStateOf(store.loadRecentTopicId())

    /** 최근 본 주제. 지워졌거나 연 적이 없으면 null. */
    val recentTopic: Topic?
        get() = recentTopicId?.let { id -> topics.find { it.id == id } }

    fun openTopic(topic: Topic) {
        if (topic.cards.isEmpty()) return
        if (recentTopicId != topic.id) {
            recentTopicId = topic.id
            store.saveRecentTopicId(topic.id)
        }
        start(topic.id, topic.title, topic.studyCards(), fromBookmarks = false)
    }

    /** 모든 주제에서 북마크한 단어만 모아 하나의 카드 묶음으로 만든다. */
    fun openBookmarks() {
        start(BOOKMARK_SOURCE, BOOKMARK_TITLE, bookmarkedCards(), fromBookmarks = true)
    }

    /** 한 주제에서 북마크한 단어만 모아 학습한다. */
    fun openTopicBookmarks(topic: Topic) {
        val current = topics.find { it.id == topic.id } ?: return
        start(
            "$BOOKMARK_SOURCE:${current.id}",
            "★ ${current.title}",
            current.studyCards().filter { it.card.bookmarked },
            fromBookmarks = true,
        )
    }

    /** 북마크한 단어가 있는 주제들과 그 개수. 암기 화면 순서대로. */
    val bookmarkedTopics: List<Pair<Topic, Int>>
        get() = orderedTopics.mapNotNull { topic ->
            val count = topic.cards.count { it.bookmarked }
            if (count > 0) topic to count else null
        }

    /** 북마크한 단어 전부. [topicIds] 를 주면 그 주제들의 북마크만. (빈 집합은 전체) */
    private fun bookmarkedCards(topicIds: Set<String> = emptySet()): List<StudyCard> =
        orderedTopics
            .filter { topicIds.isEmpty() || it.id in topicIds }
            .flatMap { topic -> topic.studyCards().filter { it.card.bookmarked } }

    /** 카드 학습을 연다. [key] 목록에서 마지막으로 보던 카드가 아직 있으면 그 카드부터 보여 준다. */
    private fun start(key: String, title: String, cards: List<StudyCard>, fromBookmarks: Boolean) {
        if (cards.isEmpty()) return
        val last = store.loadPosition(key)
        val index = last?.let { (topicId, i) -> cards.indexOfFirst { it.topicId == topicId && it.index == i } } ?: -1
        studyKey = null // 여는 동안에는 위치를 덮어쓰지 않는다.
        session = StudySession(title, cards, index = index.coerceAtLeast(0))
        studyKey = key
        flipped = false
        studyFromBookmarks = fromBookmarks
        studyFromSingleWords = false
        screen = Screen.STUDY
    }

    private fun Topic.studyCards(): List<StudyCard> =
        cards.mapIndexed { i, card -> StudyCard(card, id, i) }

    fun flip() {
        flipped = !flipped
    }

    /** 처음/끝에서 반대쪽 카드로 순환한다. */
    fun move(step: Int) {
        val current = session ?: return
        val total = current.cards.size
        session = current.copy(index = ((current.index + step) % total + total) % total)
        flipped = false
    }

    /** 진행 막대를 끌어 특정 카드로 바로 이동한다. */
    fun jumpTo(index: Int) {
        val current = session ?: return
        val next = index.coerceIn(0, current.cards.lastIndex)
        if (next == current.index) return

        session = current.copy(index = next)
        flipped = false
    }

    /**
     * [순서 섞기]를 켜고 끈다.
     * 켤 때는 매번 새로 무작위로 섞고 첫 카드부터 본다.
     * 끌 때는 원래 순서로 되돌리고, 보고 있던 카드의 원래 자리로 간다.
     */
    fun shuffle() {
        val current = session ?: return
        val original = current.original
        session = if (original == null) {
            current.copy(cards = current.cards.shuffled(), index = 0, original = current.cards)
        } else {
            // 섞여 있는 동안 바뀐 북마크를 원래 순서의 카드에도 반영한다.
            val restored = original.map { sc ->
                val on = isBookmarked(sc)
                if (sc.card.bookmarked == on) sc else sc.copy(card = sc.card.copy(bookmarked = on))
            }
            val viewing = current.current
            val index = restored.indexOfFirst { it.topicId == viewing.topicId && it.index == viewing.index }
            current.copy(cards = restored, index = index.coerceAtLeast(0), original = null)
        }
        flipped = false
    }

    /* ---------------- 암기(학습 화면에서 범위를 정해 보는 입력 시험) ---------------- */

    /** 지금 시험이 학습 화면의 [암기]에서 시작됐는지. 끝내면 학습 화면으로 돌아간다. */
    var quizFromStudy by mutableStateOf(false)
        private set

    /** 결과 화면의 [홈으로]·뒤로 가기. [암기]에서 시작했으면 홈 대신 그 플래시 카드로 돌아간다. */
    fun finishQuiz() {
        if (quizFromStudy) returnToStudy() else goHome()
    }

    /** 학습 카드 중 [range](0부터, 양끝 포함) 안의 문제. 정답을 아는 카드만, 겹치는 단어는 하나만. */
    private fun studyQuizQuestions(range: IntRange): List<QuizQuestion> {
        val current = session ?: return emptyList()
        if (current.shuffled) return emptyList()
        return current.cards
            .filterIndexed { i, _ -> i in range }
            .map(::QuizQuestion)
            .filter { it.answerable }
            .distinctBy { it.wordKey }
    }

    /** [암기] 범위 안에서 낼 수 있는 문제 수. */
    fun studyQuizCount(range: IntRange): Int = studyQuizQuestions(range).size

    /** [암기] 범위로 입력 시험을 시작한다. 주제 시험과 같은 화면·채점 규칙(틀리면 북마크)을 쓴다. */
    fun startStudyQuiz(range: IntRange) {
        val current = session ?: return
        val questions = studyQuizQuestions(range)
        if (questions.isEmpty()) return
        val whole = range.first == 0 && range.last == current.cards.lastIndex
        val title = if (whole) current.title else "${current.title} (${range.first + 1}~${range.last + 1})"
        quizFromStudy = true
        launchQuiz(title, questions)
    }

    /** 시험을 마치고 학습 화면으로 돌아온다. 시험 중 바뀐 북마크를 학습 카드에도 반영한다. */
    private fun returnToStudy() {
        val current = session ?: return goMemorize()
        quiz = null
        session = current.copy(
            cards = current.cards.map { sc ->
                val on = isBookmarked(sc)
                if (sc.card.bookmarked == on) sc else sc.copy(card = sc.card.copy(bookmarked = on))
            },
        )
        flipped = false
        screen = Screen.STUDY
    }

    fun toggleBookmark() {
        val current = session ?: return
        toggleBookmarkAt(current.index)
    }

    /** 학습 카드 [index] 번째(지금 순서 기준)의 북마크를 켜거나 끈다. 단어 목록의 별에서 쓴다. */
    fun toggleBookmarkAt(index: Int) {
        val current = session ?: return
        val studyCard = current.cards.getOrNull(index) ?: return
        val on = !studyCard.card.bookmarked

        setBookmark(studyCard, on)

        // 화면에 보이는 사본에도 반영한다. (카드를 다시 그리지 않으므로 뒤집힌 상태가 유지된다)
        session = current.copy(
            cards = current.cards.mapIndexed { i, sc ->
                if (i == index) sc.copy(card = sc.card.copy(bookmarked = on)) else sc
            },
        )
    }

    /* ---------------- 시험 ---------------- */

    private val quizStore = QuizStore(app)

    private var quizState by mutableStateOf<QuizSession?>(null)

    /**
     * 진행 중인 시험. 바뀔 때마다 기기에 저장해 두어, 도중에 나가도 다음에 켰을 때 이어 볼 수 있다.
     * 시험을 끝내거나 [leaveQuiz] 로 그만두면 저장을 지운다. 앱을 그냥 나갈 때는 저장이 남는다.
     */
    var quiz: QuizSession?
        get() = quizState
        private set(value) {
            quizState = value
            when {
                value == null -> Unit
                value.finished -> quizStore.clear()
                else -> quizStore.save(SavedQuiz(value))
            }
        }

    /** 앱을 켰을 때 이어 볼 수 있는, 끝내지 못한 시험. 있으면 [이어서 하시겠습니까?] 창을 띄운다. */
    var resumableQuiz by mutableStateOf(quizStore.load())
        private set

    /** 저장해 둔 시험을 그 자리부터 이어서 본다. */
    fun resumeQuiz() {
        val saved = resumableQuiz ?: return
        resumableQuiz = null
        session = null
        // 학습 화면에서 시작한 시험이었어도 그 학습 화면은 남아 있지 않으므로 주제 시험처럼 다룬다.
        quizFromStudy = false
        quiz = saved.session
        screen = Screen.QUIZ
    }

    /** 저장해 둔 시험을 버린다. */
    fun discardSavedQuiz() {
        resumableQuiz = null
        quizStore.clear()
    }

    /** 창만 닫는다. 저장은 남아 있어 다음에 켰을 때 다시 묻는다. */
    fun dismissResumePrompt() {
        resumableQuiz = null
    }

    /** 시험 볼 목록들. 주제 id 또는 [BOOKMARK_SOURCE]. 여러 개 고를 수 있고, 처음엔 아무것도 고르지 않는다. */
    var quizSources by mutableStateOf<Set<String>>(emptySet())
        private set

    /** 북마크 시험에 넣을 주제 id 들. 여러 개 고를 수 있고, 비어 있으면 모든 주제의 북마크. */
    var quizBookmarkTopics by mutableStateOf<Set<String>>(emptySet())
        private set

    /** 주제 시험 화면에서 펼쳐 둔 폴더들. 폴더 밖 주제는 [NO_FOLDER]. 처음엔 모두 접혀 있다. */
    var quizExpandedFolders by mutableStateOf<Set<String>>(emptySet())
        private set

    var quizShuffle by mutableStateOf(true)
        private set

    /** 목록별 출제 범위(0부터, 양끝 포함). 키는 [quizSourceKey]. */
    private var quizRanges by mutableStateOf<Map<String, IntRange>>(emptyMap())

    /** 범위 지정 화면에서 지금 보고 있는 목록의 순서(0부터). */
    var quizRangeStep by mutableStateOf(0)
        private set

    /** 고른 목록들을 화면 순서(북마크 먼저, 그다음 폴더·주제 순)로. */
    val orderedQuizSources: List<String>
        get() = buildList {
            if (BOOKMARK_SOURCE in quizSources && bookmarkCount > 0) add(BOOKMARK_SOURCE)
            orderedTopics.forEach { if (it.id in quizSources) add(it.id) }
        }

    /** 범위를 기억하는 키. 북마크는 고른 북마크 주제가 바뀌면 다른 목록으로 본다. */
    private fun quizSourceKey(source: String): String =
        if (source == BOOKMARK_SOURCE) source + "|" + quizBookmarkTopics.sorted().joinToString(",") else source

    /** 목록 하나의 이름. 북마크에서 주제를 골랐으면 그 주제 이름들을 쓴다. */
    fun quizSourceTitle(source: String): String = when {
        source != BOOKMARK_SOURCE -> topics.find { it.id == source }?.title.orEmpty()
        quizBookmarkTopics.isEmpty() -> BOOKMARK_TITLE
        else -> "★ " + orderedTopics.filter { it.id in quizBookmarkTopics }.joinToString(", ") { it.title }
    }

    /** 목록 하나의 단어 전부(목록 순서 그대로). */
    fun quizWords(source: String): List<StudyCard> = when (source) {
        BOOKMARK_SOURCE -> if (BOOKMARK_SOURCE in quizSources) bookmarkedCards(quizBookmarkTopics) else emptyList()
        else -> topics.find { it.id == source }?.studyCards().orEmpty()
    }

    /** 고른 목록들의 단어 수 합. (같은 카드가 겹쳐도 목록마다 센다) */
    val quizSelectedWordCount: Int
        get() = orderedQuizSources.sumOf { quizWords(it).size }

    /** 목록 하나의 지금 범위. 정한 적 없으면 전체. */
    fun quizRange(source: String): IntRange =
        quizRanges[quizSourceKey(source)] ?: quizWords(source).indices

    /** 범위 화면에서 보고 있는 목록. */
    val currentQuizSource: String?
        get() = orderedQuizSources.getOrNull(quizRangeStep)

    /** 목록 하나의 범위 안에서 낼 수 있는 문제 수. */
    fun quizQuestionCount(source: String): Int = quizQuestions(source).size

    /** 고른 목록 모두에서 낼 수 있는 문제 수. */
    val quizQuestionCount: Int
        get() = quizQuestions().size

    /** 목록을 켜거나 끈다. 북마크가 없으면 북마크는 고를 수 없다. */
    fun toggleQuizSource(source: String) {
        if (source == BOOKMARK_SOURCE && bookmarkCount == 0) return
        quizSources = if (source in quizSources) quizSources - source else quizSources + source
    }

    /** 북마크 시험에 넣을 주제를 켜거나 끈다. 북마크가 없는 주제는 고를 수 없다. */
    fun toggleQuizBookmarkTopic(topicId: String) {
        if (bookmarkedTopics.none { it.first.id == topicId }) return
        quizSources = quizSources + BOOKMARK_SOURCE
        quizBookmarkTopics =
            if (topicId in quizBookmarkTopics) quizBookmarkTopics - topicId else quizBookmarkTopics + topicId
    }

    /** 북마크 시험을 모든 주제의 북마크로 되돌린다. */
    fun selectAllQuizBookmarkTopics() {
        quizSources = quizSources + BOOKMARK_SOURCE
        quizBookmarkTopics = emptySet()
    }

    /** 주제 시험 화면에서 폴더를 접거나 편다. [folderId] 가 null 이면 폴더 밖 주제. */
    fun toggleQuizFolder(folderId: String?) {
        val key = folderId ?: NO_FOLDER
        quizExpandedFolders = if (key in quizExpandedFolders) quizExpandedFolders - key else quizExpandedFolders + key
    }

    fun toggleQuizShuffle() {
        quizShuffle = !quizShuffle
    }

    /** 범위 화면에서 보고 있는 목록의 범위를 바꾼다. */
    fun changeQuizRange(range: IntRange) {
        val source = currentQuizSource ?: return
        val last = quizWords(source).lastIndex
        if (last < 0) return
        val first = range.first.coerceIn(0, last)
        quizRanges = quizRanges + (quizSourceKey(source) to first..range.last.coerceIn(first, last))
    }

    /** 목록 하나의 범위 안 카드 중 정답을 아는 카드만. */
    private fun quizQuestions(source: String): List<QuizQuestion> {
        val range = quizRange(source)
        return quizWords(source)
            .filterIndexed { i, _ -> i in range }
            .map(::QuizQuestion)
            .filter { it.answerable }
    }

    /** 고른 목록 모두의 문제. 목록 순서대로 잇고, 여러 주제에 겹치는 단어는 처음 나온 것 하나만. */
    private fun quizQuestions(): List<QuizQuestion> =
        orderedQuizSources
            .flatMap(::quizQuestions)
            .distinctBy { it.wordKey }

    fun startQuiz() {
        val questions = quizQuestions()
        if (questions.isEmpty()) return

        val title = orderedQuizSources.joinToString(" · ") { source ->
            val range = quizRange(source)
            val whole = range.first == 0 && range.last == quizWords(source).lastIndex
            if (whole) quizSourceTitle(source)
            else "${quizSourceTitle(source)} (${range.first + 1}~${range.last + 1})"
        }
        quizFromStudy = false
        launchQuiz(title, questions)
    }

    private fun launchQuiz(title: String, questions: List<QuizQuestion>) {
        quiz = QuizSession(title, if (quizShuffle) questions.shuffled() else questions)
        screen = Screen.QUIZ
    }

    /** 시험을 그만두면 시험을 고른 화면(범위 지정)으로 돌아간다. */
    fun leaveQuiz() {
        // 일부러 그만둔 시험은 다음에 켰을 때 이어 보자고 묻지 않는다.
        quizStore.clear()
        when {
            quizFromStudy -> returnToStudy()
            else -> goQuizRange(quizRangeStep)
        }
    }

    /** 결과 화면의 [시험 설정]. [암기]에서 시작했으면 학습 화면으로 돌아가 범위를 다시 정한다. */
    fun goQuizOriginSetup() {
        when {
            quizFromStudy -> returnToStudy()
            else -> goQuizSetup()
        }
    }

    /** 답을 채점한다. 틀리면 그 단어를 북마크하고, 맞히면 북마크를 해제한다. */
    fun submitAnswer(input: String) {
        val current = quiz ?: return
        if (current.finished || current.pending != null || input.isBlank()) return

        val question = current.current
        val correct = question.isCorrect(input)
        setBookmark(question.card, !correct)

        quiz = current.copy(pending = QuizResult(question, input, correct))
    }

    /** 채점 결과를 확정하고 다음 문제로 넘어간다. */
    fun nextQuestion() {
        val current = quiz ?: return
        val pending = current.pending ?: return
        quiz = current.copy(results = current.results + pending, pending = null)
    }

    /** 방금 채점한 카드의 북마크를 켜거나 끈다. (맞힌 단어를 손수 저장할 때) */
    fun toggleQuizBookmark() {
        val card = quiz?.pending?.question?.card ?: return
        setBookmark(card, !isBookmarked(card))
    }

    /** 결과 화면의 틀린 단어 목록에서 북마크를 켜거나 끈다. */
    fun toggleCardBookmark(card: StudyCard) {
        setBookmark(card, !isBookmarked(card))
    }

    /** 틀린 문제만 모아 다시 본다. */
    fun retryWrong() {
        val current = quiz ?: return
        val wrong = current.wrong.map { it.question }
        if (wrong.isEmpty()) return
        launchQuiz(current.title, wrong)
    }

    /** 같은 문제를 처음부터 다시 본다. */
    fun restartQuiz() {
        val current = quiz ?: return
        launchQuiz(current.title, current.questions)
    }
}
