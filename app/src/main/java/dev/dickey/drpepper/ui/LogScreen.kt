package dev.dickey.drpepper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.dickey.drpepper.data.EntryDraft
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Variants
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun LogScreen(
    recentLocations: List<String>,
    editing: PepperEntry?,
    onSave: (EntryDraft, PepperEntry?) -> Unit,
    onCancelEdit: () -> Unit
) {
    var date by remember(editing?.id) { mutableStateOf(editing?.date() ?: LocalDate.now()) }
    var showPicker by remember { mutableStateOf(false) }
    var location by remember(editing?.id) { mutableStateOf(editing?.location.orEmpty()) }
    var format by remember(editing?.id) { mutableStateOf(editing?.format ?: Formats.CAN) }
    var variant by remember(editing?.id) { mutableStateOf(editing?.variant ?: Variants.ORIGINAL) }
    var quantity by remember(editing?.id) { mutableStateOf(editing?.quantity ?: 1) }
    var rating by remember(editing?.id) { mutableStateOf(editing?.rating ?: 0) }
    var price by remember(editing?.id) { mutableStateOf(if ((editing?.priceCents ?: 0) > 0) "%.2f".format((editing!!.priceCents / 100.0)) else "") }
    var sizeOz by remember(editing?.id) { mutableStateOf(if ((editing?.sizeOz ?: 0.0) > 0) editing!!.sizeOz.toString() else "") }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes.orEmpty()) }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
                    showPicker = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(if (editing == null) "Log a Dr Pepper" else "Edit entry", style = MaterialTheme.typography.titleLarge)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Date", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { showPicker = true }) { Text(date.toString()) }
        }

        OutlinedTextField(
            value = location, onValueChange = { location = it },
            label = { Text("Location") }, placeholder = { Text("Sonic, home, Kroger…") },
            modifier = Modifier.fillMaxWidth()
        )
        if (recentLocations.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recentLocations.forEach { loc ->
                    FilterChip(selected = location == loc, onClick = { location = loc }, label = { Text(loc) })
                }
            }
        }

        Text("Format", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Formats.all.forEach { f ->
                FilterChip(selected = format == f, onClick = { format = f }, label = { Text(Formats.label(f)) })
            }
        }

        Text("Variant", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Variants.all.forEach { v ->
                FilterChip(selected = variant == v, onClick = { variant = v }, label = { Text(v) })
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Quantity", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { if (quantity > 1) quantity-- }) { Text("−") }
            Text(" $quantity ", modifier = Modifier.padding(horizontal = 12.dp))
            OutlinedButton(onClick = { quantity++ }) { Text("+") }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Rating", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.weight(1f))
            (1..5).forEach { star ->
                IconButton(onClick = { rating = if (rating == star) 0 else star }) {
                    Icon(
                        if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "$star stars"
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = price, onValueChange = { price = it },
                label = { Text("Price $") }, modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = sizeOz, onValueChange = { sizeOz = it },
                label = { Text("Size oz") }, modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        }

        OutlinedTextField(
            value = notes, onValueChange = { notes = it },
            label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                val cents = price.toDoubleOrNull()?.let { (it * 100).toInt() } ?: 0
                onSave(
                    EntryDraft(date, location, format, variant, sizeOz.toDoubleOrNull() ?: 0.0,
                        quantity, rating, cents, notes),
                    editing
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (editing == null) "Save" else "Save changes") }

        if (editing != null) {
            TextButton(onClick = onCancelEdit, modifier = Modifier.fillMaxWidth()) { Text("Cancel edit") }
        }
    }
}