package com.example.csvtango.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.csvtango.data.Card
import com.example.csvtango.data.Topic
import com.example.csvtango.ui.theme.Accent
import com.example.csvtango.ui.theme.FieldBg
import com.example.csvtango.ui.theme.Gold
import com.example.csvtango.ui.theme.Ink
import com.example.csvtango.ui.theme.Line
import com.example.csvtango.ui.theme.Muted
import com.example.csvtango.ui.theme.Paper
import com.example.csvtango.ui.theme.Sheet

/**
 * 개별 단어 암기: 개별 단어 주제 목록.
 * [+ 주제]로 주제를 먼저 만들고, 주제를 누르면 그 주제의 단어 목록으로 가서 단어를 하나씩 추가한다.
 * [편집]을 누르면 편집 모드: ≡ 를 끌어 순서를 바꾸고, ✎ 로 이름을 바꾸고, ✕ 로 지운다.
 * 순서는 [완료](또는 뒤로)에 한꺼번에 저장하고, 이름 변경·삭제는 바로 반영한다.
 */
@Composable
fun SingleWordTopicListScreen(
    topics: List<Topic>,
    onBack: () -> Unit,
    onOpen: (Topic) -> Unit,
    onAdd: (String) -> String?,
    onRename: (Topic, String) -> String?,
    onDelete: (Topic) -> Unit,
    onReorder: (List<String>) -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Topic?>(null) }
    var pendingDelete by remember { mutableStateOf<Topic?>(null) }

    // 편집 모드: 새 순서를 주제 id 들로 들고 있다가 [완료]에 저장한다.
    var draft by remember { mutableStateOf<List<String>?>(null) }
    // 편집 중에 주제를 모두 지웠으면 편집 모드를 끝낸다.
    if (draft != null && topics.isEmpty()) draft = null
    val editing = draft != null
    val byId = topics.associateBy { it.id }
    // 편집 중에 지운 주제는 빼고, 새로 생긴 주제는(있다면) 뒤에 붙인다.
    val shownIds: List<String> = draft?.let { order ->
        order.filter { it in byId } + topics.map { it.id }.filterNot { it in order }
    } ?: topics.map { it.id }
    val finishEditing = {
        if (draft != null) onReorder(shownIds)
        draft = null
    }
    BackHandler(enabled = editing) { finishEditing() }

    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState)

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(if (editing) finishEditing else onBack)
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("개별 단어 암기", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text("単語", fontSize = 12.sp, color = Muted)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (editing) {
                        Text(
                            "편집 중",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Accent,
                            modifier = Modifier.weight(1f),
                        )
                        GhostButton("완료", finishEditing)
                    } else {
                        Text(
                            if (topics.isEmpty()) "" else "주제 ${topics.size}개",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Muted,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton("+ 주제", { adding = true })
                            if (topics.isNotEmpty()) GhostButton("편집", { draft = topics.map { it.id } })
                        }
                    }
                }
            }

            if (topics.isEmpty()) {
                item {
                    EmptyHint(
                        "아직 만든 주제가 없습니다.",
                        "위의 [+ 주제]로 주제를 먼저 만들고, 그 안에 단어를 추가해 보세요.",
                    )
                }
            }

            items(shownIds, key = { it }) { id ->
                val topic = byId[id] ?: return@items
                val moveBy = { delta: Int ->
                    draft = shownIds.let { order ->
                        val from = order.indexOf(id)
                        val to = from + delta
                        if (from < 0 || to !in order.indices) order
                        else order.toMutableList().apply { add(to, removeAt(from)) }
                    }
                }
                SingleWordTopicItem(
                    topic = topic,
                    editing = editing,
                    onClick = { onOpen(topic) },
                    onRename = { renaming = topic },
                    onDelete = { pendingDelete = topic },
                    modifier = Modifier
                        .animateItem(placementSpec = if (reorder.isDragging(id)) null else spring())
                        .reorderable(reorder, id, enabled = editing, groupKeys = shownIds, onMove = moveBy),
                    handleModifier = Modifier.reorderHandle(reorder, id, groupKeys = shownIds, onMove = moveBy),
                )
            }

            item { Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) }
        }
    }

    if (adding) {
        TopicNameDialog(
            title = "주제 추가",
            initial = "",
            confirm = "추가",
            onDismiss = { adding = false },
            onConfirm = { name -> onAdd(name).also { if (it == null) adding = false } },
        )
    }

    renaming?.let { topic ->
        TopicNameDialog(
            title = "주제 이름 변경",
            initial = topic.title,
            confirm = "저장",
            onDismiss = { renaming = null },
            onConfirm = { name -> onRename(topic, name).also { if (it == null) renaming = null } },
        )
    }

    pendingDelete?.let { topic ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("주제 삭제") },
            text = {
                Text(
                    if (topic.cards.isEmpty()) "\"${topic.title}\" 주제를 삭제할까요?"
                    else "\"${topic.title}\" 주제와 그 안의 단어 ${topic.cards.size}개를 모두 삭제할까요?",
                )
            },
            confirmButton = {
                TextButton(onClick = { onDelete(topic); pendingDelete = null }) { Text("삭제", color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("취소", color = Muted) }
            },
            containerColor = Sheet,
        )
    }
}

