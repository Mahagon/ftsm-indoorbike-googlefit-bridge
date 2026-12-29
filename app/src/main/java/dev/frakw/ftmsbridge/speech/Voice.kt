package dev.frakw.ftmsbridge.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dev.frakw.ftmsbridge.accessibility.textLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class VoiceStatus { OFF, STARTING, READY, UNAVAILABLE }

internal interface Voice {
    val status: StateFlow<VoiceStatus>

    /** Starts the speech engine. Does nothing if it is running already. */
    fun prepare()

    /** Speaks [text], or waits with it until the engine has started. */
    fun say(text: String)

    fun release()
}

/** Uses the speech engine of the phone. Call it from the main thread. */
internal class PhoneVoice(context: Context) : Voice {
    private val context = context.applicationContext
    private val audio = this.context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val mutableStatus = MutableStateFlow(VoiceStatus.OFF)
    override val status: StateFlow<VoiceStatus> = mutableStatus.asStateFlow()
    private var engine: TextToSpeech? = null
    private var waiting: String? = null

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /** Music gets quieter while the voice speaks, and is not paused. */
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()

    override fun prepare() {
        if (engine != null) return
        mutableStatus.value = VoiceStatus.STARTING
        var created: TextToSpeech? = null
        // The engine may answer before its constructor returns.
        created = TextToSpeech(context) { result -> main.post { created?.let { onStarted(it, result) } } }
        engine = created
    }

    private fun onStarted(started: TextToSpeech, result: Int) {
        if (started !== engine) return
        val text = waiting
        waiting = null
        if (result != TextToSpeech.SUCCESS || !started.speakLanguageOfApp()) {
            mutableStatus.value = VoiceStatus.UNAVAILABLE
            return
        }
        started.setAudioAttributes(attributes)
        started.setOnUtteranceProgressListener(FocusReturner())
        mutableStatus.value = VoiceStatus.READY
        text?.let(::say)
    }

    private fun TextToSpeech.speakLanguageOfApp(): Boolean {
        val locale = context.resources.textLocale()
        if (setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) return false
        // Prefer a voice that works offline and keeps the ride on the phone.
        if (voice?.isNetworkConnectionRequired == true) {
            voices.orEmpty()
                .filter { it.locale.language == locale.language && !it.isNetworkConnectionRequired }
                .filterNot { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in it.features }
                .maxByOrNull { it.quality }
                ?.let { voice = it }
        }
        return true
    }

    override fun say(text: String) {
        when (mutableStatus.value) {
            VoiceStatus.STARTING -> waiting = text

            VoiceStatus.READY -> if (audio.mode == AudioManager.MODE_NORMAL) {
                audio.requestAudioFocus(focus)
                val queued = engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE)
                if (queued != TextToSpeech.SUCCESS) audio.abandonAudioFocusRequest(focus)
            }

            VoiceStatus.OFF, VoiceStatus.UNAVAILABLE -> Unit
        }
    }

    override fun release() {
        val running = engine ?: return
        engine = null
        waiting = null
        running.shutdown()
        audio.abandonAudioFocusRequest(focus)
        mutableStatus.value = VoiceStatus.OFF
    }

    private inner class FocusReturner : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = Unit

        override fun onDone(utteranceId: String) = giveBack()

        @Deprecated("Replaced by the variant with an error code, but still abstract")
        override fun onError(utteranceId: String) = giveBack()

        override fun onError(utteranceId: String, errorCode: Int) = giveBack()

        private fun giveBack() {
            audio.abandonAudioFocusRequest(focus)
        }
    }

    private companion object {
        const val UTTERANCE = "ride"
    }
}
