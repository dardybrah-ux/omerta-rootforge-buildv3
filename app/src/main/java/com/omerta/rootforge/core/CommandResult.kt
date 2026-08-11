package com.omerta.rootforge.core

data class CommandResult(
    val exitCode: Int,
    val stdout: String = "",
    val stderr: String = "",
) {
    val successful: Boolean get() = exitCode == 0
    val combined: String
        get() = buildString {
            if (stdout.isNotBlank()) append(stdout.trim())
            if (stderr.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append(stderr.trim())
            }
        }
}
