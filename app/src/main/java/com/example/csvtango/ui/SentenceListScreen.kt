package com.example.csvtango.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.csvtango.data.Sentence
import com.example.csvtango.data.SentenceJson
import com.example.csvtango.data.SentenceSet
import com.example.csvtango.data.formatDate
import com.example.csvtango.ui.theme.Accent
import com.example.csvtango.ui.theme.FieldBg
import com.example.csvtango.ui.theme.Ink
import com.example.csvtango.ui.theme.Line
import com.example.csvtango.ui.theme.Muted
import com.example.csvtango.ui.theme.OkBg
import com.example.csvtango.ui.theme.OkInk
import com.example.csvtango.ui.theme.Paper
import com.example.csvtango.ui.theme.Sheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

/** 문장 암기: 문장 세트 목록. 세트를 누르면 한 문장씩 보는 화면으로 간다. */
@Composable
fun SentenceListScreen(
    sets: List<SentenceSet>,
    bookmarkCount: Int,
    editing: Boolean,
    onBack: () -> Unit,
    onOpen: (SentenceSet) -> Unit,
    onOpenBookmarks: () -> Unit,
    onClearBookmarks: () -> Unit,
    onAddJson: () -> Unit,
    onToggleEdit: () -> Unit,
    onMove: (SentenceSet, Int) -> Unit,
    onRename: (SentenceSet, String) -> Unit,
    onDelete: (SentenceSet) -> Unit,
) {
    var pendingRename by remember { mutableStateOf<SentenceSet?>(null) }
    var pendingDelete by remember { mutableStateOf<SentenceSet?>(null) }
    var confirmClearBookmarks by remember { mutableStateOf(false) }

    // 편집 중에 세트를 꾹 눌러 끌면 순서를 바꾼다.
    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState)
    val keys = sets.map { it.id }

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(onBack)
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("문장 암기", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text("文章", fontSize = 12.sp, color = Muted)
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
                        Text("편집 중", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Accent)
                    } else {
                        Box(Modifier)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!editing) PrimaryButton("+ json", onAddJson, color = OkInk)
                        if (sets.isNotEmpty()) GhostButton(if (editing) "완료" else "편집", onToggleEdit)
                    }
                }
            }

            // [+ json]·[편집] 바로 아래, 세트 목록 위에 북마크 모음을 둔다.
            if (sets.isNotEmpty() && !editing) {
                item(key = "bookmarks") {
                    BookmarkRow(
                        count = bookmarkCount,
                        onClick = onOpenBookmarks,
                        onClearAll = { confirmClearBookmarks = true },
                        unit = "문장",
                    )
                }
            }

            if (sets.isEmpty()) {
                item { EmptySentences() }
            }

            itemsIndexed(sets, key = { _, set -> set.id }) { index, set ->
                SentenceSetItem(
                    set = set,
                    editing = editing,
                    canMoveUp = index > 0,
                    canMoveDown = index < sets.lastIndex,
                    onClick = { onOpen(set) },
                    onMove = { delta -> onMove(set, delta) },
                    onRename = { pendingRename = set },
                    onDelete = { pendingDelete = set },
                    modifier = Modifier
                        .animateItem(placementSpec = if (reorder.isDragging(set.id)) null else spring())
                        .reorderable(reorder, set.id, enabled = editing, groupKeys = keys) { delta ->
                            onMove(set, delta)
                        },
                )
            }

            item { Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) }
        }
    }

    pendingRename?.let { set ->
        NameDialog(
            title = "세트 이름 변경",
            initial = set.name,
            onDismiss = { pendingRename = null },
            onConfirm = { name -> onRename(set, name); pendingRename = null },
        )
    }

    if (confirmClearBookmarks) {
        AlertDialog(
            onDismissRequest = { confirmClearBookmarks = false },
            title = { Text("북마크 전체 삭제") },
            text = { Text("북마크한 문장 ${bookmarkCount}개를 모두 해제할까요? 문장 세트는 그대로 남습니다.") },
            confirmButton = {
                TextButton(onClick = { onClearBookmarks(); confirmClearBookmarks = false }) {
                    Text("전체 삭제", color = Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearBookmarks = false }) { Text("취소", color = Muted) }
            },
            containerColor = Sheet,
        )
    }

    pendingDelete?.let { set ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("세트 삭제") },
            text = { Text("\"${set.name}\" 세트의 문장 ${set.sentences.size}개를 삭제할까요?") },
            confirmButton = {
                TextButton(onClick = { onDelete(set); pendingDelete = null }) { Text("삭제", color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("취소", color = Muted) }
            },
            containerColor = Sheet,
        )
    }
}

