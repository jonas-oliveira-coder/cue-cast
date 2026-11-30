package com.custom.cuecast

import android.app.Activity
import android.os.Bundle
import com.custom.cuecast.audio.InEarAudioEngine
import com.custom.cuecast.lyrics.LrcParser
import com.custom.cuecast.server.StageBroadcastServer
import com.custom.cuecast.ui.InEarTeleprompterView

class MainActivity : Activity() {

    private lateinit var teleprompterView: InEarTeleprompterView
    private lateinit var audioEngine: InEarAudioEngine
    private var broadcastServer: StageBroadcastServer? = null

    private val sampleLrc = """
        [ti:Exemplo de Playback & Broadcast]
        [ar:Banda CueCast]
        [00:04.00]Primeira estrofe começa aqui
        [00:09.00]Segunda frase da melodia
        [00:15.00]Agora vem o refrão com toda a força!
        [00:22.00]Segurando a nota principal
        [00:30.00]Ponte da música preparando a volta
        [00:38.00]Finalização perfeita no compasso!
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        teleprompterView = InEarTeleprompterView(this)
        setContentView(teleprompterView)

        // 1. Inicia o servidor Wi-Fi de Broadcast para o Telão
        startBroadcastServer()

        // 2. Configura o reprodutor In-Ear e os disparos de sincronização
        val lines = LrcParser.parse(sampleLrc)
        teleprompterView.setLyrics(lines)

        audioEngine = InEarAudioEngine(this).apply {
            initialize()
            setLyrics(sampleLrc)

            onPositionUpdate = { currentMs, durationMs, cueState ->
                runOnUiThread {
                    teleprompterView.updatePlaybackState(currentMs, durationMs, cueState)
                }

                // Dispara sincronização em tempo real via WebSocket para o telão
                val activeLyric = cueState.currentLine?.text
                val nextLyric = cueState.nextLine?.text
                val prevLyric = if (cueState.currentLineIndex > 0 && cueState.currentLineIndex - 1 < lines.size) {
                    lines[cueState.currentLineIndex - 1].text
                } else null

                broadcastServer?.broadcastSync(
                    isPlaying = isPlaying(),
                    currentMs = currentMs,
                    durationMs = durationMs,
                    activeLyric = activeLyric,
                    prevLyric = prevLyric,
                    nextLyric = nextLyric
                )
            }

            onPlayStateChanged = { isPlaying ->
                runOnUiThread {
                    teleprompterView.setPlayState(isPlaying)
                }
            }
        }

        // Callbacks de controle
        teleprompterView.onPlayPauseClick = {
            audioEngine.togglePlayPause()
        }

        teleprompterView.onSeekTo = { posMs ->
            audioEngine.seekTo(posMs)
        }
    }

    private fun startBroadcastServer() {
        try {
            val server = StageBroadcastServer(this, port = 8080)
            server.start()
            broadcastServer = server

            val ip = StageBroadcastServer.getLocalIpAddress() ?: "127.0.0.1"
            val serverUrl = "http://$ip:8080"
            teleprompterView.setServerUrl(serverUrl)
        } catch (e: Exception) {
            teleprompterView.setServerUrl("Falha ao iniciar servidor: ${e.message}")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioEngine.release()
        try {
            broadcastServer?.stop()
        } catch (_: Exception) {}
    }
}
