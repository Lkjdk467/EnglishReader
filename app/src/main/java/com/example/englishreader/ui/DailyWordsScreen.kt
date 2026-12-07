package com.example.englishreader.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.englishreader.data.DailyWord
import com.example.englishreader.data.DailyWordsState
import com.example.englishreader.data.DailyWordsStore
import com.example.englishreader.data.DictionaryRepository
import com.example.englishreader.data.ReaderSettings
import com.example.englishreader.data.TtsEngine
import com.example.englishreader.data.VocabularyStore
import com.example.englishreader.data.WordExample
import com.example.englishreader.data.WordInfo
import com.example.englishreader.data.dailyWordCounts
import com.example.englishreader.data.dailyWordPool
import com.example.englishreader.tts.Speaker
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dailyDateFormatter = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)

private data class DailyPick(val word: String, val sentence: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyWordsScreen(
    settings: ReaderSettings,
    speaker: Speaker,
    store: DailyWordsStore,
    repository: DictionaryRepository,
    vocabulary: VocabularyStore,
    onBack: () -> Unit,
    onOpenLearned: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by store.state.collectAsState(initial = DailyWordsState())

    val today = LocalDate.now()
    val todayKey = today.toString()
    val wordsByWord = remember { dailyWordPool.associateBy { it.word } }
    val ready = state.todayDate == todayKey
    val words = remember(ready, state.todayWords) {
        if (ready) state.todayWords.mapNotNull { wordsByWord[it] } else emptyList()
    }
    val learnedCount = words.count { it.word in state.learnedAll }
    val exhausted = dailyWordPool.all { it.word in state.learnedAll }

    var favoriteKeys by remember {
        mutableStateOf(vocabulary.all().map { it.word.lowercase(Locale.US) }.toSet())
    }
    var sentenceFavoriteKeys by remember {
        mutableStateOf(vocabulary.sentences().map { it.english.lowercase(Locale.US) }.toSet())
    }
    var picked by remember { mutableStateOf<DailyPick?>(null) }

    LaunchedEffect(todayKey, state.dailyCount) {
        store.ensureToday(todayKey, state.dailyCount)
    }

    BackHandler(onBack = onBack)

    DisposableEffect(Unit) {
        onDispose { speaker.stop() }
    }

    fun speak(word: String) {
        val started = speaker.speak(word, Locale.US, settings) { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
        if (!started && settings.ttsEngine == TtsEngine.SYSTEM) {
            Toast.makeText(context, "语音引擎还没准备好，请稍后再试", Toast.LENGTH_SHORT).show()
        }
    }

    fun markLearned(word: DailyWord) {
        if (word.word in state.learnedAll) return
        scope.launch {
            store.markLearned(word.word)
            Toast.makeText(context, "已标记为已学", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleFavorite(word: DailyWord) {
        val key = word.word.lowercase(Locale.US)
        if (key in favoriteKeys) {
            vocabulary.remove(word.word)
            favoriteKeys = favoriteKeys - key
            Toast.makeText(context, "已从生词本移除", Toast.LENGTH_SHORT).show()
        } else {
            vocabulary.save(word.toWordInfo())
            favoriteKeys = favoriteKeys + key
            Toast.makeText(context, "已收藏到生词本", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleSentenceFavorite(word: DailyWord) {
        val key = word.example.lowercase(Locale.US)
        if (key in sentenceFavoriteKeys) {
            vocabulary.removeSentence(word.example)
            sentenceFavoriteKeys = sentenceFavoriteKeys - key
            Toast.makeText(context, "已取消收藏句子", Toast.LENGTH_SHORT).show()
        } else {
            vocabulary.saveSentence(word.example, word.exampleZh)
            sentenceFavoriteKeys = sentenceFavoriteKeys + key
            Toast.makeText(context, "已收藏句子", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("每日学单词") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenLearned) {
                        Icon(Icons.Filled.Check, contentDescription = "已学单词本")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 520.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                DailyHeader(
                    dateText = today.format(dailyDateFormatter),
                    learned = learnedCount,
                    total = words.size,
                    selectedCount = state.dailyCount,
                    onCountChange = { count -> scope.launch { store.setDailyCount(count) } },
                )
            }
            if (ready && (exhausted || words.isEmpty())) {
                item(key = "finished", span = { GridItemSpan(maxLineSpan) }) {
                    DailyWordsFinishedCard()
                }
            } else {
                items(words, key = { it.word }) { word ->
                    val favorite = word.word.lowercase(Locale.US) in favoriteKeys
                    DailyWordCard(
                        word = word,
                        learned = word.word in state.learnedAll,
                        favorited = favorite,
                        sentenceFavorited = word.example.lowercase(Locale.US) in sentenceFavoriteKeys,
                        onSpeak = { speak(word.word) },
                        onToggleFavorite = { toggleFavorite(word) },
                        onSpeakSentence = { speak(word.example) },
                        onToggleFavoriteSentence = { toggleSentenceFavorite(word) },
                        onMarkLearned = { markLearned(word) },
                        onExampleWordClick = { picked = DailyPick(it, word.example) },
                    )
                }
            }
        }
    }

    val current = picked
    if (current != null) {
        WordSheet(
            word = current.word,
            sentence = current.sentence,
            settings = settings,
            repository = repository,
            speaker = speaker,
            vocabulary = vocabulary,
            onDismiss = {
                picked = null
                favoriteKeys = vocabulary.all().map { it.word.lowercase(Locale.US) }.toSet()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyHeader(
    dateText: String,
    learned: Int,
    total: Int,
    selectedCount: Int,
    onCountChange: (Int) -> Unit,
) {
    val percent = if (total > 0) learned * 100 / total else 0
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(dateText, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "今日已学 $learned/$total 个",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { if (total > 0) learned.toFloat() / total else 0f },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text("每天学习数量", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                dailyWordCounts.forEachIndexed { index, count ->
                    SegmentedButton(
                        selected = selectedCount == count,
                        onClick = { onCountChange(count) },
                        shape = SegmentedButtonDefaults.itemShape(index, dailyWordCounts.size),
                    ) {
                        Text("$count 个")
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyWordsFinishedCard() {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🎉", fontSize = 30.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "今日词库已学完，请等待更新",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${dailyWordPool.size} 个单词已经全部学过，明天再来看看新内容",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DailyWordCard(
    word: DailyWord,
    learned: Boolean,
    favorited: Boolean,
    sentenceFavorited: Boolean,
    onSpeak: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSpeakSentence: () -> Unit,
    onToggleFavoriteSentence: () -> Unit,
    onMarkLearned: () -> Unit,
    onExampleWordClick: (String) -> Unit,
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 480.dp) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(Modifier.weight(0.42f)) {
                        DailyWordHeader(
                            word = word,
                            learned = learned,
                            favorited = favorited,
                            onSpeak = onSpeak,
                            onToggleFavorite = onToggleFavorite,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(word.meaning, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(14.dp))
                        MarkLearnedButton(learned = learned, onMark = onMarkLearned)
                    }
                    DailyExample(
                        word = word,
                        modifier = Modifier.weight(0.58f),
                        sentenceFavorited = sentenceFavorited,
                        onWordClick = onExampleWordClick,
                        onSpeakSentence = onSpeakSentence,
                        onToggleFavoriteSentence = onToggleFavoriteSentence,
                    )
                }
            } else {
                Column(Modifier.padding(16.dp)) {
                    DailyWordHeader(
                        word = word,
                        learned = learned,
                        favorited = favorited,
                        onSpeak = onSpeak,
                        onToggleFavorite = onToggleFavorite,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(word.meaning, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))
                    DailyExample(
                        word = word,
                        sentenceFavorited = sentenceFavorited,
                        onWordClick = onExampleWordClick,
                        onSpeakSentence = onSpeakSentence,
                        onToggleFavoriteSentence = onToggleFavoriteSentence,
                    )
                    Spacer(Modifier.height(12.dp))
                    MarkLearnedButton(learned = learned, onMark = onMarkLearned)
                }
            }
        }
    }
}

@Composable
private fun DailyWordHeader(
    word: DailyWord,
    learned: Boolean,
    favorited: Boolean,
    onSpeak: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = word.word,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onSpeak),
                )
                if (learned) {
                    Text(
                        text = "✓ 已学",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = word.phonetic,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Text(
                text = if (favorited) "★" else "☆",
                fontSize = 20.sp,
                color = if (favorited) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        SpeakIcon(onClick = onSpeak)
    }
}

@Composable
private fun DailyExample(
    word: DailyWord,
    sentenceFavorited: Boolean,
    modifier: Modifier = Modifier,
    onWordClick: (String) -> Unit,
    onSpeakSentence: () -> Unit,
    onToggleFavoriteSentence: () -> Unit,
) {
    Column(modifier) {
        Text(
            text = "例句",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Top) {
            LookupText(
                text = word.example,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                onWordClick = onWordClick,
            )
            Row(
                modifier = Modifier.padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpeakIcon(onClick = onSpeakSentence)
                SentenceFavoriteIcon(
                    favorited = sentenceFavorited,
                    onClick = onToggleFavoriteSentence,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = word.exampleZh,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 收藏例句：点击区域独立，不会触发英文例句上的点词查词。 */
@Composable
private fun SentenceFavoriteIcon(favorited: Boolean, onClick: () -> Unit) {
    val label = if (favorited) "取消收藏句子" else "收藏句子"
    Box(
        modifier = Modifier
            .padding(start = 2.dp)
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (favorited) "★" else "☆",
            fontSize = 20.sp,
            color = if (favorited) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun MarkLearnedButton(learned: Boolean, onMark: () -> Unit) {
    if (learned) {
        OutlinedButton(
            onClick = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("✅ 已学")
        }
    } else {
        FilledTonalButton(
            onClick = onMark,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("✅ 标记为已学")
        }
    }
}

private fun DailyWord.toWordInfo(): WordInfo = WordInfo(
    word = word,
    phoneticGeneral = phonetic.trim('/'),
    translation = meaning,
    examples = listOf(WordExample(example, exampleZh)),
)
