package com.example.csvtango.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.csvtango.speech.JapaneseSpeaker
import com.example.csvtango.speech.rememberJapaneseSpeaker
import com.example.csvtango.ui.theme.Gold
import com.example.csvtango.ui.theme.GoldLine
import com.example.csvtango.ui.theme.Muted
import com.example.csvtango.ui.theme.Sheet
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun TangoApp(vm: TangoViewModel = viewModel()) {
    val speaker = rememberJapaneseSpeaker()

    // 다른 카드/문제로 넘어가면 읽던 소리를 멈춘다. (뒤집기만 할 때는 그대로 둔다)
    LaunchedEffect(vm.screen, vm.session?.title, vm.session?.index, vm.quiz?.index, vm.sentenceSession?.originalIndex) {
        speaker.stop()
    }

    BackHandler(enabled = vm.screen != Screen.HOME) {
        if ((vm.screen == Screen.MEMORIZE || vm.screen == Screen.SENTENCES) && vm.editing) {
            vm.editing = false
        } else {
            speaker.stop()
            vm.back()
        }
    }

    // 북마크가 10, 20, 30… 개가 되면 잠깐 떠 있다가 사라지는 알림을 띄운다.
    // 알림 상태를 LaunchedEffect 의 키로 쓰면 비우는 순간 효과가 취소되어 스낵바가 뜨지 않으므로,
    // 한 번만 시작하는 효과 안에서 snapshotFlow 로 상태를 지켜본다.
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        snapshotFlow { vm.bookmarkMilestone }
            .filterNotNull()
            .collect { milestone ->
                vm.consumeBookmarkMilestone()
                // SnackbarDuration.Short 는 4초로 고정이라, 무기한으로 띄우고 2초 뒤 취소해서 닫는다.
                withTimeoutOrNull(2_000) {
                    snackbar.showSnackbar(
                        message = "★ 북마크가 ${milestone.count}개가 되었습니다",
                        duration = SnackbarDuration.Indefinite,
                    )
                }
            }
    }

    Box(Modifier.fillMaxSize()) {
        Screens(vm = vm, speaker = speaker, notice = snackbar)

        // 끝내지 못한 시험이 저장되어 있으면 앱을 켰을 때 이어 볼지 묻는다.
        vm.resumableQuiz?.let { saved ->
            val session = saved.session
            AlertDialog(
                onDismissRequest = vm::dismissResumePrompt,
                title = { Text("이어서 하시겠습니까?") },
                text = {
                    Text(
                        "끝내지 못한 시험이 있습니다.\n\n" +
                            "${session.title}\n" +
                            "${session.results.size + if (session.pending != null) 1 else 0} / ${session.questions.size} 문제 " +
                            "(맞힘 ${session.correctCount + if (session.pending?.correct == true) 1 else 0})",
                    )
                },
                confirmButton = {
                    TextButton(onClick = vm::resumeQuiz) { Text("이어하기", color = Gold) }
                },
                dismissButton = {
                    TextButton(onClick = vm::discardSavedQuiz) { Text("새로 시작", color = Muted) }
                },
                containerColor = Sheet,
            )
        }

        // 플래시 카드 화면에서는 카드 윗부분 빈 공간에 띄운다. (StudyScreen 이 직접 그린다)
        // 그 밖의 화면에서는 화면 위쪽(상태 바 바로 아래)에 띄운다.
        if (vm.screen != Screen.STUDY) {
            BookmarkNoticeHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

/** 북마크 10개 단위 알림. 어두운 카드 바탕에 노란 글자·테두리. */
@Composable
internal fun BookmarkNoticeHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            modifier = Modifier.border(1.dp, GoldLine, RoundedCornerShape(12.dp)),
            containerColor = Sheet,
            contentColor = Gold,
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = data.visuals.message,
                color = Gold,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun Screens(vm: TangoViewModel, speaker: JapaneseSpeaker, notice: SnackbarHostState) {
    when (vm.screen) {
        Screen.HOME -> HomeScreen(
            wordCount = vm.wordCount,
            hasSentences = vm.sentenceSets.isNotEmpty(),
            onMemorize = vm::goMemorize,
            onQuiz = vm::goQuizMenu,
            onSentences = vm::goSentences,
            onSingleWords = vm::goSingleWords,
        )

        Screen.SINGLE_WORDS -> SingleWordTopicListScreen(
            topics = vm.singleWordTopics,
            onBack = vm::back,
            onOpen = vm::goSingleWordTopic,
            onAdd = vm::addSingleWordTopic,
            onRename = vm::renameSingleWordTopic,
            onDelete = vm::deleteTopic,
            onReorder = vm::reorderSingleWordTopics,
        )

        Screen.SINGLE_WORD_TOPIC -> SingleWordListScreen(
            title = vm.openSingleWordTopic?.title.orEmpty(),
            words = vm.openSingleWordTopic?.cards.orEmpty(),
            onBack = vm::back,
            onAdd = vm::goSingleWordAdd,
            onStudy = vm::openSingleWords,
            onEdit = vm::goSingleWordEdit,
            onDelete = vm::deleteSingleWord,
            moveTargets = vm.singleWordTopics.filter { it.id != vm.openSingleWordTopic?.id },
            onMove = vm::moveSingleWord,
            onReorder = vm::reorderSingleWords,
        )

        Screen.SINGLE_WORD_ADD -> SingleWordAddScreen(
            topicTitle = vm.openSingleWordTopic?.title.orEmpty(),
            onBack = { vm.goSingleWordTopic() },
            onSave = vm::addSingleWord,
        )

        Screen.WORD_EDIT -> vm.editingCard?.let { card ->
            val topic = vm.editingTopic
            SingleWordAddScreen(
                topicTitle = topic?.title.orEmpty(),
                onBack = vm::leaveWordEdit,
                onSave = vm::updateCard,
                initial = card,
                withExample = topic?.singleWord == false,
            )
        }

        Screen.SENTENCES -> SentenceListScreen(
            sets = vm.sentenceSets,
            bookmarkCount = vm.sentenceBookmarkCount,
            editing = vm.editing,
            onBack = vm::back,
            onOpen = vm::openSentenceSet,
            onOpenBookmarks = vm::openSentenceBookmarks,
            onClearBookmarks = vm::clearSentenceBookmarks,
            onAddJson = vm::goSentenceUpload,
            onToggleEdit = { vm.editing = !vm.editing },
            onMove = vm::moveSentenceSet,
            onRename = vm::renameSentenceSet,
            onDelete = vm::deleteSentenceSet,
        )

        Screen.SENTENCE_UPLOAD -> SentenceUploadScreen(
            onBack = vm::goSentences,
            onSave = vm::addSentenceSet,
        )

        Screen.SENTENCE_STUDY -> vm.sentenceSession?.let { session ->
            SentenceStudyScreen(
                session = session,
                open = vm.sentenceOpen,
                speaker = speaker,
                onBack = { speaker.stop(); vm.back() },
                onToggleOpen = vm::toggleSentenceOpen,
                onMove = vm::moveSentence,
                onSeek = vm::jumpToSentence,
                onShuffle = vm::shuffleSentences,
                onToggleBookmark = vm::toggleSentenceBookmark,
            )
        }

        Screen.QUIZ_MENU -> QuizMenuScreen(
            topicCount = vm.topics.size,
            onTopicQuiz = vm::startQuizSetup,
            onBack = vm::goHome,
        )

        Screen.MEMORIZE -> MemorizeScreen(
            folders = vm.folders,
            openFolder = vm.openFolder,
            topicsIn = vm::topicsIn,
            hasTopics = vm.hasMemorizeTopics,
            bookmarkCount = vm.bookmarkCount,
            recentTopic = vm.recentTopic,
            onBack = vm::back,
            onHome = vm::goHome,
            onOpenTopic = vm::openTopic,
            onOpenFolder = vm::enterFolder,
            onOpenBookmarks = vm::goBookmarks,
            onClearBookmarks = vm::clearBookmarks,
            editing = vm.editing,
            onToggleEdit = { vm.editing = !vm.editing },
            onMove = vm::moveTopic,
            onEditTopic = vm::editTopic,
            onDelete = vm::deleteTopic,
            onMoveToFolder = vm::moveTopicToFolder,
            onCreateFolder = vm::createFolder,
            onAddCsv = vm::goUpload,
            onMoveFolder = vm::moveFolder,
            onRenameFolder = vm::renameFolder,
            onDeleteFolder = vm::deleteFolder,
        )

        Screen.BOOKMARKS -> BookmarkListScreen(
            totalCount = vm.bookmarkCount,
            topics = vm.bookmarkedTopics,
            onBack = vm::back,
            onOpenAll = vm::openBookmarks,
            onOpenTopic = vm::openTopicBookmarks,
        )

        Screen.UPLOAD -> UploadScreen(
            folders = vm.folders,
            onBack = vm::goMemorize,
            onSave = vm::addTopic,
        )

        Screen.STUDY -> vm.session?.let { session ->
            StudyScreen(
                session = session,
                flipped = vm.flipped,
                speaker = speaker,
                onBack = { speaker.stop(); vm.back() },
                onFlip = vm::flip,
                onMove = vm::move,
                onSeek = vm::jumpTo,
                onShuffle = vm::shuffle,
                quizCount = vm::studyQuizCount,
                onStartQuiz = { speaker.stop(); vm.startStudyQuiz(it) },
                onToggleBookmark = vm::toggleBookmark,
                onToggleBookmarkAt = vm::toggleBookmarkAt,
                onEdit = vm::editCurrentCard,
                notice = notice,
            )
        }

        Screen.QUIZ_SETUP -> QuizSetupScreen(
            topicGroups = vm.topicGroups,
            bookmarkCount = vm.bookmarkCount,
            bookmarkedTopics = vm.bookmarkedTopics,
            selectedSources = vm.quizSources,
            selectedBookmarkTopics = vm.quizBookmarkTopics,
            expandedFolders = vm.quizExpandedFolders,
            shuffle = vm.quizShuffle,
            wordCount = vm.quizSelectedWordCount,
            onToggle = vm::toggleQuizSource,
            onToggleBookmarkTopic = vm::toggleQuizBookmarkTopic,
            onAllBookmarkTopics = vm::selectAllQuizBookmarkTopics,
            onToggleFolder = vm::toggleQuizFolder,
            onToggleShuffle = vm::toggleQuizShuffle,
            onBack = vm::goQuizMenu,
            onNext = { vm.goQuizRange(0) },
        )

        Screen.QUIZ_RANGE -> vm.currentQuizSource?.let { source ->
            // 목록이 바뀌면 단어 목록 스크롤을 처음부터 보여 준다.
            key(vm.quizRangeStep) {
                QuizRangeScreen(
                    title = vm.quizSourceTitle(source),
                    words = vm.quizWords(source),
                    range = vm.quizRange(source),
                    questionCount = vm.quizQuestionCount(source),
                    step = vm.quizRangeStep,
                    stepCount = vm.orderedQuizSources.size,
                    totalQuestionCount = vm.quizQuestionCount,
                    onRangeChange = vm::changeQuizRange,
                    onBack = vm::back,
                    onNext = vm::nextQuizRange,
                    onStart = vm::startQuiz,
                )
            }
        }

        Screen.QUIZ -> vm.quiz?.let { quiz ->
            QuizScreen(
                session = quiz,
                bookmarked = quiz.pending?.let { vm.isBookmarked(it.question.card) } ?: false,
                speaker = speaker,
                onQuit = { speaker.stop(); vm.leaveQuiz() },
                onSubmit = vm::submitAnswer,
                onNext = { speaker.stop(); vm.nextQuestion() },
                onToggleBookmark = vm::toggleQuizBookmark,
                isBookmarked = vm::isBookmarked,
                onToggleCardBookmark = vm::toggleCardBookmark,
                onRetryWrong = vm::retryWrong,
                onRestart = vm::restartQuiz,
                onSetup = vm::goQuizOriginSetup,
                onHome = { speaker.stop(); vm.finishQuiz() },
                homeLabel = if (vm.quizFromStudy) "플래시 카드로" else "홈으로",
            )
        }
    }
}
