package com.example.englishreader.data

import com.example.englishreader.R

/** 一个国际音标及其代表单词与内置录音。 */
data class Phonetic(
    val symbol: String,
    val word: String,
    val meaning: String,
    val audioRes: Int,
)

/** 元音 20 个：12 个单元音 + 8 个双元音。 */
val vowelPhonetics = listOf(
    Phonetic("/iː/", "see", "看见", R.raw.i_long),
    Phonetic("/ɪ/", "sit", "坐", R.raw.i_short),
    Phonetic("/e/", "bed", "床", R.raw.e),
    Phonetic("/æ/", "cat", "猫", R.raw.ae),
    Phonetic("/ɑː/", "car", "汽车", R.raw.a_long),
    Phonetic("/ɒ/", "hot", "热的", R.raw.o_short),
    Phonetic("/ɔː/", "door", "门", R.raw.o_long),
    Phonetic("/ʊ/", "book", "书", R.raw.u_short),
    Phonetic("/uː/", "food", "食物", R.raw.u_long),
    Phonetic("/ʌ/", "cup", "杯子", R.raw.wedge),
    Phonetic("/ɜː/", "bird", "鸟", R.raw.er_long),
    Phonetic("/ə/", "about", "关于", R.raw.schwa),
    Phonetic("/eɪ/", "day", "天", R.raw.ei),
    Phonetic("/aɪ/", "time", "时间", R.raw.ai),
    Phonetic("/ɔɪ/", "boy", "男孩", R.raw.oi),
    Phonetic("/aʊ/", "now", "现在", R.raw.au),
    Phonetic("/əʊ/", "go", "去", R.raw.ou),
    Phonetic("/ɪə/", "here", "这里", R.raw.ia),
    Phonetic("/eə/", "hair", "头发", R.raw.ea),
    Phonetic("/ʊə/", "tour", "旅行", R.raw.ua),
)

/** 辅音 28 个。 */
val consonantPhonetics = listOf(
    Phonetic("/p/", "pen", "钢笔", R.raw.p),
    Phonetic("/b/", "bag", "包", R.raw.b),
    Phonetic("/t/", "tea", "茶", R.raw.t),
    Phonetic("/d/", "dog", "狗", R.raw.d),
    Phonetic("/k/", "key", "钥匙", R.raw.k),
    Phonetic("/ɡ/", "go", "去", R.raw.g),
    Phonetic("/f/", "five", "五", R.raw.f),
    Phonetic("/v/", "very", "非常", R.raw.v),
    Phonetic("/θ/", "think", "想", R.raw.th),
    Phonetic("/ð/", "this", "这个", R.raw.dh),
    Phonetic("/s/", "sun", "太阳", R.raw.s),
    Phonetic("/z/", "zoo", "动物园", R.raw.z),
    Phonetic("/ʃ/", "she", "她", R.raw.sh),
    Phonetic("/ʒ/", "measure", "测量", R.raw.zh),
    Phonetic("/h/", "hat", "帽子", R.raw.h),
    Phonetic("/tʃ/", "chair", "椅子", R.raw.ch),
    Phonetic("/dʒ/", "job", "工作", R.raw.j),
    Phonetic("/tr/", "tree", "树", R.raw.tr),
    Phonetic("/dr/", "dream", "梦想", R.raw.dr),
    Phonetic("/ts/", "cats", "猫（复数）", R.raw.ts),
    Phonetic("/dz/", "beds", "床（复数）", R.raw.dz),
    Phonetic("/m/", "man", "男人", R.raw.m),
    Phonetic("/n/", "no", "不", R.raw.n),
    Phonetic("/ŋ/", "sing", "唱歌", R.raw.ng),
    Phonetic("/l/", "like", "喜欢", R.raw.l),
    Phonetic("/r/", "red", "红色", R.raw.r),
    Phonetic("/j/", "yes", "是的", R.raw.y),
    Phonetic("/w/", "we", "我们", R.raw.w),
)
