package ph.carinderia.counter.speech

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import ph.carinderia.counter.data.*
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

data class SpeechAlert(
    val sender: String,
    val body: String,
    val source: MessageSource
)

class OrderTtsManager(private val context: Context) {
    private var engine: TextToSpeech? = null
    private val main = Handler(Looper.getMainLooper())
    private val queue = Channel<SpeechAlert>(Channel.UNLIMITED)
    val issue = MutableStateFlow<String?>(null)

    fun start(scope: CoroutineScope) {
        scope.launch {
            for (alert in queue) {
                val phrase = "Ate Penggg, at Ate Marie, may bagong message sa messenger galing kay ${alert.sender}. ${alert.body}"
                speakPhrase(phrase)
            }
        }
    }

    fun enqueue(sender: String, body: String, source: MessageSource) {
        queue.trySend(SpeechAlert(sender, body, source))
    }

    fun stopAll() {
        while (queue.tryReceive().isSuccess) { }
        main.post { engine?.stop() }
    }

    private suspend fun speakPhrase(phrase: String): Boolean {
        val success = try {
            val tts = engine ?: withTimeoutOrNull(9000) { initialize(useSystemFallbackOnly = false) }
            if (tts == null) {
                if (issue.value == null) {
                    issue.value = "TTS engine did not respond. Check Setup > Text-to-speech settings."
                }
                false
            } else {
                var ok = chunks(phrase).all { part ->
                    withTimeoutOrNull(30000L + part.length * 350L) { speakPart(tts, part) } == true
                }
                if (!ok) {
                    // Fallback sa default/English voice kapag walang offline Filipino voice data (error -4)
                    tts.shutdown()
                    engine = null
                    val fallbackTts = withTimeoutOrNull(9000) { initialize(useSystemFallbackOnly = true) }
                    if (fallbackTts != null) {
                        ok = chunks(phrase).all { part ->
                            withTimeoutOrNull(30000L + part.length * 350L) { speakPart(fallbackTts, part) } == true
                        }
                    }
                }
                if (ok) issue.value = null
                ok
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            issue.value = "TTS error: ${e.message}"
            false
        }
        if (!success) {
            engine?.shutdown()
            engine = null
        }
        return success
    }

    private suspend fun initialize(useSystemFallbackOnly: Boolean): TextToSpeech? = suspendCancellableCoroutine { ready ->
        var created: TextToSpeech? = null
        created = TextToSpeech(context) { status ->
            main.post {
                val tts = created
                if (!ready.isActive) {
                    tts?.shutdown()
                } else if (tts != null && status == TextToSpeech.SUCCESS) {
                    selectVoice(tts, useSystemFallbackOnly)
                    engine = tts
                    ready.resume(tts)
                } else {
                    issue.value = "TTS init failed (status=$status). Open Setup > Text-to-speech settings."
                    tts?.shutdown()
                    ready.resume(null)
                }
            }
        }
        ready.invokeOnCancellation { main.post { created?.shutdown() } }
    }

    private fun selectVoice(tts: TextToSpeech, useSystemFallbackOnly: Boolean): Boolean = runCatching {
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        tts.setSpeechRate(0.88f)

        if (useSystemFallbackOnly) {
            val defaultVoice = tts.defaultVoice
            if (defaultVoice != null && tts.setVoice(defaultVoice) == TextToSpeech.SUCCESS) return@runCatching true
            val res = tts.setLanguage(Locale.US)
            return@runCatching res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }

        val local = tts.voices.orEmpty().filter {
            !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
        }.sortedByDescending { it.quality }
        val preferred = Locale.forLanguageTag("fil-PH")
        val defaults = listOfNotNull(tts.defaultVoice?.locale, Locale.getDefault(), Locale.US)
        val candidates = buildList {
            addAll(local.filter { it.locale == preferred })
            addAll(local.filter { it.locale.language == preferred.language })
            for (locale in defaults) {
                addAll(local.filter { it.locale == locale })
                addAll(local.filter { it.locale.language == locale.language })
            }
        }.distinct()
        if (candidates.any { tts.setVoice(it) == TextToSpeech.SUCCESS }) true
        else {
            tts.setLanguage(Locale.US) != TextToSpeech.LANG_MISSING_DATA
        }
    }.getOrDefault(false)

    private fun chunks(text: String) = sequence {
        val limit = minOf(TextToSpeech.getMaxSpeechInputLength(), 600)
        var start = 0
        while (start < text.length) {
            var end = minOf(text.length, start + limit)
            if (end < text.length) {
                val split = text.lastIndexOfAny(charArrayOf('.', '!', '?', '\n', ' '), end - 1)
                if (split > start) end = split + 1
                else if (text[end - 1].isHighSurrogate()) end--
            }
            yield(text.substring(start, end))
            start = end
        }
    }

    private suspend fun speakPart(tts: TextToSpeech, part: String): Boolean =
        suspendCancellableCoroutine { waiting ->
            val id = UUID.randomUUID().toString()
            fun finish(utterance: String?, success: Boolean) {
                if (utterance == id) main.post { if (waiting.isActive) waiting.resume(success) }
            }
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = finish(utteranceId, true)
                @Deprecated("Platform callback")
                override fun onError(utteranceId: String?) = finish(utteranceId, false)
                override fun onError(utteranceId: String?, errorCode: Int) {
                    issue.value = "TTS speak error code: $errorCode"
                    finish(utteranceId, false)
                }
                override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId, false)
            })
            waiting.invokeOnCancellation {
                if (Looper.myLooper() == Looper.getMainLooper()) tts.stop() else main.post { tts.stop() }
            }
            val res = tts.speak(part, TextToSpeech.QUEUE_FLUSH, null, id)
            if (res == TextToSpeech.ERROR) {
                issue.value = "TTS speak returned ERROR (-1)"
                finish(id, false)
            }
        }
}