/**
 * 주제 한 칸. 평소에는 누르면 단어 목록을 연다.
 * 편집 중([editing])에는 ✎ 이름 변경 · ✕ 삭제 · ≡ 순서 손잡이([handleModifier])를 보여 준다.
 */
@Composable
private fun SingleWordTopicItem(
    topic: Topic,
    editing: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = !editing,
        shape = RoundedCornerShape(16.dp),
        color = Sheet,
        border = BorderStroke(1.dp, if (editing) Accent.copy(alpha = .35f) else Line),
        modifier = modifier,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    topic.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val bookmarks = topic.cards.count { it.bookmarked }
                Text(
                    "단어 ${topic.cards.size}개" + if (bookmarks > 0) " · ★ $bookmarks" else "",
                    fontSize = 13.sp,
                    color = Muted,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            if (editing) {
                IconAction("✎", "주제 이름 변경", onClick = onRename)
                IconAction("✕", "주제 삭제", onClick = onDelete)
                Box(
                    handleModifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("≡", fontSize = 24.sp, color = Muted)
                }
            }
        }
    }
}

/** 주제 이름을 적는 대화 상자. [onConfirm] 이 문구를 돌려주면 닫지 않고 그 문구를 보여 준다. */
@Composable
private fun TopicNameDialog(
    title: String,
    initial: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> String?,
) {
    var name by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    placeholder = { Text("예: 음식", color = Muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { StatusBox(Status(it, ok = false)) }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onConfirm(name) }) { Text(confirm, color = Accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소", color = Muted) }
        },
        containerColor = Sheet,
    )
}

/**
 * 개별 단어 주제 하나의 단어 목록.
 * 단어를 누르면 그 단어부터 기존 단어 카드와 같은 학습 화면으로 간다.
 */
