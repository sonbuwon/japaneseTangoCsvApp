package com.example.csvtango.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.example.csvtango.data.Card
import com.example.csvtango.data.StudySession
import com.example.csvtango.speech.JapaneseSpeaker
import com.example.csvtango.speech.SpeechTarget
import com.example.csvtango.speech.firstReading
import com.example.csvtango.ui.theme.KnobRing
import com.example.csvtango.ui.theme.Marker
import com.example.csvtango.ui.theme.Scrim
import com.example.csvtango.ui.theme.OnAccent
import com.example.csvtango.ui.theme.Accent
import com.example.csvtango.ui.theme.AccentSoft
import com.example.csvtango.ui.theme.FieldBg
import com.example.csvtango.ui.theme.Gold
import com.example.csvtango.ui.theme.Ink
import com.example.csvtango.ui.theme.Line
import com.example.csvtango.ui.theme.Muted
import com.example.csvtango.ui.theme.Paper
import com.example.csvtango.ui.theme.Sheet
import com.example.csvtango.ui.theme.StarOff

@Composable
fun StudyScreen(
    session: StudySession,
    flipped: Boolean,
    speaker: JapaneseSpeaker,
    onBack: () -> Unit,
    onFlip: () -> Unit,
    onMove: (Int) -> Unit,
    onSeek: (Int) -> Unit,
    onShuffle: () -> Unit,
    quizCount: (IntRange) -> Int,
    onStartQuiz: (IntRange) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleBookmarkAt: (Int) -> Unit,
    notice: SnackbarHostState,
    /** 지금 카드를 고치는 편집 버튼(카드 앞면 오른쪽 위). null 이면 버튼을 보이지 않는다. */
    onEdit: (() -> Unit)? = null,
) {
    val card = session.current.card
    var wordListOpen by remember { mutableStateOf(false) }

    // [암기] 범위 지정 바. 열 때마다 기본값을 새로 잡는다.
    var rangeOpen by remember { mutableStateOf(false) }
    var draftRange by remember { mutableStateOf(0..0) }
    val canSetRange = !session.shuffled && session.cards.size > 1

    BackHandler(enabled = wordListOpen) { wordListOpen = false }
    BackHandler(enabled = rangeOpen && !wordListOpen) { rangeOpen = false }

    Box(Modifier.fillMaxSize()) {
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
            // 단어 목록 패널 열기
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "단어 목록") { wordListOpen = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text("☰", fontSize = 20.sp, color = Muted)
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Progress(
                position = session.index + 1,
                total = session.cards.size,
                trailing = "북마크 ${session.cards.count { it.card.bookmarked }}개",
                onSeek = onSeek,
            )

            Box(Modifier.weight(1f).padding(top = 6.dp)) {
                Flashcard(
                    card = card,
                    flipped = flipped,
                    onFlip = onFlip,
                    onSwipe = onMove,
                    onEdit = onEdit,
                    modifier = Modifier.fillMaxSize(),
                )
                // 북마크 10개 단위 알림은 카드 윗부분 빈 공간에 띄운다.
                BookmarkNoticeHost(
                    hostState = notice,
                    modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }

            ListenRow(card, speaker)

            AnimatedVisibility(visible = rangeOpen && canSetRange) {
                StudyRangeBar(
                    size = session.cards.size,
                    range = draftRange,
                    questionCount = quizCount(draftRange),
                    onRangeChange = { draftRange = it },
                    onStart = {
                        rangeOpen = false
                        onStartQuiz(draftRange)
                    },
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BookmarkButton(card.bookmarked, onToggleBookmark, Modifier.weight(1f))
                // 누를 때마다 [섞기] ↔ [원래대로]를 오간다. 섞여 있으면 강조한다.
                Surface(
                    onClick = {
                        rangeOpen = false
                        onShuffle()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (session.shuffled) AccentSoft else Paper,
                    border = BorderStroke(1.dp, if (session.shuffled) Accent else Line),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        if (session.shuffled) "↩️ 원래대로" else "🔀 섞기",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (session.shuffled) Accent else Muted,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                    )
                }
                // 순서를 섞은 뒤에는 원래 순서 기준인 범위를 정할 수 없으므로 비활성화한다.
                MemorizeButton(
                    enabled = canSetRange,
                    active = rangeOpen,
                    modifier = Modifier.weight(1f),
                ) {
                    if (rangeOpen) {
                        rangeOpen = false
                    } else {
                        // 기본값: 1번부터 지금 보고 있는 카드까지.
                        draftRange = 0..session.index
                        rangeOpen = true
                    }
                }
            }
        }
    }

    // 어두운 배경 — 누르면 닫힌다
    AnimatedVisibility(visible = wordListOpen, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { wordListOpen = false },
        )
    }

    // 오른쪽에서 미끄러져 나오는 단어 목록
    AnimatedVisibility(
        visible = wordListOpen,
        enter = slideInHorizontally { it },
        exit = slideOutHorizontally { it },
        modifier = Modifier.align(Alignment.CenterEnd),
    ) {
        WordListPanel(
            session = session,
            onToggleBookmark = onToggleBookmarkAt,
            onPick = { i ->
                onSeek(i)
                wordListOpen = false
            },
        )
    }
    }
}

