package ru.khabara.reader

import android.net.Uri

object AdBlocker {
    private val blockedHosts = setOf(
        "googlesyndication.com",
        "doubleclick.net",
        "googleadservices.com",
        "googletagmanager.com",
        "google-analytics.com",
        "analytics.google.com",
        "mc.yandex.ru",
        "yandex.ru/metrika",
        "top-fwz1.mail.ru",
        "vk.com/rtrg",
        "adfox.ru",
        "ads.yahoo.com",
        "criteo.com",
        "taboola.com",
        "outbrain.com",
        "hotjar.com",
        "clarity.ms",
        "sentry.io",
        "appsflyer.com",
        "adjust.com"
    )

    private val blockedPathKeywords = listOf(
        "/ads", "/adserver", "/banner", "/popunder", "/popup",
        "/metrika", "/analytics", "/collect", "/beacon", "/pixel"
    )

    fun isBlocked(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = try { Uri.parse(url) } catch (_: Exception) { return false }
        val host = uri.host?.lowercase() ?: return false
        val path = uri.encodedPath?.lowercase() ?: ""

        if (blockedHosts.any { host == it || host.endsWith(".$it") }) {
            return true
        }
        if (blockedPathKeywords.any { path.contains(it) }) {
            return true
        }
        return false
    }
}
