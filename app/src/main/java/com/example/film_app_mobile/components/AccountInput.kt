package com.example.film_app_mobile.components

private val cyrillic = Regex("\\p{IsCyrillic}")

internal fun loginInput(value: String) =
    value
        .trim()
        .filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it in "._-" }
        .take(32)

internal fun newPasswordInput(value: String) =
    value.replace(cyrillic, "").take(24).dropLastWhile { it.isHighSurrogate() }

internal fun validPassword(value: String) =
    value.length in 8..24 &&
        value.any { it in 'a'..'z' || it in 'A'..'Z' } &&
        value.any { it in '0'..'9' } &&
        !cyrillic.containsMatchIn(value)