/** 주제의 단어를 일본어·히라가나·한국어로 훑어보는 패널. 누르면 그 카드로 이동한다. */
@Composable
private fun WordListPanel(session: StudySession, onToggleBookmark: (Int) -> Unit, onPick: (Int) -> Unit) {
    val listState = rememberLazyListState()

    // 열면 지금 보고 있는 카드가 바로 보이게 한다.
    LaunchedEffect(Unit) {
        listState.scrollToItem((session.index - 2).coerceAtLeast(0))
    }

    Surface(
        color = Sheet,
        modifier = Modifier.fillMaxHeight().width(300.dp),
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.windowInsetsPadding(WindowInsets.systemBars)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "단어 목록",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    modifier = Modifier.weight(1f),
                )
                Text("${session.cards.size}개", fontSize = 13.sp, color = Muted)
            }
            HorizontalDivider(color = Line)

            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                itemsIndexed(session.cards) { i, sc ->
                    val current = i == session.index
                    // 일본어 · 히라가나 · 한국어를 한 줄에 늘어놓는다
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (current) AccentSoft else Sheet)
                            .clickable { onPick(i) }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            sc.card.jp,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (current) Accent else Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (sc.card.kana.isNotEmpty()) {
                            Text(
                                sc.card.kana,
                                fontSize = 12.5.sp,
                                color = Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            sc.card.ko,
                            fontSize = 12.5.sp,
                            color = Ink.copy(alpha = .75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // 별을 누르면 북마크를 켜고 끈다. (줄을 눌러 이동하는 것과 따로 받는다)
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .clickable(onClickLabel = if (sc.card.bookmarked) "북마크 해제" else "북마크") {
                                    onToggleBookmark(i)
                                }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (sc.card.bookmarked) "★" else "☆",
                                fontSize = 20.sp,
                                color = if (sc.card.bookmarked) Gold else StarOff,
                            )
                        }
                    }
                    HorizontalDivider(color = Line.copy(alpha = .6f))
                }
            }
        }
    }
}

/** 현재 위치(`3 / 20`)와, 누르거나 끌어 원하는 위치로 건너뛰는 진행 막대. [trailing] 은 오른쪽 끝에 붙이는 보조 문구. */
@Composable
internal fun Progress(position: Int, total: Int, trailing: String?, onSeek: (Int) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var barWidth by remember { mutableIntStateOf(0) }

    val fraction by animateFloatAsState(
        targetValue = position.toFloat() / total,
        // 끄는 동안에는 손가락을 그대로 따라오게 한다.
        animationSpec = if (dragging) snap() else tween(200),
        label = "progress",
    )

    val knobSize = if (dragging) 18.dp else 13.dp
    val knobPx = with(LocalDensity.current) { knobSize.toPx() }

    Column {
        // 카드 높이를 줄이지 않도록 진행 표시와 같은 줄에 둔다.
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$position / $total", fontSize = 13.sp, color = Muted)
            if (trailing != null) Text(trailing, fontSize = 12.5.sp, color = StarOff)
        }

        // 막대 자체는 얇지만, 손가락으로 잡을 수 있게 여백까지 포함해 터치를 받는다.
        Box(
            Modifier
                .fillMaxWidth()
                .height(22.dp)
                .onSizeChanged { barWidth = it.width }
                .pointerInput(total) {
                    detectTapGestures { offset -> onSeek(indexAt(offset.x, size.width, total)) }
                }
                .pointerInput(total) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            onSeek(indexAt(offset.x, size.width, total))
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ -> onSeek(indexAt(change.position.x, size.width, total)) }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (dragging) 6.dp else 4.dp)
                    .clip(CircleShape)
                    .background(Line),
            ) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Accent))
            }

            // 끌 수 있다는 표시. 채워진 끝을 가운데로 잡되, 양 끝에서는 막대에 딱 붙인다.
            Box(
                Modifier
                    .offset {
                        val x = barWidth * fraction - knobPx / 2
                        IntOffset(x.coerceIn(0f, (barWidth - knobPx).coerceAtLeast(0f)).roundToInt(), 0)
                    }
                    .size(knobSize)
                    // 끄는 동안: 흰 테두리 + 회청색 포커스 링
                    .drawBehind {
                        if (dragging) drawCircle(KnobRing, radius = size.minDimension / 2 + 5.dp.toPx())
                    }
                    .clip(CircleShape)
                    .background(Marker)
                    .then(if (dragging) Modifier.border(2.dp, Color.White, CircleShape) else Modifier),
            )
        }
    }
}

