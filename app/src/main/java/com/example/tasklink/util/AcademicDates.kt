package com.example.tasklink.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val academicDateFormat =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"))

internal fun formatAcademicDate(value: String): String = try {
    LocalDate.parse(value).format(academicDateFormat)
} catch (_: DateTimeParseException) {
    value
}

internal fun formatSubmissionDate(value: String): String = try {
    Instant.parse(value)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
} catch (_: DateTimeParseException) {
    value
}
