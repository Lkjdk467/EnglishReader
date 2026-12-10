package com.example.englishreader.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.englishreader.R
import com.example.englishreader.data.DictionaryRepository
import com.example.englishreader.data.ReaderSettings
import com.example.englishreader.data.SavedSentence
import com.example.englishreader.data.TtsEngine
import com.example.englishreader.data.VocabularyStore
import com.example.englishreader.data.WordExample
import com.example.englishreader.data.WordInfo
import com.example.englishreader.data.dailyWordPool
import com.example.englishreader.tts.Speaker
import java.util.Locale

private data class VocabularyPick(val word: String, val sentence: String)

private fun withExample(info: WordInfo): WordInfo {
    if (info.examples.isNotEmpty()) return info
    val daily = dailyWordPool.firstOrNull { it.word.equals(info.word, ignoreCase = true) } ?: return info
    return info.copy(examples = listOf(WordExample(daily.example, daily.exampleZh)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    vocabulary: VocabularyStore,
    settings: ReaderSettings,
    speaker: Speaker,
    repository: DictionaryRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var words by remember { mutableStateOf(vocabulary.all().map(::withExample)) }
    var sentences by remember { mutableStateOf(vocabulary.sentences()) }
    var picked by remember { mutableStateOf<VocabularyPick?>(null) }
    var tab by rememberSaveable { mutableStateOf(0) }

    BackHandler(onBack = onBack)

    DisposableEffect(Unit) {
        onDispose { speaker.stop() }
    }

    fun speak(text: String, locale: Locale) {
        val started = speaker.speak(text, locale, settings) { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
        if (!started && settings.ttsEngine == TtsEngine.SYSTEM) {
            Toast.makeText(context, "语音引擎还没准备好，请稍后再试", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("我的生词本") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
                PrimaryTabRow(selectedTabIndex = tab) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("收藏的单词") },
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("收藏的句子") },
                    )
                }
            }
        },
    ) { padding ->
        if (tab == 0) {
            if (words.isEmpty()) {
                VocabularyEmptyState(
                    text = "生词本还是空的\n阅读或每日学单词时点“☆ 收藏”就会出现在这里",
                    modifier = Modifier.padding(padding),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 24.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(words, key = { it.word.lowercase(Locale.US) }) { info ->
                        VocabularyCard(
                            info = info,
                            onSpeak = ::speak,
                            onLookup = { word, sentence -> picked = VocabularyPick(word, sentence) },
                            onRemove = {
                                vocabulary.remove(info.word)
                                words = vocabulary.all().map(::withExample)
                            },
                        )
                    }
                }
            }
        } else {
            if (sentences.isEmpty()) {
                VocabularyEmptyState(
                    text = "还没有收藏句子\n在每日学单词的例句或长句译文旁点“☆”就会出现在这里",
                    modifier = Modifier.padding(padding),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 24.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(sentences, key = { it.english.lowercase(Locale.US) }) { sentence ->
                        SentenceCard(
                            sentence = sentence,
                            onSpeak = { speak(sentence.english, Locale.US) },
                            onWordLookup = { word -> picked = VocabularyPick(word, sentence.english) },
                            onRemove = {
                                vocabulary.removeSentence(sentence.english)
                                sentences = vocabulary.sentences()
                            },
                        )
                    }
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
                words = vocabulary.all().map(::withExample)
                sentences = vocabulary.sentences()
            },
        )
    }
}

@Composable
private fun VocabularyEmptyState(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            lineHeight = 26.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

@Composable
private fun VocabularyCard(
    info: WordInfo,
    onSpeak: (String, Locale) -> Unit,
    onLookup: (String, String) -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = info.word,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val phonetic = listOfNotNull(
                        info.phoneticUk?.let { "英 /${it.trim('/')}/" },
                        info.phoneticUs?.let { "美 /${it.trim('/')}/" },
                    ).ifEmpty {
                        listOfNotNull(info.phoneticGeneral?.let { "/${it.trim('/')}/" })
                    }
                    if (phonetic.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = phonetic.joinToString("   "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SpeakIcon { onSpeak(info.word, Locale.US) }
                TextButton(onClick = onRemove) {
                    Text("删除")
                }
            }
            if (!info.translation.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = info.translation,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            val example = info.examples.firstOrNull()
            if (example != null) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "例句",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        LookupText(
                            text = example.english,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,
                            onWordClick = { word -> onLookup(word, example.english) },
                        )
                        if (!example.chinese.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = example.chinese,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    SpeakIcon { onSpeak(example.english, Locale.US) }
                }
            }
        }
    }
}

@Composable
private fun SentenceCard(
    sentence: SavedSentence,
    onSpeak: () -> Unit,
    onWordLookup: (String) -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSpeak)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "点击朗读整句",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_volume_up),
                    contentDescription = "朗读整句",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            LookupText(
                text = sentence.english,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 24.sp,
                onWordClick = onWordLookup,
            )
            if (!sentence.chinese.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = sentence.chinese,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onRemove,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("删除")
            }
        }
    }
}
