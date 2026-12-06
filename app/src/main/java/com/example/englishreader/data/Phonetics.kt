package com.example.englishreader.data

import java.net.URLEncoder

/** 一个国际音标及其代表单词与录音直链。 */
data class Phonetic(
    val symbol: String,
    val word: String,
    val meaning: String,
    val audioUrl: String,
)

private const val PHONEME_AUDIO_BASE =
    "https://raw.githubusercontent.com/caozi980615-coder/ipa-phonetics/main/ipa-phonemes/"
private const val AFFRICATE_AUDIO_BASE =
    "https://raw.githubusercontent.com/boommanpro/phonetic_symbol_web/main/words-voice/word-consonant_"

/** 录音文件名形如 _aɪ_.mp3，IPA 字符需要百分号编码后再交给播放器。 */
private fun phonemeAudio(name: String): String =
    PHONEME_AUDIO_BASE + URLEncoder.encode("_${name}_.mp3", "UTF-8")

/** /tr/ /dr/ /ts/ /dz/ 不属于标准 44 音素，使用辅音连缀录音。 */
private fun affricateAudio(name: String): String = AFFRICATE_AUDIO_BASE + "$name.mp3"

/** 元音 20 个：12 个单元音 + 8 个双元音。 */
val vowelPhonetics = listOf(
    Phonetic("/iː/", "see", "看见", phonemeAudio("i")),
    Phonetic("/ɪ/", "sit", "坐", phonemeAudio("ɪ")),
    Phonetic("/e/", "bed", "床", phonemeAudio("e")),
    Phonetic("/æ/", "cat", "猫", phonemeAudio("æ")),
    Phonetic("/ɑː/", "car", "汽车", phonemeAudio("ɑ")),
    Phonetic("/ɒ/", "hot", "热的", phonemeAudio("ɒ")),
    Phonetic("/ɔː/", "door", "门", phonemeAudio("ɔ")),
    Phonetic("/ʊ/", "book", "书", phonemeAudio("ʊ")),
    Phonetic("/uː/", "food", "食物", phonemeAudio("u")),
    Phonetic("/ʌ/", "cup", "杯子", phonemeAudio("ʌ")),
    Phonetic("/ɜː/", "bird", "鸟", phonemeAudio("ɜ")),
    Phonetic("/ə/", "about", "关于", phonemeAudio("ə")),
    Phonetic("/eɪ/", "day", "天", phonemeAudio("eɪ")),
    Phonetic("/aɪ/", "time", "时间", phonemeAudio("aɪ")),
    Phonetic("/ɔɪ/", "boy", "男孩", phonemeAudio("ɔɪ")),
    Phonetic("/aʊ/", "now", "现在", phonemeAudio("aʊ")),
    Phonetic("/əʊ/", "go", "去", phonemeAudio("əʊ")),
    Phonetic("/ɪə/", "here", "这里", phonemeAudio("ɪə")),
    Phonetic("/eə/", "hair", "头发", phonemeAudio("eə")),
    Phonetic("/ʊə/", "tour", "旅行", phonemeAudio("ʊə")),
)

/** 辅音 28 个。 */
val consonantPhonetics = listOf(
    Phonetic("/p/", "pen", "钢笔", phonemeAudio("p")),
    Phonetic("/b/", "bag", "包", phonemeAudio("b")),
    Phonetic("/t/", "tea", "茶", phonemeAudio("t")),
    Phonetic("/d/", "dog", "狗", phonemeAudio("d")),
    Phonetic("/k/", "key", "钥匙", phonemeAudio("k")),
    Phonetic("/ɡ/", "go", "去", phonemeAudio("ɡ")),
    Phonetic("/f/", "five", "五", phonemeAudio("f")),
    Phonetic("/v/", "very", "非常", phonemeAudio("v")),
    Phonetic("/θ/", "think", "想", phonemeAudio("θ")),
    Phonetic("/ð/", "this", "这个", phonemeAudio("ð")),
    Phonetic("/s/", "sun", "太阳", phonemeAudio("s")),
    Phonetic("/z/", "zoo", "动物园", phonemeAudio("z")),
    Phonetic("/ʃ/", "she", "她", phonemeAudio("ʃ")),
    Phonetic("/ʒ/", "measure", "测量", phonemeAudio("ʒ")),
    Phonetic("/h/", "hat", "帽子", phonemeAudio("h")),
    Phonetic("/tʃ/", "chair", "椅子", phonemeAudio("tʃ")),
    Phonetic("/dʒ/", "job", "工作", phonemeAudio("dʒ")),
    Phonetic("/tr/", "tree", "树", affricateAudio("tr")),
    Phonetic("/dr/", "dream", "梦想", affricateAudio("dr")),
    Phonetic("/ts/", "cats", "猫（复数）", affricateAudio("ts")),
    Phonetic("/dz/", "beds", "床（复数）", affricateAudio("dz")),
    Phonetic("/m/", "man", "男人", phonemeAudio("m")),
    Phonetic("/n/", "no", "不", phonemeAudio("n")),
    Phonetic("/ŋ/", "sing", "唱歌", phonemeAudio("ŋ")),
    Phonetic("/l/", "like", "喜欢", phonemeAudio("l")),
    Phonetic("/r/", "red", "红色", phonemeAudio("r")),
    Phonetic("/j/", "yes", "是的", phonemeAudio("j")),
    Phonetic("/w/", "we", "我们", phonemeAudio("w")),
)