@Composable
private fun SentenceSetItem(
    set: SentenceSet,
    editing: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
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
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (editing) 4.dp else 14.dp),
        ) {
            if (editing) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconAction("▲", "위로", enabled = canMoveUp) { onMove(-1) }
                    IconAction("▼", "아래로", enabled = canMoveDown) { onMove(1) }
                }
            } else {
                Badge(text = "文", background = OkBg, tint = OkInk)
            }

            Column(Modifier.weight(1f)) {
                Text(
                    set.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "문장 ${set.sentences.size}개 · ${formatDate(set.createdAt)}",
                    fontSize = 12.5.sp,
                    color = Muted,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }

            if (editing) {
                IconAction("✎", "세트 이름 변경", onClick = onRename)
                IconAction("✕", "세트 삭제", onClick = onDelete)
            } else {
                Text("›", fontSize = 22.sp, color = Muted, modifier = Modifier.padding(end = 8.dp))
            }
        }
    }
}

@Composable
private fun EmptySentences() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("📝", fontSize = 40.sp)
        Text(
            "아직 등록된 문장 세트가 없습니다.",
            fontSize = 15.sp,
            color = Ink,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "위의 [+ json]으로 첫 문장 세트를 만들어 보세요.",
            fontSize = 14.sp,
            color = Muted,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** JSON 파일에 붙는 MIME 타입이 제공자마다 달라 넉넉히 받는다. */
private val JSON_MIME_TYPES = arrayOf(
    "application/json",
    "text/json",
    "text/plain",
    "application/octet-stream",
)

/** JSON 파일 하나를 골라 문장 세트 하나로 저장한다. */
@Composable
fun SentenceUploadScreen(
    onBack: () -> Unit,
    onSave: (String, List<Sentence>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    /** 고른 파일에서 읽어 낸 문장. 읽지 못했으면 비어 있다. */
    var sentences by remember { mutableStateOf<List<Sentence>>(emptyList()) }
    var status by remember { mutableStateOf<Status?>(null) }
    var saved by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        fileName = context.displayName(uri)
        sentences = emptyList()
        status = null

        // 고르자마자 읽어서, 파일에 든 세트 이름(없으면 파일 이름)을 제목 기본값으로 채워 준다.
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri).use { stream ->
                        SentenceJson.read(requireNotNull(stream) { "파일을 열 수 없습니다" }.readBytes())
                    }
                }
            }
            val parsed = result.getOrNull()
            status = when {
                parsed == null -> {
                    val error = result.exceptionOrNull()
                    Status(
                        if (error is JSONException) "문장 JSON 형식이 아닙니다: ${error.message}"
                        else "파일을 읽지 못했습니다: ${error?.message}",
                        ok = false,
                    )
                }

                parsed.sentences.isEmpty() -> Status(
                    "문장을 찾지 못했습니다. \"japanese\" 가 들어 있는 문장이 있는지 확인해 주세요.",
                    ok = false,
                )

                else -> {
                    sentences = parsed.sentences
                    if (title.isBlank()) title = parsed.setName ?: fileName.substringBeforeLast('.')
                    Status("문장 ${parsed.sentences.size}개를 읽었습니다. [저장]을 눌러 주세요.", ok = true)
                }
            }
        }
    }

    val save: () -> Unit = save@{
        val name = title.trim()
        if (name.isEmpty() || sentences.isEmpty() || saved) return@save
        onSave(name, sentences)
        saved = true
        status = Status("문장 ${sentences.size}개를 저장했습니다.", ok = true)
    }

    LaunchedEffect(saved) {
        if (saved) {
            delay(600)
            onBack()
        }
    }

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(onBack)
            Text("JSON 추가", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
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
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("JSON 파일", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted)
                        FilePickerBox(fileName, placeholder = "JSON 파일 선택…") { picker.launch(JSON_MIME_TYPES) }
                        Text(
                            "{ \"set\": \"세트명\", \"sentences\": [{ \"japanese\", \"hiragana\", \"korean\", " +
                                "\"words\": [...], \"grammar\": [...] }] }",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Muted,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("세트 이름", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted)
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = { Text("예: N3 문장 01", color = Muted) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Sheet,
                                unfocusedContainerColor = FieldBg,
                                focusedBorderColor = Accent,
                                unfocusedBorderColor = Line,
                                cursorColor = Accent,
                                focusedTextColor = Ink,
                                unfocusedTextColor = Ink,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    status?.let { StatusBox(it) }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    ) {
                        GhostButton("취소", onBack)
                        PrimaryButton("저장", save)
                    }
                }
            }
        }
    }
}
