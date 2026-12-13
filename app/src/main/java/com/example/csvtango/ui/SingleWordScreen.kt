package com.example.csvtango.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.csvtango.data.Card
import com.example.csvtango.ui.theme.Accent
import com.example.csvtango.ui.theme.FieldBg
import com.example.csvtango.ui.theme.Gold
import com.example.csvtango.ui.theme.Ink
import com.example.csvtango.ui.theme.Line
import com.example.csvtango.ui.theme.Muted
import com.example.csvtango.ui.theme.Paper
import com.example.csvtango.ui.theme.Sheet

/**
 * 개별 단어 암기: 한 단어씩 추가한 단어 목록.
 * [카드 학습]이나 단어를 누르면 기존 단어 카드와 같은 학습 화면으로 간다.
 */
@Composable
fun SingleWordListScreen(
    words: List<Card>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onStudy: (Int?) -> Unit,
    onDelete: (Int) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(onBack)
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
                    Text(
                        if (words.isEmpty()) "" else "단어 ${words.size}개",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Muted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton("+ 추가", onAdd)
                        if (words.isNotEmpty()) GhostButton("카드 학습", { onStudy(null) })
                    }
                }
            }

            if (words.isEmpty()) {
                item { EmptySingleWords() }
            }

            itemsIndexed(words) { index, card ->
                SingleWordItem(
                    card = card,
                    onClick = { onStudy(index) },
                    onDelete = { pendingDelete = index },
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
                TextButton(onClick = { onDelete(index); pendingDelete = null }) { Text("삭제", color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("취소", color = Muted) }
            },
            containerColor = Sheet,
        )
    }
}

@Composable
private fun SingleWordItem(card: Card, onClick: () -> Unit, onDelete: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Sheet,
        border = BorderStroke(1.dp, Line),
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
                    if (card.kana != card.jp) {
                        Text(card.kana, fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (card.bookmarked) Text("★", fontSize = 14.sp, color = Gold)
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
            IconAction("✕", "단어 삭제", onClick = onDelete)
        }
    }
}

@Composable
private fun EmptySingleWords() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🃏", fontSize = 40.sp)
        Text(
            "아직 추가한 단어가 없습니다.",
            fontSize = 15.sp,
            color = Ink,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "위의 [+ 추가]로 단어를 하나씩 넣어 보세요.",
            fontSize = 14.sp,
            color = Muted,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** 개별 단어 추가: 일본어 단어 / 히라가나 / 한국어 뜻. 히라가나와 뜻은 꼭 적어야 한다. */
@Composable
fun SingleWordAddScreen(
    onBack: () -> Unit,
    onSave: (jp: String, kana: String, ko: String) -> Boolean,
) {
    var jp by remember { mutableStateOf("") }
    var kana by remember { mutableStateOf("") }
    var ko by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<Status?>(null) }

    val save: () -> Unit = {
        if (onSave(jp, kana, ko)) {
            onBack()
        } else {
            status = Status("히라가나 단어와 한국어 뜻을 입력해 주세요.", ok = false)
        }
    }

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(onBack)
            Text("단어 추가", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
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
                    WordField("단어 한국어 뜻", ko, "예: 학교", ImeAction.Done) { ko = it; status = null }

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

@Composable
private fun WordField(
    label: String,
    value: String,
    placeholder: String,
    imeAction: ImeAction,
    onChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(placeholder, color = Muted) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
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
}
