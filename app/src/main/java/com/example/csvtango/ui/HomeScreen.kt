package com.example.csvtango.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.csvtango.ui.theme.Accent
import com.example.csvtango.ui.theme.AccentSoft
import com.example.csvtango.ui.theme.Gold
import com.example.csvtango.ui.theme.GoldSoft
import com.example.csvtango.ui.theme.Ink
import com.example.csvtango.ui.theme.Line
import com.example.csvtango.ui.theme.Muted
import com.example.csvtango.ui.theme.OkBg
import com.example.csvtango.ui.theme.OkInk
import com.example.csvtango.ui.theme.Paper
import com.example.csvtango.ui.theme.Sheet

/** 앱 첫 화면. [단어 암기]·[문장 암기], 실선 아래 [단어 시험] 중 하나를 고른다. */
@Composable
fun HomeScreen(
    wordCount: Int,
    hasSentences: Boolean,
    onMemorize: () -> Unit,
    onQuiz: () -> Unit,
    onSentences: () -> Unit,
    onSingleWords: () -> Unit,
) {
    val hasWords = wordCount > 0

    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("日本語勉強", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("일본어 공부", fontSize = 12.sp, color = Muted)
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {

            Column(
                verticalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                Text(
                    "何をしましょうか?",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted,
                    // 줄 높이를 글자 크기에 맞추고 아래 여백을 잘라 아래 줄과 붙인다.
                    style = TextStyle(
                        lineHeight = 15.sp,
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.LastLineBottom,
                        ),
                    ),
                )

                Text(
                    "무엇을 할까요?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Muted.copy(alpha = 0.6f),
                    // 위 여백을 잘라 위 줄과 붙인다.
                    style = TextStyle(
                        lineHeight = 13.sp,
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.FirstLineTop,
                        ),
                    ),
                )
            }

            ModeCard(
                glyph = "📚",
                title = "단어 암기",
                detail = if (hasWords) null else "암기 화면의 [+ csv]로 단어장을 만듭니다",
                onClick = onMemorize,
                compact = true,
            )

            ModeCard(
                glyph = "📝",
                title = "문장 암기",
                detail = if (hasSentences) null else "문장 암기 화면의 [+ json]으로 문장 세트를 만듭니다",
                onClick = onSentences,
                compact = true,
                badgeBackground = OkBg,
                badgeTint = OkInk,
            )

            // 문장 암기 아래, 단어 시험 위를 실선으로 나누고 그 사이에 개별 단어 암기를 둔다.
            HorizontalDivider(Modifier.padding(vertical = 8.dp), thickness = 1.dp, color = Line)

            ModeCard(
                glyph = "🃏",
                title = "개별 단어 암기",
                detail = null,
                onClick = onSingleWords,
                compact = true,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp), thickness = 1.dp, color = Line)

            ModeCard(
                glyph = "✏️",
                title = "단어 시험",
                detail = if (hasWords) null else "먼저 암기 화면의 [+ csv]로 단어장을 추가해 주세요",
                enabled = hasWords,
                onClick = onQuiz,
                compact = true,
                badgeBackground = GoldSoft,
                badgeTint = Gold,
            )
        }
    }
}

/** 시험 종류 선택. */
@Composable
fun QuizMenuScreen(
    topicCount: Int,
    onTopicQuiz: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Paper)) {
        TopBar {
            BackButton(onBack)
            Text("시험", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeCard(
                glyph = "✏️",
                title = "주제 시험",
                detail = "주제 ${topicCount}개",
                onClick = onTopicQuiz,
                badgeBackground = GoldSoft,
                badgeTint = Gold,
            )
        }
    }
}

/** [compact] 이면 홈 화면용으로 높이를 2/3(98dp → 65dp)로 줄인다. 안내 문구가 두 줄이 되면 그만큼만 늘어난다. */
@Composable
private fun ModeCard(
    glyph: String,
    title: String,
    detail: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    badgeBackground: Color = AccentSoft,
    badgeTint: Color = Accent,
    compact: Boolean = false,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = Sheet,
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .alpha(if (enabled) 1f else 0.55f)
                .then(
                    if (compact) Modifier.heightIn(min = 65.dp).padding(horizontal = 20.dp, vertical = 6.dp)
                    else Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(if (compact) 42.dp else 54.dp)
                    .clip(RoundedCornerShape(if (compact) 12.dp else 14.dp))
                    .background(badgeBackground),
                contentAlignment = Alignment.Center,
            ) {
                Text(glyph, fontSize = if (compact) 21.sp else 26.sp, color = badgeTint)
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 3.dp)) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (detail != null) Text(detail, fontSize = 12.5.sp, color = Muted)
            }

            Text("›", fontSize = 26.sp, color = Muted)
        }
    }
}
