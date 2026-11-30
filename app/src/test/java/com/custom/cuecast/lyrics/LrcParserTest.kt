package com.custom.cuecast.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    private val sampleLrc = """
        [ti:Sample Song]
        [ar:Artist]
        [00:05.00]Primeira frase da estrofe
        [00:10.50]Segunda frase da estrofe
        [00:20.00]Refrão explosivo
    """.trimIndent()

    @Test
    fun testParseValidLrc() {
        val lines = LrcParser.parse(sampleLrc)
        assertEquals(3, lines.size)

        assertEquals(5000L, lines[0].timeMs)
        assertEquals("Primeira frase da estrofe", lines[0].text)

        assertEquals(10500L, lines[1].timeMs)
        assertEquals("Segunda frase da estrofe", lines[1].text)

        assertEquals(20000L, lines[2].timeMs)
        assertEquals("Refrão explosivo", lines[2].text)
    }

    @Test
    fun testEvaluateCueCountdown() {
        val lines = LrcParser.parse(sampleLrc)

        // Em 2000ms: próxima frase é em 5000ms (faltam 3000ms -> dentro da janela de cue de 3s)
        val stateAt2s = LrcParser.evaluateCueState(lines, 2000L, cueWindowMs = 3000L)
        assertTrue(stateAt2s.isInCueCountdown)
        assertEquals(3, stateAt2s.cueSecondsRemaining)
        assertEquals("Primeira frase da estrofe", stateAt2s.nextLine?.text)

        // Em 6000ms: primeira frase ativa, próxima é em 10500ms (faltam 4500ms -> fora do cue de 3s)
        val stateAt6s = LrcParser.evaluateCueState(lines, 6000L, cueWindowMs = 3000L)
        assertFalse(stateAt6s.isInCueCountdown)
        assertEquals("Primeira frase da estrofe", stateAt6s.currentLine?.text)

        // Em 8500ms: primeira frase ainda ativa, faltam 2000ms para a próxima (em 10500ms) -> dentro do cue!
        val stateAt8500ms = LrcParser.evaluateCueState(lines, 8500L, cueWindowMs = 3000L)
        assertTrue(stateAt8500ms.isInCueCountdown)
        assertEquals(2, stateAt8500ms.cueSecondsRemaining)
        assertEquals("Segunda frase da estrofe", stateAt8500ms.nextLine?.text)
    }
}
