package com.dariotok.app

internal const val MAX_DURATION_MS = 600_000L

internal fun isDurationAllowed(durationMs: Long): Boolean = durationMs in 1L..MAX_DURATION_MS

internal fun toggle(set: Set<String>, value: String): Set<String> =
    if (value in set) set - value else set + value

internal fun visibleClips(clips: List<Clip>, hiddenFolders: Set<String>): List<Clip> =
    clips.filter { it.folder !in hiddenFolders }

internal fun folderOf(rawPath: String, isRelativePath: Boolean): String =
    if (isRelativePath) rawPath.trimEnd('/') else rawPath.substringBeforeLast('/', "")

internal fun formatDuration(durationMs: Long): String =
    "${durationMs / 60000}:${((durationMs % 60000) / 1000).toString().padStart(2, '0')}"
