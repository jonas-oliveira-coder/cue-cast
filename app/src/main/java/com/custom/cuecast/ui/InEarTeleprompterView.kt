package com.custom.cuecast.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.custom.cuecast.M3ColorScheme
import com.custom.cuecast.M3DesignSystem
import com.custom.cuecast.M3Shape
import com.custom.cuecast.M3TypeRole
import com.custom.cuecast.model.CueState
import com.custom.cuecast.model.LyricLine
import java.util.Locale

/**
 * Visualizador In-Ear, Teleprompter e Painel de Broadcast Wi-Fi.
 * Interface declarativa seguindo Material 3 Expressive.
 */
class InEarTeleprompterView(context: Context) : LinearLayout(context) {

    private val scheme: M3ColorScheme = M3DesignSystem.resolveColorScheme(context)

    // Broadcast Wi-Fi Info Card
    private val wifiCard: LinearLayout
    private val wifiUrlText: TextView
    private val wifiStatusBadge: TextView

    // Cue Banner
    private val cueBanner: FrameLayout
    private val cueCountdownText: TextView
    private val cueNextLinePreview: TextView
    private val cueProgressBar: ProgressBar

    // Teleprompter
    private val lyricsScrollView: ScrollView
    private val lyricsContainer: LinearLayout

    // Controls
    private val timeDisplay: TextView
    private val songSeekBar: SeekBar
    private val playPauseButton: TextView

    // State
    private var lyricViews: List<TextView> = emptyList()
    private var lastActiveIndex = -1

    var onPlayPauseClick: (() -> Unit)? = null
    var onSeekTo: ((positionMs: Long) -> Unit)? = null

