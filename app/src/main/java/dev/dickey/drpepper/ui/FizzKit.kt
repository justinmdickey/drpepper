package dev.dickey.drpepper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A frosted card: 5% white, hairline border, 22 radius. */
@Composable
fun FizzCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp))
            .background(FizzCard, RoundedCornerShape(22.dp))
            .border(1.dp, FizzLine, RoundedCornerShape(22.dp))
            .padding(15.dp),
        content = content
    )
}

@Composable
fun FizzLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), modifier.padding(bottom = 8.dp),
        fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = FizzLabel
    )
}

/** Pill chip for quick picks. */
@Composable
fun FizzChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text, modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) FizzRed else Color.Transparent)
            .border(1.dp, if (selected) FizzRed else FizzLine, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = if (selected) Color.White else FizzMuted
    )
}

/** Big format button: label + optional sub-line. */
@Composable
fun FizzPill(text: String, sub: String? = null, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) Modifier.background(Brush.linearGradient(listOf(FizzRed, FizzRedDeep)))
                else Modifier.background(FizzCard).border(2.dp, FizzLine, RoundedCornerShape(50))
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        content = {
            Text(
                text, Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else FizzText
            )
            if (sub != null) {
                Text(
                    sub, Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontSize = 10.sp,
                    color = if (selected) Color.White.copy(alpha = .8f) else FizzMuted
                )
            }
        }
    )
}

/** Rounded single-line field. */
@Composable
fun FizzField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    TextField(
        value = value, onValueChange = onValueChange, modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = FizzMuted, fontSize = 14.sp) },
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = FizzCard, unfocusedContainerColor = FizzCard,
            focusedTextColor = FizzText, unfocusedTextColor = FizzText,
            cursorColor = FizzRed, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
        )
    )
}

/** The big fizzy action button. */
@Composable
fun FizzButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Brush.linearGradient(listOf(FizzRed, FizzRedDeep)))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
    ) {
        Text(
            text, modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White
        )
    }
}

/** Stat tile. */
@Composable
fun FizzStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(FizzCard)
            .border(1.dp, FizzLine, RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp),
    ) {
        Text(value, Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(label.uppercase(), Modifier.fillMaxWidth().padding(top = 3.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontSize = 9.sp, letterSpacing = 1.sp, color = FizzMuted)
    }
}