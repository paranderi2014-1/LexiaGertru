package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object CalendarIntegrationHelper {

    fun openDeviceCalendarInsert(
        context: Context,
        title: String,
        description: String,
        location: String,
        startTimeMillis: Long,
        durationMinutes: Long = 60L
    ) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "[LexIAParaguay] $title")
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startTimeMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startTimeMillis + durationMinutes * 60_000L)
            putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun exportIcsAndShare(
        context: Context,
        title: String,
        description: String,
        location: String,
        startTimeMillis: Long
    ): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "lexiapy_evento_${System.currentTimeMillis()}.ics")

        val fmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dtStart = fmt.format(Date(startTimeMillis))
        val dtEnd = fmt.format(Date(startTimeMillis + 3600_000L))
        val dtStamp = fmt.format(Date())

        val ics = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//LexIAParaguay//www.lexiapy.com//ES
            BEGIN:VEVENT
            UID:lexiapy-${System.currentTimeMillis()}@lexiapy.com
            DTSTAMP:$dtStamp
            DTSTART:$dtStart
            DTEND:$dtEnd
            SUMMARY:${title.replace("\n", " ")}
            DESCRIPTION:${description.replace("\n", "\\n")}
            LOCATION:${location.replace("\n", " ")}
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        file.writeText(ics, Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
