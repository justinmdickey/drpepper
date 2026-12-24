package dev.dickey.drpepper.ui

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.EntryDraft
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Variants
import java.time.LocalDate
import java.time.ZoneId

/**
 * One sheet to rule them all: logs a new drink, or edits an existing one.
 * Format pills -> place + recents -> date chips -> More details -> Fizzy +1.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrinkSheet(
    existing: PepperEntry?,
    recentLocations: List<String>,
    onDismiss: () -> Unit,
    onSave: (EntryDraft) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var format by remember { mutableStateOf(existing?.format ?: Formats.CAN) }
    var location by remember { mutableStateOf(existing?.location.orEmpty()) }
    var variant by remember { mutableStateOf(existing?.variant ?: Variants.ORIGINAL) }
    var price by remember { mutableStateOf(if ((existing?.priceCents ?: 0) > 0) "%.2f".format((existing!!.priceCents / 100.0)) else "") }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var date by remember { mutableStateOf(existing?.date() ?: LocalDate.now()) }
    var more by remember { mutableStateOf(existing != null) }
    var quantity by remember { mutableStateOf(existing?.quantity ?: 1) }
    var rating by remember { mutableStateOf(existing?.rating ?: 0) }
    var sizeOzText by remember { mutableStateOf(existing?.sizeOz?.takeIf { it > 0 }?.let { if (it % 1 == 0.0) it.toInt().toString() else it.toString() }.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val priceInvalid = price.isNotBlank() && price.toDoubleOrNull() == null

    fun save() {
        if (priceInvalid) return // red hint shows why nothing happened
        val cents = price.toDoubleOrNull()?.let { (it * 100).toInt() } ?: 0
        onSave(
            EntryDraft(
                date = date, location = location, format = format, variant = variant,
                sizeOz = sizeOzText.toDoubleOrNull()?.coerceIn(0.0, 200.0) ?: 0.0,
                quantity = quantity, rating = rating,
                priceCents = cents, notes = notes
            )
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FizzPanel) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            FizzLabel(if (existing == null) "Log a Dr Pepper" else "Edit entry")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FizzPill("Can", "12 oz", format == Formats.CAN, { format = Formats.CAN }, Modifier.weight(1f))
                FizzPill("Fountain", "free pour", format == Formats.FOUNTAIN, { format = Formats.FOUNTAIN }, Modifier.weight(1f))
                FizzPill("Bottle", "size?", format.startsWith("bottle"), { format = Formats.BOTTLE }, Modifier.weight(1f))
            }
            AnimatedVisibility(format.startsWith("bottle")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Formats.BOTTLE to "Plain", Formats.BOTTLE_12OZ to "12 oz",
                        Formats.BOTTLE_20OZ to "20 oz", Formats.BOTTLE_2L to "2 L"
                    ).forEach { (key, label) ->
                        FizzChip(label, format == key, { format = key })
                    }
                }
            }

            FizzField(location, { location = it }, "Where? home, Sonic, work...")
            if (recentLocations.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentLocations.forEach { loc ->
                        FizzChip(loc, location == loc, { location = loc })
                    }
                }
            }

            // Date: Today / Yesterday chips; picking another date shows it and opens the native picker.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FizzChip("Today", date == LocalDate.now(), { date = LocalDate.now() })
                FizzChip("Yesterday", date == LocalDate.now().minusDays(1), { date = LocalDate.now().minusDays(1) })
                TextButton(onClick = {
                    val dialog = DatePickerDialog(
                        ctx,
                        { _, y, m, d -> runCatching { date = LocalDate.of(y, m + 1, d) } },
                        date.year, date.monthValue - 1, date.dayOfMonth
                    )
                    dialog.setTitle("Pick a date")
                    dialog.show()
                }) {
                    Text(
                        if (date == LocalDate.now()) "Pick date" else prettyDate(date),
                        color = FizzRed, fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(onClick = { more = !more }, modifier = Modifier.align(Alignment.Start)) {
                Text(if (more) "Hide details" else "More details", color = FizzMuted, fontSize = 13.sp)
            }
            AnimatedVisibility(more) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Variants.all.forEach { v -> FizzChip(v, variant == v, { variant = v }) }
                    }
                    FizzField(price, { price = it }, "Price $ (optional)")
                    if (priceInvalid) {
                        Text("That price doesn't look right — try 2.50", color = FizzRed, fontSize = 12.sp)
                    }
                    FizzField(sizeOzText, { sizeOzText = it }, "Size in oz (blank = format default)")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Quantity", fontSize = 13.sp, color = FizzMuted, modifier = Modifier.weight(1f))
                        FizzChip("−", selected = false, onClick = { if (quantity > 1) quantity-- })
                        Text("×$quantity", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = FizzText)
                        FizzChip("+", selected = false, onClick = { quantity = (quantity + 1).coerceAtMost(99) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Rating", fontSize = 13.sp, color = FizzMuted, modifier = Modifier.weight(1f))
                        (1..5).forEach { s ->
                            FizzChip(if (s <= rating) "★" else "☆", selected = s <= rating, onClick = {
                                rating = if (rating == s) 0 else s
                            })
                        }
                    }
                }
            }

            FizzButton(if (existing == null) "Fizzy +1" else "Save", ::save)
            if (onDelete != null) {
                TextButton(
                    onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (confirmDelete) "Tap again to delete for good" else "Delete",
                        color = FizzRed, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}