package com.words.ui.tts

import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * 单词发音组件：优先用有道词典真人录音，失败时降级 Android TTS。
 *
 * 用法：val speak = rememberWordTts(); speak("hello")
 */
@Composable
fun rememberWordTts(): (String) -> Unit {
    val context = LocalContext.current
    val scope = remember { CoroutineScope(Dispatchers.Main) }

    // ExoPlayer 实例（整个屏幕生命周期复用）
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    // TTS 引擎（降备用）
    val tts = remember { mutableStateOf<TextToSpeech?>(null) }
    val ttsReady = remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady.value = true
            }
        }
        ttsInstance.language = Locale.US
        ttsInstance.setSpeechRate(0.9f)
        tts.value = ttsInstance

        onDispose {
            exoPlayer.release()
            ttsInstance.stop()
            ttsInstance.shutdown()
        }
    }

    return remember(exoPlayer, tts.value, ttsReady.value) {
        { word: String ->
            scope.launch {
                val audioUrl = fetchYoudaoAudio(word)
                if (audioUrl != null) {
                    try {
                        val mediaItem = MediaItem.fromUri(audioUrl)
                        exoPlayer.setMediaItem(mediaItem)
                        exoPlayer.prepare()
                        exoPlayer.play()
                    } catch (_: Exception) {
                        // 网络播放失败，降级 TTS
                        tts.value?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "utter_$word")
                    }
                } else if (ttsReady.value) {
                    tts.value?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "utter_$word")
                }
            }
        }
    }
}

/**
 * 从有道词典获取真人发音音频 URL。
 * 返回 null 表示网络不通或单词不存在。
 */
private suspend fun fetchYoudaoAudio(word: String): String? = withContext(Dispatchers.IO) {
    try {
        val encoded = URLEncoder.encode(word.lowercase().trim(), "UTF-8")
        val url = URL("https://dict.youdao.com/dictvoice?audio=$encoded&type=1")
        val connection = url.openConnection()
        connection.connectTimeout = 3000
        connection.readTimeout = 3000
        connection.setRequestProperty("User-Agent", "Mozilla/5.0")
        val contentType = connection.contentType ?: ""
        // 有道返回音频时 Content-Type 为 audio/mpeg，返回 JSON 时是 text/html（单词不存在）
        if (contentType.contains("audio")) {
            return@withContext url.toString()
        }
        null
    } catch (_: Exception) {
        null
    }
}
