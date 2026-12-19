package com.example.ui.components

import android.app.DatePickerDialog
import android.content.Context
import java.util.Calendar
import java.util.TimeZone

/**
 * Shared API 24-safe calendar DatePickerDialog returning a local epochDay.
 */
fun openEpochDayDatePicker(
    context: Context,
    initialEpochDay: Long,
    onPicked: (Long) -> Unit
) {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = initialEpochDay * 86_400_000L
    }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(year, month, dayOfMonth, 12, 0, 0)
            }
            val epochDay = Math.floorDiv(picked.timeInMillis, 86_400_000L)
            onPicked(epochDay)
        },
        utcCal.get(Calendar.YEAR),
        utcCal.get(Calendar.MONTH),
        utcCal.get(Calendar.DAY_OF_MONTH)
    ).show()
}
