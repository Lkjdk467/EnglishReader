package com.example.englishreader.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** 可点词的文本：轻点英文单词触发查词，长按仍然交给系统选择复制。 */
@Composable
internal fun LookupText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    lineHeight: TextUnit = 26.sp,
    onWordClick: (String) -> Unit,
) {
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    SelectionContainer {
        Text(
            text = text,
            style = style,
            lineHeight = lineHeight,
            modifier = modifier
                .fillMaxWidth()
                .pointerInput(text) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        // 长按交给 SelectionContainer 做选择复制，这里只处理轻点。
                        if (up.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis) {
                            return@awaitEachGesture
                        }
                        up.consume()
                        val result = layout ?: return@awaitEachGesture
                        val offset = result.getOffsetForPosition(down.position)
                        val range = wordRangeAt(text, offset) ?: return@awaitEachGesture
                        onWordClick(text.substring(range.first, range.last + 1))
                    }
                },
            onTextLayout = { layout = it },
        )
    }
}
