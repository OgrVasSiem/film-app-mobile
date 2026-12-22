package com.example.film_app_mobile.utils.formatters

import java.text.DateFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

fun formatPremiere(raw: String?, locale: Locale): String? {
    val value = raw?.trim()?.substringBefore('T') ?: return null
    if (!value.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) return null
    val parser =
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
    val date = parser.parse(value, ParsePosition(0)) ?: return null
    return DateFormat.getDateInstance(DateFormat.LONG, locale).format(date)
}