/** 막대 위 x 좌표 → 카드 번호 */
private fun indexAt(x: Float, width: Int, total: Int): Int {
    if (width <= 0) return 0
    return ((x / width) * total).toInt().coerceIn(0, total - 1)
}

@Composable
private fun Flashcard(
    card: Card,
    flipped: Boolean,
    onFlip: () -> Unit,
    onSwipe: (Int) -> Unit,
    /** 앞면 오른쪽 위 편집 버튼. null 이면 보이지 않는다. 카드와 함께 움직이고, 뒷면에서는 보이지 않는다. */
    onEdit: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(500, easing = CubicBezierEasing(.4f, .1f, .2f, 1f)),
        label = "flip",
    )

    // 좌우 스와이프: 카드가 손가락을 따라오다가, 충분히 밀거나 빠르게 튕기면 넘어간다.
    val scope = rememberCoroutineScope()
    val swipeX = remember { Animatable(0f) }
    val currentOnSwipe by rememberUpdatedState(onSwipe)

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
                        // 왼쪽으로 밀면 다음, 오른쪽으로 밀면 이전 카드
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
                                // 새 카드는 반대쪽에서 들어온다.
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
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFlip,
                ),
        ) {
            // 절반을 넘어가면 뒷면을 보여 준다. (뒷면은 다시 뒤집어 글자가 거울처럼 보이지 않게 한다)
            if (rotation <= 90f) {
                Box(Modifier.fillMaxSize()) {
                    FrontFace(card)
                    if (onEdit != null) {
                        EditCardButton(onEdit, Modifier.align(Alignment.TopEnd).padding(12.dp))
                    }
                }
            } else {
                Box(Modifier.graphicsLayer { rotationY = 180f }) { BackFace(card) }
            }
        }
    }
}

@Composable
private fun FrontFace(card: Card) {
    Face {
        Text(
            card.jp,
            fontSize = wordSize(card.jp),
            fontWeight = FontWeight.Bold,
            color = Ink,
            textAlign = TextAlign.Center,
            lineHeight = wordSize(card.jp) * 1.15f,
        )

        if (card.exJp.isNotEmpty()) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(FieldBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(card.exJp, fontSize = 15.sp, lineHeight = 25.sp, color = Ink, textAlign = TextAlign.Center)
            }
        }
    }
}

/** 카드 바로 아래의 듣기 버튼 줄. */
@Composable
private fun ListenRow(card: Card, speaker: JapaneseSpeaker) {
    val context = LocalContext.current

    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ListenButton(
            text = "🔊 단어 듣기",
            active = speaker.speaking == SpeechTarget.WORD,
            modifier = Modifier.weight(1f),
        ) {
            if (!speaker.japaneseAvailable) context.toastNoVoice()
            else speaker.speak(firstReading(card.kana).ifEmpty { card.jp }, SpeechTarget.WORD, 0.9f)
        }

        // 예문이 없어도 자리는 지킨다. (버튼 위치가 카드마다 달라지지 않게)
        ListenButton(
            text = "🔊 예문 듣기",
            active = speaker.speaking == SpeechTarget.SENTENCE,
            enabled = card.hasExample,
            modifier = Modifier.weight(1f),
        ) {
            if (!speaker.japaneseAvailable) context.toastNoVoice()
            else speaker.speak(card.exKana.ifEmpty { card.exJp }, SpeechTarget.SENTENCE, 0.85f)
        }
    }
}

