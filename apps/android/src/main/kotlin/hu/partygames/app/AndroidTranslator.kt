package hu.partygames.app

import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import hu.partygames.core.model.Language
import hu.partygames.ui.app.Translator
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

// A language model is about 30 MB; without a network the download would wait for ever.
private const val PATIENCE_MS = 90_000L

/** Translates on the phone itself; each language is downloaded once, when it is first needed. */
class AndroidTranslator : Translator {
    private val clients = mutableMapOf<Pair<Language, Language>, com.google.mlkit.nl.translate.Translator>()

    override suspend fun translate(text: String, from: Language, to: Language): String? {
        val client = clients.getOrPut(from to to) {
            Translation.getClient(
                TranslatorOptions.Builder().setSourceLanguage(code(from)).setTargetLanguage(code(to)).build(),
            )
        }
        return withTimeoutOrNull(PATIENCE_MS) {
            if (client.downloadModelIfNeeded().succeeded()) client.translate(text).resultOrNull() else null
        }
    }

    private fun code(language: Language) = when (language) {
        Language.HU -> TranslateLanguage.HUNGARIAN
        Language.EN -> TranslateLanguage.ENGLISH
    }

    private suspend fun Task<*>.succeeded(): Boolean = suspendCancellableCoroutine { waiting ->
        addOnCompleteListener { waiting.resume(it.isSuccessful) }
    }

    private suspend fun <T> Task<T>.resultOrNull(): T? = suspendCancellableCoroutine { waiting ->
        addOnCompleteListener { waiting.resume(if (it.isSuccessful) it.result else null) }
    }
}
