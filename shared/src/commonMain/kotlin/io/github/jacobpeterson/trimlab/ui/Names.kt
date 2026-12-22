package io.github.jacobpeterson.trimlab.ui

fun cleanName(typed: String): String = typed.replace('\n', ' ').take(MAX_NAME_LENGTH)

private const val MAX_NAME_LENGTH = 40