/** 재생 중이면 강조하고, 비활성이면 흐리게 보여 준다. */
@Composable
internal fun ListenButton(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (active) AccentSoft else Paper,
        border = BorderStroke(1.dp, if (active) Accent else Line),
        modifier = modifier.alpha(if (enabled) 1f else .4f),
    ) {
        Text(
            text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Accent else Muted,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        )
    }
}

@Composable
private fun BackFace(card: Card) {
    Face {
        Text(
            card.kana.ifEmpty { "—" },
            fontSize = 34.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            card.ko.ifEmpty { "—" },
            fontSize = 20.sp,
            lineHeight = 28.sp,
            color = Muted,
            textAlign = TextAlign.Center,
        )

        if (card.exKana.isNotEmpty() || card.exKo.isNotEmpty()) {
            Box(Modifier.width(44.dp).height(1.dp).background(Line))
        }
        if (card.exKana.isNotEmpty()) {
            Text(card.exKana, fontSize = 15.sp, lineHeight = 25.sp, color = Ink, textAlign = TextAlign.Center)
        }
        if (card.exKo.isNotEmpty()) {
            Text(card.exKo, fontSize = 14.sp, lineHeight = 23.sp, color = Muted, textAlign = TextAlign.Center)
        }
    }
}

/** 카드 한 면의 공통 배치: 가운데 정렬 + 내용이 길면 스크롤. */
@Composable
private fun Face(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            content = content,
        )
    }
}

/** 플래시 카드 오른쪽 위의 정사각형 편집 버튼. */
@Composable
private fun EditCardButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = Paper,
        border = BorderStroke(1.dp, Line),
        modifier = modifier.size(40.dp).semantics { contentDescription = "단어 수정" },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("✎", fontSize = 18.sp, color = Muted)
        }
    }
}

@Composable
internal fun BookmarkButton(on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = Paper,
        border = BorderStroke(1.dp, if (on) Gold else Line),
        modifier = modifier,
    ) {
        Text(
            if (on) "★ 북마크" else "☆ 북마크",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (on) Gold else Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        )
    }
}

/** 하단의 [암기] 버튼. 누르면 범위 지정 바를 열고 닫는다. 바가 열려 있으면 강조한다. */
@Composable
private fun MemorizeButton(enabled: Boolean, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val on = enabled && active
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (on) AccentSoft else Paper,
        border = BorderStroke(1.dp, if (on) Accent else Line),
        modifier = modifier.alpha(if (enabled) 1f else .4f),
    ) {
        Text(
            "📖 암기",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (on) Accent else Muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
        )
    }
}

/** [암기] 범위 지정 바. 몇 번부터 몇 번까지 입력 시험을 볼지 정한다. */
@Composable
private fun StudyRangeBar(
    size: Int,
    range: IntRange,
    questionCount: Int,
    onRangeChange: (IntRange) -> Unit,
    onStart: () -> Unit,
) {
    val enabled = questionCount > 0
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Sheet,
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp)) {
            Text(
                "암기 범위  ${range.first + 1}번 ~ ${range.last + 1}번",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
            RangeBar(size, range, onRangeChange)
            Row(
                Modifier.fillMaxWidth(),
                // 바는 [암기] 버튼을 다시 누르거나 뒤로 가기로 닫는다.
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onStart,
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    color = if (enabled) Accent else Line,
                ) {
                    Text(
                        if (enabled) "시험 시작 · ${questionCount}문제" else "낼 문제가 없습니다",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) OnAccent else Muted,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

/** 글자 수에 따라 단어 크기를 줄인다. (웹의 clamp() 자리) */
private fun wordSize(word: String) = when {
    word.length <= 4 -> 56.sp
    word.length <= 8 -> 40.sp
    word.length <= 14 -> 30.sp
    else -> 24.sp
}

internal fun Context.toastNoVoice() {
    Toast.makeText(this, "이 기기에서는 일본어 음성을 사용할 수 없습니다.", Toast.LENGTH_SHORT).show()
}
