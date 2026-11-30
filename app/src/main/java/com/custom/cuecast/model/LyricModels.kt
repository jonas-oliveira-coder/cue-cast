package com.custom.cuecast.model

/**
 * Representa uma linha de letra sincronizada com marcação de tempo.
 * @param timeMs Instante em milissegundos em que a linha deve ser cantada.
 * @param text Conteúdo da letra.
 * @param cueDurationMs Duração da contagem regressiva/cue antes da entrada (padrão: 3 segundos ou intervalo anterior).
 */
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val cueDurationMs: Long = 3000L
)

/**
 * Estado atual do monitor In-Ear / Teleprompter em cada tick do player.
 */
data class CueState(
    val currentLineIndex: Int = -1,
    val currentLine: LyricLine? = null,
    val nextLine: LyricLine? = null,
    val isInCueCountdown: Boolean = false,
    val cueSecondsRemaining: Int = 0,
    val cueProgress: Float = 0f // 0f a 1f durante a contagem regressiva para animação de pulso/barra
)
