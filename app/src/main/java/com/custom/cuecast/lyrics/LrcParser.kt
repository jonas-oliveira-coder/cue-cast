package com.custom.cuecast.lyrics

import com.custom.cuecast.model.CueState
import com.custom.cuecast.model.LyricLine
import java.util.regex.Pattern

/**
 * Parser para formato padrão .LRC (Lyrics) com suporte a tags [mm:ss.xx] ou [mm:ss:xx].
 * Inclui cálculo dinâmico de avisos de entrada (Cues / Countdown) para o fone In-Ear.
 */
object LrcParser {

    private val TIME_TAG_PATTERN = Pattern.compile("\\[(\\d{2,}):(\\d{2})(?:[.:](\\d{2,3}))?\\]")

    /**
     * Faz o parse de uma string LRC e retorna as linhas ordenadas cronologicamente.
     */
    fun parse(lrcContent: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()

        lrcContent.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("[ti:") || trimmed.startsWith("[ar:") ||
                trimmed.startsWith("[al:") || trimmed.startsWith("[by:") || trimmed.startsWith("[offset:")) {
                return@forEach
            }

            val matcher = TIME_TAG_PATTERN.matcher(trimmed)
            val timestamps = mutableListOf<Long>()
            var lastMatchEnd = 0

            while (matcher.find()) {
                val min = matcher.group(1)?.toLongOrNull() ?: 0L
                val sec = matcher.group(2)?.toLongOrNull() ?: 0L
                val fracStr = matcher.group(3) ?: "0"
                val millis = when (fracStr.length) {
                    1 -> fracStr.toLong() * 100
                    2 -> fracStr.toLong() * 10
                    else -> fracStr.take(3).toLong()
                }

                val totalMs = (min * 60 + sec) * 1000 + millis
                timestamps.add(totalMs)
                lastMatchEnd = matcher.end()
            }

            if (timestamps.isNotEmpty()) {
                val text = trimmed.substring(lastMatchEnd).trim()
                for (ts in timestamps) {
                    lines.add(LyricLine(timeMs = ts, text = text))
                }
            }
        }

        // Ordena cronologicamente
        return lines.sortedBy { it.timeMs }
    }

    /**
     * Calcula o estado do Cue (contagem de entrada e letra atual) dado a posição atual em ms.
     * @param lines Lista de letras ordenada.
     * @param currentPositionMs Posição atual da reprodução.
     * @param cueWindowMs Janela de contagem regressiva prévia (ex: 3000ms = 3 segundos antes da entrada).
     */
    fun evaluateCueState(
        lines: List<LyricLine>,
        currentPositionMs: Long,
        cueWindowMs: Long = 3000L
    ): CueState {
        if (lines.isEmpty()) return CueState()

        // Encontra o índice da linha atual
        var currentIndex = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= currentPositionMs) {
                currentIndex = i
            } else {
                break
            }
        }

        val nextIndex = currentIndex + 1
        val currentLine = if (currentIndex in lines.indices) lines[currentIndex] else null
        val nextLine = if (nextIndex in lines.indices) lines[nextIndex] else null

        // Verifica se estamos na janela de contagem regressiva para a próxima linha
        if (nextLine != null) {
            val timeUntilNext = nextLine.timeMs - currentPositionMs
            if (timeUntilNext in 1..cueWindowMs) {
                val secondsRemaining = ((timeUntilNext + 999) / 1000).toInt()
                val progress = 1f - (timeUntilNext.toFloat() / cueWindowMs.toFloat()).coerceIn(0f, 1f)
                return CueState(
                    currentLineIndex = currentIndex,
                    currentLine = currentLine,
                    nextLine = nextLine,
                    isInCueCountdown = true,
                    cueSecondsRemaining = secondsRemaining,
                    cueProgress = progress
                )
            }
        }

        return CueState(
            currentLineIndex = currentIndex,
            currentLine = currentLine,
            nextLine = nextLine,
            isInCueCountdown = false,
            cueSecondsRemaining = 0,
            cueProgress = 0f
        )
    }
}
