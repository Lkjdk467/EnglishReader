package com.example.englishreader.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

data class DailyWord(
    val word: String,
    val phonetic: String,
    val meaning: String,
    val example: String,
    val exampleZh: String,
)

val dailyWordCounts = listOf(5, 10, 20)

data class DailyWordsState(
    val dailyCount: Int = DailyWordsStore.DEFAULT_DAILY_COUNT,
    val learnedAll: Set<String> = emptySet(),
    val todayDate: String = "",
    val todayWords: List<String> = emptyList(),
)

private val Context.dailyWordsDataStore by preferencesDataStore(name = "daily_words")

class DailyWordsStore(context: Context) {
    private val dataStore = context.applicationContext.dailyWordsDataStore

    val state: Flow<DailyWordsState> = dataStore.data.map { prefs ->
        DailyWordsState(
            dailyCount = prefs[KEY_DAILY_COUNT]?.takeIf { it in dailyWordCounts }
                ?: DEFAULT_DAILY_COUNT,
            learnedAll = prefs[KEY_LEARNED_ALL].orEmpty(),
            todayDate = prefs[KEY_TODAY_DATE].orEmpty(),
            todayWords = prefs[KEY_TODAY_WORDS].orEmpty()
                .lineSequence()
                .filter { it.isNotBlank() }
                .toList(),
        )
    }

    suspend fun setDailyCount(count: Int) {
        if (count !in dailyWordCounts) return
        dataStore.edit { it[KEY_DAILY_COUNT] = count }
    }

    /** 记录全部学过的单词，之后每天抽词都会跳过它们。 */
    suspend fun markLearned(word: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LEARNED_ALL] = prefs[KEY_LEARNED_ALL].orEmpty() + word
        }
    }

    /**
     * 生成或补足当天的词表。当天已经抽到的词保留在列表中，
     * 这样中途标记已学或调整数量时进度不会跳回；新一天则跳过全部已学词。
     */
    suspend fun ensureToday(date: String, count: Int) {
        dataStore.edit { prefs ->
            val learned = prefs[KEY_LEARNED_ALL].orEmpty()
            val storedDate = prefs[KEY_TODAY_DATE].orEmpty()
            val stored = prefs[KEY_TODAY_WORDS].orEmpty()
                .lineSequence()
                .filter { it.isNotBlank() }
                .toList()
            val kept = if (storedDate == date) stored.take(count) else emptyList()
            val words = kept.toMutableList()

            val start = Math.floorMod(
                LocalDate.parse(date).toEpochDay(),
                dailyWordPool.size.toLong(),
            ).toInt()
            var offset = 0
            while (words.size < count && offset < dailyWordPool.size) {
                val word = dailyWordPool[(start + offset) % dailyWordPool.size].word
                if (word !in learned && word !in words) words.add(word)
                offset++
            }

            val joined = words.joinToString("\n")
            if (storedDate == date && joined == prefs[KEY_TODAY_WORDS].orEmpty()) return@edit
            prefs[KEY_TODAY_DATE] = date
            prefs[KEY_TODAY_WORDS] = joined
        }
    }

    companion object {
        const val DEFAULT_DAILY_COUNT = 5

        private val KEY_DAILY_COUNT = intPreferencesKey("daily_count")
        private val KEY_LEARNED_ALL = stringSetPreferencesKey("learned_all")
        private val KEY_TODAY_DATE = stringPreferencesKey("today_date")
        private val KEY_TODAY_WORDS = stringPreferencesKey("today_words")
    }
}

