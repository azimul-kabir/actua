package com.azimulkabir.actua.data.voice

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import com.azimulkabir.actua.R

/**
 * The phone's own speech screen (#2470). It holds the microphone permission and returns text, so Actua needs no
 * permission and never receives the audio. The language is left to the phone's speech settings.
 */
internal object SpeechInput {
    fun intent(context: Context): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        .putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_prompt))

    /** The text that was heard, or null when the user canceled or said nothing. */
    fun heard(resultCode: Int, data: Intent?): String? =
        if (resultCode != Activity.RESULT_OK) null
        else data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()?.takeIf(String::isNotEmpty)
}
