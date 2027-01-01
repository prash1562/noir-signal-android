package com.aioutofbox.radar.platform.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent

object PlatformUtils {

    /**
     * Strictly validates HTTPS URLs before launching external Custom Tabs / browser.
     * Prevents javascript:, file:, or insecure http:// intent injection.
     */
    fun openExternalUrl(context: Context, rawUrl: String) {
        val trimmed = rawUrl.trim()
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return
        if (uri.scheme?.lowercase() != "https" && uri.scheme?.lowercase() != "http") {
            Toast.makeText(context, "Unsupported link scheme", Toast.LENGTH_SHORT).show()
            return
        }
        val secureUri = if (uri.scheme?.lowercase() == "http") {
            uri.buildUpon().scheme("https").build()
        } else {
            uri
        }
        runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(context, secureUri)
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, secureUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share via NOIR SIGNAL").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    /**
     * Copies the merged prompt to clipboard, then opens the Google Gemini app when installed
     * or falls back to https://gemini.google.com/app via Custom Tabs.
     */
    fun openGeminiWithPrompt(context: Context, label: String, prompt: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, prompt))
        Toast.makeText(context, "Prompt copied — paste into Gemini", Toast.LENGTH_LONG).show()

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, prompt)
            `package` = "com.google.android.apps.bard"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedApp = runCatching {
            context.startActivity(shareIntent)
            true
        }.getOrDefault(false)

        if (!launchedApp) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.bard")
            if (launchIntent != null) {
                runCatching {
                    context.startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure {
                    openExternalUrl(context, "https://gemini.google.com/app")
                }
            } else {
                openExternalUrl(context, "https://gemini.google.com/app")
            }
        }
    }

    /**
     * Opens Android's system Text-to-Speech settings so users can download EN-IN / HI-IN neural voices.
     */
    fun openTtsSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            Toast.makeText(context, "Open Settings → Accessibility → Text-to-speech", Toast.LENGTH_LONG).show()
        }
    }

    fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}
