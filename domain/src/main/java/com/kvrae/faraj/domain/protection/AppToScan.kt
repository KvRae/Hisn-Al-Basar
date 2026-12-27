package com.kvrae.faraj.domain.protection

/**
 * Picks the app to scan for, or null when nothing visible needs scanning. In split screen, a
 * skipped app must not shield the app next to it.
 */
fun appToScan(active: String?, visible: List<String>, skipped: Set<String>): String? =
    if (active != null && active !in skipped) active else visible.firstOrNull { it !in skipped }