val dailyWordPool = listOf(
    DailyWord(
        "ability",
        "/əˈbɪləti/",
        "能力",
        "She has the ability to solve difficult problems.",
        "她有解决难题的能力。",
    ),
    DailyWord(
        "achieve",
        "/əˈtʃiːv/",
        "实现；达到",
        "Hard work helps us achieve our goals.",
        "努力帮助我们实现目标。",
    ),
    DailyWord(
        "advice",
        "/ədˈvaɪs/",
        "建议",
        "He gave me some useful advice.",
        "他给了我一些有用的建议。",
    ),
    DailyWord(
        "agree",
        "/əˈɡriː/",
        "同意",
        "I agree with your plan.",
        "我同意你的计划。",
    ),
    DailyWord(
        "allow",
        "/əˈlaʊ/",
        "允许",
        "Please allow me to introduce myself.",
        "请允许我介绍一下自己。",
    ),
    DailyWord(
        "answer",
        "/ˈɑːnsə(r)/",
        "回答",
        "Can you answer this question?",
        "你能回答这个问题吗？",
    ),
    DailyWord(
        "appear",
        "/əˈpɪə(r)/",
        "出现",
        "A rainbow appeared after the rain.",
        "雨后出现了一道彩虹。",
    ),
    DailyWord(
        "arrive",
        "/əˈraɪv/",
        "到达",
        "We arrived at the station on time.",
        "我们准时到达了车站。",
    ),
    DailyWord(
        "become",
        "/bɪˈkʌm/",
        "变成",
        "The weather is becoming colder.",
        "天气变得越来越冷。",
    ),
    DailyWord(
        "believe",
        "/bɪˈliːv/",
        "相信",
        "I believe you can do it.",
        "我相信你能做到。",
    ),
    DailyWord(
        "borrow",
        "/ˈbɒrəʊ/",
        "借入",
        "May I borrow your pen?",
        "我可以借用你的笔吗？",
    ),
    DailyWord(
        "brave",
        "/breɪv/",
        "勇敢的",
        "The brave firefighter saved the child.",
        "勇敢的消防员救了那个孩子。",
    ),
    DailyWord(
        "build",
        "/bɪld/",
        "建造",
        "They plan to build a new bridge.",
        "他们计划建一座新桥。",
    ),
    DailyWord(
        "careful",
        "/ˈkeəfl/",
        "小心的",
        "Be careful when you cross the road.",
        "过马路时要小心。",
    ),
    DailyWord(
        "choose",
        "/tʃuːz/",
        "选择",
        "You can choose any book you like.",
        "你可以选择任何你喜欢的书。",
    ),
    DailyWord(
        "common",
        "/ˈkɒmən/",
        "常见的",
        "Rain is common in this season.",
        "这个季节下雨很常见。",
    ),
    DailyWord(
        "complete",
        "/kəmˈpliːt/",
        "完成",
        "Please complete the form before Friday.",
        "请在周五前填完这张表。",
    ),
    DailyWord(
        "decide",
        "/dɪˈsaɪd/",
        "决定",
        "She decided to study abroad.",
        "她决定出国留学。",
    ),
    DailyWord(
        "develop",
        "/dɪˈveləp/",
        "发展",
        "Reading helps children develop their minds.",
        "阅读有助于孩子发展思维。",
    ),
    DailyWord(
        "different",
        "/ˈdɪfrənt/",
        "不同的",
        "We come from different countries.",
        "我们来自不同的国家。",
    ),
    DailyWord(
        "discover",
        "/dɪˈskʌvə(r)/",
        "发现",
        "Scientists discovered a new planet.",
        "科学家发现了一颗新行星。",
    ),
    DailyWord(
        "enough",
        "/ɪˈnʌf/",
        "足够的",
        "We have enough time to finish the work.",
        "我们有足够的时间完成工作。",
    ),
    DailyWord(
        "environment",
        "/ɪnˈvaɪrənmənt/",
        "环境",
        "We should protect the environment.",
        "我们应该保护环境。",
    ),
    DailyWord(
        "example",
        "/ɪɡˈzɑːmpl/",
        "例子",
        "Please give me an example.",
        "请给我举个例子。",
    ),
    DailyWord(
        "experience",
        "/ɪkˈspɪəriəns/",
        "经验",
        "She has years of teaching experience.",
        "她有多年的教学经验。",
    ),
    DailyWord(
        "explain",
        "/ɪkˈspleɪn/",
        "解释",
        "Could you explain this rule again?",
        "你能再解释一下这条规则吗？",
    ),
    DailyWord(
        "famous",
        "/ˈfeɪməs/",
        "著名的",
        "This city is famous for its food.",
        "这座城市以美食闻名。",
    ),
    DailyWord(
        "future",
        "/ˈfjuːtʃə(r)/",
        "未来",
        "We are planning for the future.",
        "我们正在为未来做规划。",
    ),
    DailyWord(
        "happen",
        "/ˈhæpən/",
        "发生",
        "What happened to your bike?",
        "你的自行车怎么了？",
    ),
    DailyWord(
        "important",
        "/ɪmˈpɔːtnt/",
        "重要的",
        "It is important to sleep well.",
        "睡个好觉很重要。",
    ),
    DailyWord(
        "improve",
        "/ɪmˈpruːv/",
        "提高",
        "Practice will improve your English.",
        "练习会提高你的英语水平。",
    ),
    DailyWord(
        "interest",
        "/ˈɪntrəst/",
        "兴趣",
        "He has a strong interest in music.",
        "他对音乐有浓厚的兴趣。",
    ),
    DailyWord(
        "knowledge",
        "/ˈnɒlɪdʒ/",
        "知识",
        "Books are a source of knowledge.",
        "书籍是知识的来源。",
    ),
    DailyWord(
        "language",
        "/ˈlæŋɡwɪdʒ/",
        "语言",
        "English is a global language.",
        "英语是一门全球性语言。",
    ),
    DailyWord(
        "learn",
        "/lɜːn/",
        "学习",
        "We learn something new every day.",
        "我们每天都能学到新东西。",
    ),
    DailyWord(
        "listen",
        "/ˈlɪsn/",
        "听",
        "Listen carefully to the teacher.",
        "认真听老师讲。",
    ),
    DailyWord(
        "meaning",
        "/ˈmiːnɪŋ/",
        "意思",
        "What is the meaning of this word?",
        "这个单词是什么意思？",
    ),
    DailyWord(
        "mistake",
        "/mɪˈsteɪk/",
        "错误",
        "Everyone makes mistakes sometimes.",
        "每个人有时都会犯错。",
    ),
    DailyWord(
        "moment",
        "/ˈməʊmənt/",
        "时刻",
        "Please wait a moment.",
        "请稍等片刻。",
    ),
    DailyWord(
        "nature",
        "/ˈneɪtʃə(r)/",
        "自然",
        "We enjoy walking in nature.",
        "我们喜欢在大自然中散步。",
    ),
    DailyWord(
        "opportunity",
        "/ˌɒpəˈtjuːnəti/",
        "机会",
        "This is a good opportunity to learn.",
        "这是一个学习的好机会。",
    ),
    DailyWord(
        "practice",
        "/ˈpræktɪs/",
        "练习",
        "Daily practice makes perfect.",
        "每天练习才能熟能生巧。",
    ),
    DailyWord(
        "prepare",
        "/prɪˈpeə(r)/",
        "准备",
        "We need to prepare for the exam.",
        "我们需要为考试做准备。",
    ),
    DailyWord(
        "problem",
        "/ˈprɒbləm/",
        "问题",
        "Let's solve this problem together.",
        "让我们一起解决这个问题。",
    ),
    DailyWord(
        "remember",
        "/rɪˈmembə(r)/",
        "记得",
        "Remember to bring your notebook.",
        "记得带上你的笔记本。",
    ),
    DailyWord(
        "succeed",
        "/səkˈsiːd/",
        "成功",
        "If you keep trying, you will succeed.",
        "如果你坚持尝试，就会成功。",
    ),
    DailyWord(
        "travel",
        "/ˈtrævl/",
        "旅行",
        "I want to travel around the world.",
        "我想环游世界。",
    ),
    DailyWord(
        "understand",
        "/ˌʌndəˈstænd/",
        "理解",
        "I understand what you mean.",
        "我明白你的意思。",
    ),
    DailyWord(
        "value",
        "/ˈvæljuː/",
        "价值",
        "This old book has great value.",
        "这本旧书很有价值。",
    ),
    DailyWord(
        "welcome",
        "/ˈwelkəm/",
        "欢迎",
        "Welcome to our English club.",
        "欢迎来到我们的英语俱乐部。",
    ),
)
