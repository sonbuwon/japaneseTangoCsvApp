package com.example.csvtango.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.csvtango.data.Sentence
import com.example.csvtango.data.SentenceSession
import com.example.csvtango.data.Term
import com.example.csvtango.data.unspaced
import com.example.csvtango.speech.JapaneseSpeaker
import com.example.csvtango.speech.SpeechTarget
import com.example.csvtango.ui.theme.Accent
import com.example.csvtango.ui.theme.AccentSoft
import com.example.csvtango.ui.theme.FieldBg
import com.example.csvtango.ui.theme.Gold
import com.example.csvtango.ui.theme.Ink
import com.example.csvtango.ui.theme.Line
import com.example.csvtango.ui.theme.Muted
import com.example.csvtango.ui.theme.OkInk
import com.example.csvtango.ui.theme.Paper
import com.example.csvtango.ui.theme.Sheet
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * 문장 암기: 한 화면에 한 문장.
 * 처음에는 일본어 문장만 보이고, 누르면 히라가나·한국어 뜻·단어·문법이 펼쳐진다.
 */
@Composable
fun SentenceStudyScreen(
    session: SentenceSession,
    open: Boolean,
    speaker: JapaneseSpeaker,
    onBack: () -> Unit,
    onToggleOpen: () -> Unit,
    onMove: (Int) -> Unit,
    onSeek: (Int) -> Unit,
    onShuffle: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val context = LocalContext.current
    val sentence = session.current

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(onBack)
            Text(
                session.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Progress(
                position = session.index + 1,
                total = session.size,
                trailing = if (session.shuffled) "섞은 순서" else null,
                onSeek = onSeek,
            )

            SentenceCard(
                sentence = sentence,
                // 문장이 바뀌면 스크롤을 맨 위로 되돌린다.
                sentenceKey = session.originalIndex,
                open = open,
                onToggleOpen = onToggleOpen,
                onSwipe = onMove,
                modifier = Modifier.weight(1f).padding(top = 6.dp),
            )

            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BookmarkButton(sentence.bookmarked, onToggleBookmark, Modifier.weight(1f))
                ListenButton(
                    text = "🔊 문장 듣기",
                    active = speaker.speaking == SpeechTarget.SENTENCE,
                    modifier = Modifier.weight(1f),
                ) {
                    if (!speaker.japaneseAvailable) context.toastNoVoice()
                    else speaker.speak(
                        // 공백은 빼고 읽힌다.
                        unspaced(sentence.hiragana).ifEmpty { unspaced(sentence.japanese) },
                        SpeechTarget.SENTENCE,
                        0.85f,
                    )
                }
                // 누를 때마다 [섞기] ↔ [원래대로]를 오간다. 섞여 있으면 강조한다.
                ListenButton(
                    text = if (session.shuffled) "↩️ 원래대로" else "🔀 섞기",
                    active = session.shuffled,
                    enabled = session.size > 1,
                    modifier = Modifier.weight(1f),
                    onClick = onShuffle,
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ListenButton(
                    text = "◀ 이전",
                    active = false,
                    enabled = session.size > 1,
                    modifier = Modifier.weight(1f),
                ) { onMove(-1) }
                ListenButton(
                    text = "다음 ▶",
                    active = false,
                    enabled = session.size > 1,
                    modifier = Modifier.weight(1f),
                ) { onMove(1) }
            }
        }
    }
}

