package com.gundil.planner.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Shared date and time text helpers. */
object TimeText {
    private val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    private val day = DateTimeFormatter.ofPattern("EEE, d MMM")
    private val hour = DateTimeFormatter.ofPattern("HH:mm")

    fun zone(): ZoneId = ZoneId.systemDefault()
    fun date(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone()).toLocalDate()
    fun time(millis: Long): String = time.format(Instant.ofEpochMilli(millis).atZone(zone()))
    fun hour(epochSeconds: Long): String = hour.format(Instant.ofEpochSecond(epochSeconds).atZone(zone()))
    fun day(date: LocalDate): String = day.format(date)
    fun range(start: Long, end: Long): String {
        val sameDay = date(start) == date(end)
        return if (sameDay) "${time(start)}–${time(end)}"
        else "${day(date(start))} ${time(start)} – ${day(date(end))} ${time(end)}"
    }
    fun startOfDay(date: LocalDate): Long = date.atStartOfDay(zone()).toInstant().toEpochMilli()

    fun relativeDay(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> day(date)
    }
}
