package com.nakshmirg.loom.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import java.net.URLEncoder

/**
 * Pure intent/URL helper for the Smart Search Bar widget including Google AI Mode and Gemini.
 */
object SearchIntentHelper {

    fun buildSearchUrl(engineId: String, query: String = ""): String {
        val engine = SearchEngine.fromId(engineId)
        val encoded = if (query.isBlank()) "" else URLEncoder.encode(query.trim(), "UTF-8")
        return if (encoded.isEmpty()) {
            when (engine) {
                SearchEngine.GOOGLE -> "https://www.google.com/"
                SearchEngine.DUCKDUCKGO -> "https://duckduckgo.com/"
                SearchEngine.BRAVE -> "https://search.brave.com/"
                SearchEngine.PERPLEXITY -> "https://www.perplexity.ai/"
            }
        } else {
            engine.searchUrlPrefix + encoded
        }
    }

    fun buildGoogleAiModeUrl(): String = SearchEngine.GOOGLE_AI_MODE_URL

    fun createSearchIntent(context: Context, engineId: String): Intent {
        val engine = SearchEngine.fromId(engineId)
        if (engine == SearchEngine.GOOGLE) {
            val googleSearch = Intent("android.intent.action.WEB_SEARCH").apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (googleSearch.resolveActivity(context.packageManager) != null) {
                return googleSearch
            }
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse(buildSearchUrl(engineId))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createVoiceIntent(context: Context): Intent {
        val pm = context.packageManager
        val candidates = listOf(
            Intent(Intent.ACTION_VOICE_COMMAND).apply {
                setPackage("com.google.android.googlequicksearchbox")
            },
            Intent(RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE).apply {
                setPackage("com.google.android.googlequicksearchbox")
            },
            Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
                setPackage("com.google.android.googlequicksearchbox")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            },
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            },
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            }
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(pm) != null) return intent
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createLensIntent(context: Context): Intent {
        val lensPkg = context.packageManager.getLaunchIntentForPackage(SearchEngine.LENS_PACKAGE)
        if (lensPkg != null) {
            lensPkg.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return lensPkg
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createGoogleAiModeIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleAiModeUrl())).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun createGeminiIntent(context: Context): Intent {
        val geminiApp = context.packageManager.getLaunchIntentForPackage(SearchEngine.GEMINI_PACKAGE)
        if (geminiApp != null) {
            geminiApp.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return geminiApp
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse(SearchEngine.GEMINI_WEB_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
