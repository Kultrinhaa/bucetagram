package com.kultri.bucetagram.data

import org.drinkless.tdlib.TdApi

/**
 * Parses the lightweight markup inserted by the composer toolbar into TDLib formatted text.
 *
 * Supported: `**bold**`, `*italic*`, `__underline__`, `~~strikethrough~~`,
 * `||spoiler||`, `` `code` `` and `> quote` at the start of a line.
 * Markers can be nested, except inside inline code.
 */
object MessageMarkup {
    private data class Marker(val token: String, val style: Style)

    private enum class Style {
        Bold,
        Italic,
        Underline,
        Strikethrough,
        Spoiler,
        Code,
    }

    private val markers = listOf(
        Marker("**", Style.Bold),
        Marker("__", Style.Underline),
        Marker("~~", Style.Strikethrough),
        Marker("||", Style.Spoiler),
        Marker("*", Style.Italic),
        Marker("`", Style.Code),
    )

    fun parse(text: String): TdApi.FormattedText {
        val output = StringBuilder()
        val entities = mutableListOf<TdApi.TextEntity>()
        val lines = text.split('\n')
        lines.forEachIndexed { index, line ->
            val quoteIndex = line.indexOfFirst { !it.isWhitespace() }
            if (quoteIndex >= 0 && line[quoteIndex] == '>') {
                var contentStart = quoteIndex + 1
                if (contentStart < line.length && line[contentStart] == ' ') {
                    contentStart++
                }
                val entityStart = output.length
                parseInline(line, contentStart, line.length, output, entities)
                if (output.length > entityStart) {
                    entities += TdApi.TextEntity(
                        entityStart,
                        output.length - entityStart,
                        TdApi.TextEntityTypeBlockQuote(),
                    )
                }
            } else {
                parseInline(line, 0, line.length, output, entities)
            }
            if (index != lines.lastIndex) {
                output.append('\n')
            }
        }
        return TdApi.FormattedText(output.toString(), entities.toTypedArray())
    }

    private fun parseInline(
        source: CharSequence,
        start: Int,
        end: Int,
        output: StringBuilder,
        entities: MutableList<TdApi.TextEntity>,
    ) {
        var index = start
        while (index < end) {
            val marker = markers.firstOrNull {
                index + it.token.length <= end && source.startsWith(it.token, index)
            }
            if (marker == null) {
                output.append(source[index])
                index++
                continue
            }
            val contentStart = index + marker.token.length
            val close = findClosing(source, contentStart, end, marker.token)
            if (close < 0) {
                output.append(source[index])
                index++
                continue
            }
            val entityStart = output.length
            if (marker.style == Style.Code) {
                output.appendRange(source, contentStart, close)
            } else {
                parseInline(source, contentStart, close, output, entities)
            }
            val entityEnd = output.length
            if (entityEnd > entityStart) {
                entities += TdApi.TextEntity(
                    entityStart,
                    entityEnd - entityStart,
                    marker.style.toTdApi(),
                )
            }
            index = close + marker.token.length
        }
    }

    private fun findClosing(
        source: CharSequence,
        start: Int,
        end: Int,
        token: String,
    ): Int {
        var index = start
        while (index + token.length <= end) {
            if (source.startsWith(token, index)) {
                return index
            }
            index++
        }
        return -1
    }

    private fun Style.toTdApi(): TdApi.TextEntityType = when (this) {
        Style.Bold -> TdApi.TextEntityTypeBold()
        Style.Italic -> TdApi.TextEntityTypeItalic()
        Style.Underline -> TdApi.TextEntityTypeUnderline()
        Style.Strikethrough -> TdApi.TextEntityTypeStrikethrough()
        Style.Spoiler -> TdApi.TextEntityTypeSpoiler()
        Style.Code -> TdApi.TextEntityTypeCode()
    }
}