/** 문장 카드. 누르면 풀이를 펼치고 접으며, 좌우로 밀면 이전·다음 문장으로 넘어간다. */
@Composable
private fun SentenceCard(
    sentence: Sentence,
    sentenceKey: Int,
    open: Boolean,
    onToggleOpen: () -> Unit,
    onSwipe: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 좌우 스와이프: 카드가 손가락을 따라오다가, 충분히 밀거나 빠르게 튕기면 넘어간다. (단어 카드와 같은 동작)
    val scope = rememberCoroutineScope()
    val swipeX = remember { Animatable(0f) }
    val currentOnSwipe by rememberUpdatedState(onSwipe)

    val scroll = rememberScrollState()
    LaunchedEffect(sentenceKey) { scroll.scrollTo(0) }

    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp)
            .pointerInput(Unit) {
                val velocity = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { velocity.resetTracking() },
                    onDragEnd = {
                        val width = size.width.toFloat()
                        val vx = velocity.calculateVelocity().x
                        val x = swipeX.value
                        // 왼쪽으로 밀면 다음, 오른쪽으로 밀면 이전 문장
                        val step = when {
                            x < -width * .25f || (vx < -1200f && x < 0f) -> 1
                            x > width * .25f || (vx > 1200f && x > 0f) -> -1
                            else -> 0
                        }
                        scope.launch {
                            if (step == 0) {
                                swipeX.animateTo(0f, spring())
                            } else {
                                swipeX.animateTo(-step * width * 1.2f, tween(160))
                                currentOnSwipe(step)
                                // 새 문장은 반대쪽에서 들어온다.
                                swipeX.snapTo(step * width * 1.2f)
                                swipeX.animateTo(0f, tween(220))
                            }
                        }
                    },
                    onDragCancel = { scope.launch { swipeX.animateTo(0f, spring()) } },
                ) { change, amount ->
                    change.consume()
                    velocity.addPosition(change.uptimeMillis, change.position)
                    scope.launch { swipeX.snapTo(swipeX.value + amount) }
                }
            }
            .graphicsLayer {
                translationX = swipeX.value
                rotationZ = if (size.width > 0f) swipeX.value / size.width * 8f else 0f
                alpha = if (size.width > 0f) 1f - (abs(swipeX.value) / size.width * .5f).coerceAtMost(.5f) else 1f
            },
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Sheet,
            border = BorderStroke(1.dp, Line),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = if (open) "풀이 접기" else "풀이 펼치기",
                    onClick = onToggleOpen,
                ),
        ) {
            // 내용이 카드보다 짧으면 가운데에, 길면 위에서부터 스크롤한다.
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val japanese = unspaced(sentence.japanese)
                Text(
                    japanese,
                    fontSize = sentenceSize(japanese),
                    lineHeight = sentenceSize(japanese) * 1.5f,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    textAlign = TextAlign.Center,
                )

                AnimatedVisibility(
                    visible = !open,
                    enter = fadeIn(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Text(
                        "눌러서 풀이 보기",
                        fontSize = 12.5.sp,
                        color = Muted.copy(alpha = .7f),
                        modifier = Modifier.padding(top = 18.dp),
                    )
                }

                AnimatedVisibility(
                    visible = open,
                    enter = expandVertically(tween(260)) + fadeIn(tween(260)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
                ) {
                    Explanation(sentence)
                }
            }
        }
    }
}

/** 펼쳤을 때 보이는 풀이: 히라가나 문장, 한국어 뜻, 단어, 문법. */
@Composable
private fun Explanation(sentence: Sentence) {
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val hiragana = unspaced(sentence.hiragana)
        if (hiragana.isNotEmpty()) {
            Text(hiragana, fontSize = 16.sp, lineHeight = 26.sp, color = Ink, textAlign = TextAlign.Center)
        }
        if (sentence.korean.isNotEmpty()) {
            Text(sentence.korean, fontSize = 16.sp, lineHeight = 25.sp, color = Muted, textAlign = TextAlign.Center)
        }

        Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(Line))

        TermSection("단어", OkInk, sentence.words)
        TermSection("문법", Gold, sentence.grammar)
    }
}

@Composable
private fun TermSection(label: String, tint: Color, terms: List<Term>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = tint)

        if (terms.isEmpty()) {
            Text("없음", fontSize = 13.5.sp, color = Muted)
        }
        terms.forEach { term ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(FieldBg, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Ink)) { append(term.japanese) }
                        // 읽기가 표기와 같으면 되풀이하지 않는다.
                        if (term.hiragana.isNotEmpty() && term.hiragana != term.japanese) {
                            withStyle(SpanStyle(fontSize = 12.5.sp, color = Muted)) { append("  ${term.hiragana}") }
                        }
                        if (term.korean.isNotEmpty()) {
                            withStyle(SpanStyle(color = Ink.copy(alpha = .85f))) { append("  —  ${term.korean}") }
                        }
                    },
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                )
            }
        }
    }
}

/** 글자 수에 따라 문장 크기를 줄인다. */
private fun sentenceSize(text: String) = when {
    text.length <= 12 -> 28.sp
    text.length <= 24 -> 24.sp
    text.length <= 40 -> 21.sp
    else -> 19.sp
}