@Composable
fun SingleWordListScreen(
    title: String,
    words: List<Card>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onStudy: (Int?) -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    moveTargets: List<Topic>,
    onMove: (Int, Topic) -> Unit,
    onReorder: (List<Int>) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Int?>(null) }
    var pendingMove by remember { mutableStateOf<Int?>(null) }

    // 편집 모드: [편집]을 누르거나 단어를 꾹 누르면 들어간다.
    // 새 순서를 예전 자리(index)들로 들고 있다가 [완료]에 한꺼번에 저장한다.
    var draft by remember { mutableStateOf<List<Int>?>(null) }
    val reordering = draft != null
    val finishReorder = {
        draft?.let(onReorder)
        draft = null
    }
    // 편집 중에 [index] 단어가 목록에서 빠지면(삭제·다른 주제로 이동) 순서에서도 빼고 뒤 자리들을 당긴다.
    val dropFromDraft = { index: Int ->
        draft = draft?.filter { it != index }?.map { if (it > index) it - 1 else it }
    }
    // 편집 중에 단어 수정 화면으로 갈 때는 지금까지 바꾼 순서를 먼저 저장하고, 새 자리로 연다.
    val editWord = { index: Int ->
        val order = draft
        if (order != null) {
            onReorder(order)
            draft = null
            onEdit(order.indexOf(index))
        } else {
            onEdit(index)
        }
    }
    // 순서 변경 중에 단어 수가 바뀌면(다른 곳에서 지워지는 등) 그 순서는 버린다.
    // 편집 중에 단어를 모두 지웠거나 옮겼으면 편집 모드를 끝낸다.
    if (draft != null && (draft?.size != words.size || words.isEmpty())) draft = null
    BackHandler(enabled = reordering) { finishReorder() }

    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState)
    val shown: List<Int> = draft ?: words.indices.toList()

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(if (reordering) finishReorder else onBack)
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text("개별 단어", fontSize = 12.sp, color = Muted)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (reordering) {
                        Text(
                            "편집 중",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Accent,
                            modifier = Modifier.weight(1f),
                        )
                        GhostButton("완료", finishReorder)
                    } else {
                        Text(
                            if (words.isEmpty()) "" else "단어 ${words.size}개",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Muted,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton("+ 추가", onAdd)
                            if (words.isNotEmpty()) GhostButton("편집", { draft = words.indices.toList() })
                        }
                    }
                }
            }

            if (words.isEmpty()) {
                item {
                    EmptyHint(
                        "아직 추가한 단어가 없습니다.",
                        "위의 [+ 추가]로 단어를 하나씩 넣어 보세요.",
                    )
                }
            }

            // key 는 저장된 자리(index). 순서 변경 중에는 새 순서로 늘어놓아도 같은 key 를 쓴다.
            items(shown, key = { it }) { index ->
                val card = words.getOrNull(index) ?: return@items
                val moveBy = { delta: Int ->
                    draft = draft?.let { order ->
                        val from = order.indexOf(index)
                        val to = from + delta
                        if (from < 0 || to !in order.indices) order
                        else order.toMutableList().apply { add(to, removeAt(from)) }
                    }
                }
                SingleWordItem(
                    card = card,
                    reordering = reordering,
                    onClick = { onStudy(index) },
                    onLongClick = { draft = words.indices.toList() },
                    onEdit = { editWord(index) },
                    onMove = { pendingMove = index },
                    onDelete = { pendingDelete = index },
                    modifier = Modifier
                        .animateItem(placementSpec = if (reorder.isDragging(index)) null else spring())
                        .reorderable(reorder, index, enabled = reordering, groupKeys = shown, onMove = moveBy),
                    handleModifier = Modifier.reorderHandle(reorder, index, groupKeys = shown, onMove = moveBy),
                )
            }

            item { Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) }
        }
    }

    pendingDelete?.let { index ->
        val card = words.getOrNull(index)
        if (card == null) {
            pendingDelete = null
            return@let
        }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("단어 삭제") },
            text = { Text("\"${card.jp}\" 단어를 삭제할까요?") },
            confirmButton = {
                TextButton(onClick = { onDelete(index); dropFromDraft(index); pendingDelete = null }) {
                    Text("삭제", color = Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("취소", color = Muted) }
            },
            containerColor = Sheet,
        )
    }

    pendingMove?.let { index ->
        val card = words.getOrNull(index)
        if (card == null) {
            pendingMove = null
            return@let
        }
        AlertDialog(
            onDismissRequest = { pendingMove = null },
            title = { Text("주제 이동") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("\"${card.jp}\" 단어를 옮길 주제를 고르세요.", color = Ink)
                    if (moveTargets.isEmpty()) {
                        Text(
                            "옮길 수 있는 다른 주제가 없습니다. 주제 목록에서 [+ 주제]로 먼저 만들어 주세요.",
                            fontSize = 14.sp,
                            color = Muted,
                        )
                    } else {
                        Column(
                            Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            moveTargets.forEach { target ->
                                Surface(
                                    onClick = { onMove(index, target); dropFromDraft(index); pendingMove = null },
                                    shape = RoundedCornerShape(12.dp),
                                    color = FieldBg,
                                    border = BorderStroke(1.dp, Line),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            target.title,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text("단어 ${target.cards.size}개", fontSize = 13.sp, color = Muted)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingMove = null }) { Text("취소", color = Muted) }
            },
            containerColor = Sheet,
        )
    }
}

/**
 * 단어 한 칸. 누르면 카드 학습, 꾹 누르면 편집 모드로 들어간다.
 * 편집 중에는 ✎ 수정 · ⇄ 이동 · ✕ 삭제와, 끌어 순서를 바꾸는 ≡ 손잡이([handleModifier])를 보여 준다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SingleWordItem(
    card: Card,
    reordering: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = Sheet,
        border = BorderStroke(1.dp, if (reordering) Accent.copy(alpha = .35f) else Line),
        modifier = modifier
            .clip(shape)
            .combinedClickable(
                enabled = !reordering,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        card.jp,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (card.bookmarked) Text("★", fontSize = 14.sp, color = Gold)
                }
                // 히라가나는 일본어 단어 아래 줄에 같은 글자 크기로 둔다.
                if (card.kana != card.jp) {
                    Text(
                        card.kana,
                        fontSize = 18.sp,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    card.ko,
                    fontSize = 14.sp,
                    color = Ink.copy(alpha = .8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            if (reordering) {
                IconAction("✎", "단어 수정", onClick = onEdit)
                IconAction("⇄", "다른 주제로 이동", onClick = onMove)
                IconAction("✕", "단어 삭제", onClick = onDelete)
                Box(
                    handleModifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("≡", fontSize = 24.sp, color = Muted)
                }
            }
        }
    }
}

@Composable
private fun EmptyHint(message: String, hint: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🃏", fontSize = 40.sp)
        Text(
            message,
            fontSize = 15.sp,
            color = Ink,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            hint,
            fontSize = 14.sp,
            color = Muted,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/**
 * 개별 단어 추가: 일본어 단어 / 히라가나 / 한국어 뜻. 히라가나와 뜻은 꼭 적어야 한다. [topicTitle] 주제에 넣는다.
 * [initial] 을 주면 그 단어의 내용을 채운 수정 화면이 되고, 저장 버튼은 [수정]이 된다.
 * [withExample] 이면(CSV 단어) 일본어 문장 / 히라가나 문장 / 문장 한국어 뜻 칸도 보여 준다.
 */
@Composable
fun SingleWordAddScreen(
    topicTitle: String,
    onBack: () -> Unit,
    onSave: (Card) -> Boolean,
    initial: Card? = null,
    withExample: Boolean = false,
) {
    var jp by remember { mutableStateOf(initial?.jp.orEmpty()) }
    var kana by remember { mutableStateOf(initial?.kana.orEmpty()) }
    var ko by remember { mutableStateOf(initial?.ko.orEmpty()) }
    var exJp by remember { mutableStateOf(initial?.exJp.orEmpty()) }
    var exKana by remember { mutableStateOf(initial?.exKana.orEmpty()) }
    var exKo by remember { mutableStateOf(initial?.exKo.orEmpty()) }
    var status by remember { mutableStateOf<Status?>(null) }

    val save: () -> Unit = {
        if (onSave(Card(jp = jp, kana = kana, ko = ko, exJp = exJp, exKana = exKana, exKo = exKo))) {
            onBack()
        } else {
            status = Status("히라가나 단어와 한국어 뜻을 입력해 주세요.", ok = false)
        }
    }

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(onBack)
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(if (initial == null) "단어 추가" else "단어 수정", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(
                    topicTitle,
                    fontSize = 12.sp,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Sheet,
                border = BorderStroke(1.dp, Line),
            ) {
                Column(
                    Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    WordField("일본어 단어", jp, "예: 学校", ImeAction.Next) { jp = it; status = null }
                    WordField("히라가나 단어", kana, "예: がっこう", ImeAction.Next) { kana = it; status = null }
                    WordField("단어 한국어 뜻", ko, "예: 학교", if (withExample) ImeAction.Next else ImeAction.Done) {
                        ko = it; status = null
                    }
                    if (withExample) {
                        WordField("일본어 문장", exJp, "예: 学校に行きます。", ImeAction.Next, singleLine = false) {
                            exJp = it; status = null
                        }
                        WordField("히라가나 문장", exKana, "예: がっこうにいきます。", ImeAction.Next, singleLine = false) {
                            exKana = it; status = null
                        }
                        WordField("문장 한국어 뜻", exKo, "예: 학교에 갑니다.", ImeAction.Done, singleLine = false) {
                            exKo = it; status = null
                        }
                    }

                    status?.let { StatusBox(it) }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    ) {
                        GhostButton("취소", onBack)
                        PrimaryButton(if (initial == null) "저장" else "수정", save)
                    }
                }
            }
        }
    }
}

@Composable
private fun WordField(
    label: String,
    value: String,
    placeholder: String,
    imeAction: ImeAction,
    singleLine: Boolean = true,
    onChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(placeholder, color = Muted) },
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 4,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Sheet,
    unfocusedContainerColor = FieldBg,
    focusedBorderColor = Accent,
    unfocusedBorderColor = Line,
    cursorColor = Accent,
    focusedTextColor = Ink,
    unfocusedTextColor = Ink,
)
