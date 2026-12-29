package com.nackie.ownmusic.domain

/**
 * Which folders stay out of the library. [hidden] and [shown] are the user's choices; a folder without
 * one follows its parent, and folders with voice messages and recordings are hidden from the start.
 */
data class FolderRules(
    val hidden: Set<String> = emptySet(),
    val shown: Set<String> = emptySet(),
) {
    /** The folder that hides [folder]: itself or the nearest parent with a rule. Null if it is visible. */
    fun hiddenBy(folder: String): String? {
        var path = folder
        while (path.isNotEmpty()) {
            when {
                path in hidden -> return path
                path in shown -> return null
                path.substringAfterLast('/').lowercase() in HIDDEN_BY_DEFAULT -> return path
            }
            path = path.substringBeforeLast('/', "")
        }
        return null
    }

    fun hide(path: String): FolderRules =
        FolderRules(
            hidden = hidden.filterNotTo(mutableSetOf()) { it.isInside(path) } + path,
            shown = shown.filterNotTo(mutableSetOf()) { it == path || it.isInside(path) },
        )

    fun show(path: String): FolderRules = FolderRules(hidden = hidden - path, shown = shown + path)

    private companion object {
        /** Names used by messengers, phone makers and the system, in lower case. */
        val HIDDEN_BY_DEFAULT =
            setOf(
                "whatsapp voice notes",
                "whatsapp business voice notes",
                "voice notes",
                "voice recorder",
                "sound_recorder",
                "soundrecorder",
                "recorder",
                "recordings",
                "call_rec",
                "callrecord",
                "callrecordings",
                "call recordings",
                "phonerecord",
                "ringtones",
                "notifications",
                "alarms",
            )
    }
}

internal fun String.isInside(folder: String): Boolean = startsWith("$folder/")