    init {
        orientation = VERTICAL
        setBackgroundColor(scheme.surface)

        val pad = M3DesignSystem.dp(context, 16)
        setPadding(pad, pad, pad, pad)

        // 1. Header do In-Ear (Título & Live Sync)
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, M3DesignSystem.dp(context, 8))
        }

        val title = TextView(context).apply {
            text = "CueCast In-Ear"
            M3DesignSystem.applyRole(this, M3TypeRole.HEADLINE, scheme.onSurface)
            layoutParams = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val badge = TextView(context).apply {
            text = "IN-EAR MASTER"
            M3DesignSystem.applyRole(this, M3TypeRole.LABEL_MEDIUM, scheme.onTertiaryContainer)
            background = M3DesignSystem.roundedSurface(
                scheme.tertiaryContainer,
                M3DesignSystem.dp(context, M3Shape.FULL_DP).toFloat()
            )
            setPadding(
                M3DesignSystem.dp(context, 10),
                M3DesignSystem.dp(context, 4),
                M3DesignSystem.dp(context, 10),
                M3DesignSystem.dp(context, 4)
            )
        }

        header.addView(title)
        header.addView(badge)
        addView(header)

        // 2. Card Wi-Fi / Link para o Telão
        wifiCard = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = M3DesignSystem.dp(context, 12)
            }
            background = M3DesignSystem.roundedSurface(
                scheme.surfaceContainerHigh,
                M3DesignSystem.dp(context, M3Shape.MEDIUM_DP).toFloat(),
                scheme.outlineVariant,
                M3DesignSystem.dp(context, 1)
            )
            val cardPad = M3DesignSystem.dp(context, 12)
            setPadding(cardPad, cardPad, cardPad, cardPad)
        }

        val wifiInfoCol = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val wifiLabel = TextView(context).apply {
            text = "📡 LINK DO TELÃO (MESMO WI-FI):"
            M3DesignSystem.applyRole(this, M3TypeRole.LABEL_MEDIUM, scheme.onSurfaceVariant)
        }

        wifiUrlText = TextView(context).apply {
            text = "http://localhost:8080"
            M3DesignSystem.applyRole(this, M3TypeRole.TITLE_SMALL, scheme.primary)
            setPadding(0, M3DesignSystem.dp(context, 2), 0, 0)
        }

        wifiInfoCol.addView(wifiLabel)
        wifiInfoCol.addView(wifiUrlText)

        wifiStatusBadge = TextView(context).apply {
            text = "SERVIDOR ON"
            M3DesignSystem.applyRole(this, M3TypeRole.LABEL_MEDIUM, scheme.onSecondaryContainer)
            background = M3DesignSystem.roundedSurface(
                scheme.secondaryContainer,
                M3DesignSystem.dp(context, M3Shape.FULL_DP).toFloat()
            )
            setPadding(
                M3DesignSystem.dp(context, 8),
                M3DesignSystem.dp(context, 4),
                M3DesignSystem.dp(context, 8),
                M3DesignSystem.dp(context, 4)
            )
        }

        wifiCard.addView(wifiInfoCol)
        wifiCard.addView(wifiStatusBadge)
        addView(wifiCard)

        // 3. Card de Entrada (Cue / Countdown Banner) - Destaque M3 Expressive
        cueBanner = FrameLayout(context).apply {
            layoutParams = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = M3DesignSystem.dp(context, 14)
            }
            background = M3DesignSystem.roundedSurface(
                scheme.primaryContainer,
                M3DesignSystem.dp(context, M3Shape.EXTRA_LARGE_DP).toFloat(),
                scheme.primary,
                M3DesignSystem.dp(context, 1)
            )
            val cuePad = M3DesignSystem.dp(context, 16)
            setPadding(cuePad, cuePad, cuePad, cuePad)
            visibility = View.GONE
        }

        val cueContent = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        cueCountdownText = TextView(context).apply {
            text = "ENTRADA EM 3..."
            M3DesignSystem.applyRole(this, M3TypeRole.DISPLAY_NUMERAL, scheme.onPrimaryContainer)
            gravity = Gravity.CENTER
        }

        cueNextLinePreview = TextView(context).apply {
            text = "\"Letra da próxima frase\""
            M3DesignSystem.applyRole(this, M3TypeRole.TITLE_MEDIUM, scheme.onPrimaryContainer)
            gravity = Gravity.CENTER
            setPadding(0, M3DesignSystem.dp(context, 4), 0, M3DesignSystem.dp(context, 8))
        }

        cueProgressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                M3DesignSystem.dp(context, 8)
            )
            max = 100
            progress = 0
            isIndeterminate = false
        }

        cueContent.addView(cueCountdownText)
        cueContent.addView(cueNextLinePreview)
        cueContent.addView(cueProgressBar)
        cueBanner.addView(cueContent)
        addView(cueBanner)

        // 4. Teleprompter de Letras (ScrollView centralizado)
        lyricsScrollView = ScrollView(context).apply {
            layoutParams = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            isVerticalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS
        }

        lyricsContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val innerPad = M3DesignSystem.dp(context, 8)
            setPadding(innerPad, innerPad, innerPad, innerPad)
        }

        lyricsScrollView.addView(lyricsContainer)
        addView(lyricsScrollView)

        // 5. Barra de Progresso & Tempos
        val progressRow = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(0, M3DesignSystem.dp(context, 12), 0, 0)
        }

        songSeekBar = SeekBar(context).apply {
            max = 1000
            progress = 0
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, prog: Int, fromUser: Boolean) {
                    if (fromUser) {
                        onSeekTo?.invoke(prog.toLong())
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        timeDisplay = TextView(context).apply {
            text = "00:00 / 00:00"
            M3DesignSystem.applyRole(this, M3TypeRole.LABEL_MEDIUM, scheme.onSurfaceVariant)
            gravity = Gravity.CENTER
            setPadding(0, M3DesignSystem.dp(context, 4), 0, M3DesignSystem.dp(context, 8))
        }

        progressRow.addView(songSeekBar)
        progressRow.addView(timeDisplay)
        addView(progressRow)

        // 6. Botões de Controle In-Ear
        val controls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, M3DesignSystem.dp(context, 8), 0, M3DesignSystem.dp(context, 8))
        }

        playPauseButton = TextView(context).apply {
            text = "▶ Tocar Trilha"
            M3DesignSystem.applyRole(this, M3TypeRole.LABEL_LARGE, scheme.onPrimary)
            gravity = Gravity.CENTER
            background = M3DesignSystem.interactiveSurface(
                context,
                bgColor = scheme.primary,
                radiusPx = M3DesignSystem.dp(context, M3Shape.EXTRA_LARGE_DP).toFloat(),
                rippleColor = scheme.rippleOnPrimary,
                focusStrokeColor = scheme.onPrimary
            )
            val btnPadH = M3DesignSystem.dp(context, 32)
            val btnPadV = M3DesignSystem.dp(context, 14)
            setPadding(btnPadH, btnPadV, btnPadH, btnPadV)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                onPlayPauseClick?.invoke()
            }
        }

        controls.addView(playPauseButton)
        addView(controls)
    }

    fun setServerUrl(url: String) {
        wifiUrlText.text = url
    }

    fun setLyrics(lines: List<LyricLine>) {
        lyricsContainer.removeAllViews()
        val list = mutableListOf<TextView>()

        if (lines.isEmpty()) {
            val emptyTv = TextView(context).apply {
                text = "Nenhum arquivo .LRC carregado.\nAdicione a letra com tags de tempo para acompanhar as entradas."
                M3DesignSystem.applyRole(this, M3TypeRole.BODY_MEDIUM, scheme.onSurfaceVariant)
                gravity = Gravity.CENTER
                setPadding(0, M3DesignSystem.dp(context, 48), 0, 0)
            }
            lyricsContainer.addView(emptyTv)
            lyricViews = emptyList()
            return
        }

        for (line in lines) {
            val tv = TextView(context).apply {
                text = line.text
                M3DesignSystem.applyRole(this, M3TypeRole.TITLE_MEDIUM, scheme.onSurfaceVariant)
                gravity = Gravity.CENTER
                val padV = M3DesignSystem.dp(context, 10)
                setPadding(0, padV, 0, padV)
                alpha = 0.5f
            }
            lyricsContainer.addView(tv)
            list.add(tv)
        }
        lyricViews = list
        lastActiveIndex = -1
    }

    fun updatePlaybackState(currentMs: Long, durationMs: Long, cueState: CueState) {
        if (durationMs > 0) {
            songSeekBar.max = durationMs.toInt()
            songSeekBar.progress = currentMs.toInt()
            timeDisplay.text = "${formatTime(currentMs)} / ${formatTime(durationMs)}"
        } else {
            timeDisplay.text = formatTime(currentMs)
        }

        // Atualiza Banner de Entrada
        if (cueState.isInCueCountdown && cueState.nextLine != null) {
            cueBanner.visibility = View.VISIBLE
            cueCountdownText.text = "ENTRADA EM ${cueState.cueSecondsRemaining}..."
            cueNextLinePreview.text = "\"${cueState.nextLine.text}\""
            cueProgressBar.progress = (cueState.cueProgress * 100).toInt()
        } else {
            cueBanner.visibility = View.GONE
        }

        // Atualiza destaque da letra ativa
        val activeIndex = cueState.currentLineIndex
        if (activeIndex != lastActiveIndex && lyricViews.isNotEmpty()) {
            lastActiveIndex = activeIndex
            for (i in lyricViews.indices) {
                val tv = lyricViews[i]
                if (i == activeIndex) {
                    tv.alpha = 1.0f
                    M3DesignSystem.applyRole(tv, M3TypeRole.HEADLINE, scheme.primary)
                    lyricsScrollView.smoothScrollTo(0, tv.top - (lyricsScrollView.height / 3))
                } else if (i < activeIndex) {
                    tv.alpha = 0.35f
                    M3DesignSystem.applyRole(tv, M3TypeRole.BODY_MEDIUM, scheme.onSurfaceVariant)
                } else {
                    tv.alpha = 0.7f
                    M3DesignSystem.applyRole(tv, M3TypeRole.TITLE_MEDIUM, scheme.onSurface)
                }
            }
        }
    }

    fun setPlayState(isPlaying: Boolean) {
        playPauseButton.text = if (isPlaying) "⏸ Pausar Trilha" else "▶ Tocar Trilha"
    }

    private fun formatTime(millis: Long): String {
        val totalSec = millis / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format(Locale.getDefault(), "%02d:%02d", min, sec)
    }
}
