package com.mhurston.ascendant.ui

import androidx.compose.runtime.staticCompositionLocalOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Whole numbers with thousands separators ("27,943"), the same on every screen. */
fun Int.grouped(): String = "%,d".format(Locale.US, this)
fun Long.grouped(): String = "%,d".format(Locale.US, this)

/** "1 day" / "3 days". */
fun countOf(n: Number, one: String, many: String = one + "s"): String =
    "$n " + if (n.toLong() == 1L) one else many

/** A day as people read it: "Fri, Dec 5", with the year added when it isn't this year. */
fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String =
    date.format(
        DateTimeFormatter.ofPattern(
            if (date.year == today.year) "EEE, MMM d" else "EEE, MMM d, yyyy", Locale.US
        )
    )

/** Offers a short "Undo" after a one-tap destructive control (an exercise's Reset). The Train
 *  tab provides the bar; anywhere without one (the Log day editor, which has its own Undo
 *  changes) the offer is simply ignored. Arguments: what was cleared, and how to put it back. */
val LocalUndoOffer = staticCompositionLocalOf<(String, () -> Unit) -> Unit> { { _, _ -> } }
