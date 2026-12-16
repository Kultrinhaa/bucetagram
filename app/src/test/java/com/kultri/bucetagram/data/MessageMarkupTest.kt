package com.kultri.bucetagram.data

import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageMarkupTest {
    @Test
    fun plainTextHasNoEntities() {
        val result = MessageMarkup.parse("hello world\nsecond line")
        assertEquals("hello world\nsecond line", result.text)
        assertTrue(result.entities.isEmpty())
    }

    @Test
    fun parsesInlineFormatting() {
        val result = MessageMarkup.parse(
            "**bold** *italic* __under__ ~~strike~~ ||spoiler|| `code`",
        )
        assertEquals("bold italic under strike spoiler code", result.text)
        val entities = result.entities
        assertEquals(6, entities.size)
        assertEntity<TdApi.TextEntityTypeBold>(entities[0], offset = 0, length = 4)
        assertEntity<TdApi.TextEntityTypeItalic>(entities[1], offset = 5, length = 6)
        assertEntity<TdApi.TextEntityTypeUnderline>(entities[2], offset = 12, length = 5)
        assertEntity<TdApi.TextEntityTypeStrikethrough>(
            entities[3],
            offset = 18,
            length = 6,
        )
        assertEntity<TdApi.TextEntityTypeSpoiler>(entities[4], offset = 25, length = 7)
        assertEntity<TdApi.TextEntityTypeCode>(entities[5], offset = 33, length = 4)
    }

    @Test
    fun parsesNestedFormatting() {
        val result = MessageMarkup.parse("**bold *italic* end**")
        assertEquals("bold italic end", result.text)
        assertEquals(2, result.entities.size)
        assertEntity<TdApi.TextEntityTypeItalic>(result.entities[0], offset = 5, length = 6)
        assertEntity<TdApi.TextEntityTypeBold>(result.entities[1], offset = 0, length = 15)
    }

    @Test
    fun parsesQuoteLines() {
        val result = MessageMarkup.parse("> quoted\nplain")
        assertEquals("quoted\nplain", result.text)
        assertEquals(1, result.entities.size)
        assertEntity<TdApi.TextEntityTypeBlockQuote>(result.entities[0], offset = 0, length = 6)
    }

    @Test
    fun inlineCodeKeepsNestedMarkersLiteral() {
        val result = MessageMarkup.parse("`a **b**`")
        assertEquals("a **b**", result.text)
        assertEquals(1, result.entities.size)
        assertEntity<TdApi.TextEntityTypeCode>(result.entities[0], offset = 0, length = 7)
    }

    @Test
    fun parsesIndentedQuotesAndNestedFormatting() {
        val result = MessageMarkup.parse("  > **bold** text")
        assertEquals("bold text", result.text)
        assertEquals(2, result.entities.size)
        assertEntity<TdApi.TextEntityTypeBold>(result.entities[0], offset = 0, length = 4)
        assertEntity<TdApi.TextEntityTypeBlockQuote>(
            result.entities[1],
            offset = 0,
            length = 9,
        )

        val emptyQuote = MessageMarkup.parse(">")
        assertEquals("", emptyQuote.text)
        assertTrue(emptyQuote.entities.isEmpty())
    }

    @Test
    fun parsesAdjacentEntitiesWithoutShiftingOffsets() {
        val result = MessageMarkup.parse("**a**`b`~~c~~")
        assertEquals("abc", result.text)
        assertEquals(3, result.entities.size)
        assertEntity<TdApi.TextEntityTypeBold>(result.entities[0], offset = 0, length = 1)
        assertEntity<TdApi.TextEntityTypeCode>(result.entities[1], offset = 1, length = 1)
        assertEntity<TdApi.TextEntityTypeStrikethrough>(
            result.entities[2],
            offset = 2,
            length = 1,
        )
    }

    @Test
    fun emptyMarkerPairProducesNoEntity() {
        val result = MessageMarkup.parse("****")
        assertEquals("", result.text)
        assertTrue(result.entities.isEmpty())
    }

    @Test
    fun leavesUnclosedMarkersAsText() {
        val bold = MessageMarkup.parse("**bold")
        assertEquals("**bold", bold.text)
        assertTrue(bold.entities.isEmpty())

        val code = MessageMarkup.parse("`code")
        assertEquals("`code", code.text)
        assertTrue(code.entities.isEmpty())
    }

    private inline fun <reified T : TdApi.TextEntityType> assertEntity(
        entity: TdApi.TextEntity,
        offset: Int,
        length: Int,
    ) {
        assertEquals(offset, entity.offset)
        assertEquals(length, entity.length)
        assertTrue(entity.type is T)
    }
}
