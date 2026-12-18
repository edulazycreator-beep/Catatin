@file:OptIn(ExperimentalMaterial3Api::class)

package com.catatin.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catatin.app.ui.theme.C
import com.catatin.app.util.initials
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun Avatar(name: String, size: Int = 40) {
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape).background(C.BrandSoft),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials(name), color = C.Brand, fontWeight = FontWeight.Bold, fontSize = (size * 0.35).sp)
    }
}

@Composable
fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
    )
}

@Composable
fun BigButton(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun Tag(text: String, ink: Color = C.Debt, bg: Color = C.DebtSoft) {
    Text(
        text,
        color = ink,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Keypad angka 3x4. Tombol kiri bawah bisa "000" (nominal) atau kosong (PIN). */
@Composable
fun NumberPad(onKey: (String) -> Unit, onBackspace: () -> Unit, withThousands: Boolean, modifier: Modifier = Modifier) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(if (withThousands) "000" else "", "0", "⌫"),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    if (k.isEmpty()) {
                        Spacer(Modifier.weight(1f).height(60.dp))
                    } else {
                        TextButton(
                            onClick = { if (k == "⌫") onBackspace() else onKey(k) },
                            modifier = Modifier.weight(1f).height(60.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.textButtonColors(containerColor = C.Ground, contentColor = C.Ink),
                        ) {
                            Text(k, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/** Titik-titik penanda jumlah digit PIN yang sudah diketik. */
@Composable
fun PinDots(length: Int, max: Int = 6) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(max) { i ->
            Box(
                Modifier.size(14.dp).clip(CircleShape).background(if (i < length) C.Ink else C.Line),
            )
        }
    }
}

@Composable
fun DueDatePicker(initial: Long?, onPick: (Long?) -> Unit, onDismiss: () -> Unit) {
    val initMillis = (initial ?: LocalDate.now().plusDays(7).toEpochDay()) * 86_400_000L
    val state = rememberDatePickerState(initialSelectedDateMillis = initMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val ms = state.selectedDateMillis
                onPick(ms?.let { java.time.Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() })
            }) { Text("Pilih") }
        },
        dismissButton = {
            TextButton(onClick = { onPick(null) }) { Text("Tanpa tempo") }
        },
    ) { DatePicker(state = state) }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = C.Muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp),
    )
}
