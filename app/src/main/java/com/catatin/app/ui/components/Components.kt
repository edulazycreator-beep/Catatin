@file:OptIn(ExperimentalMaterial3Api::class)

package com.catatin.app.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catatin.app.ui.theme.C
import com.catatin.app.util.initials
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun Avatar(name: String, size: Int = 40) {
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape).background(C.BrandSoft),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials(name), color = C.BrandInk, fontWeight = FontWeight.Bold, fontSize = (size * 0.35).sp)
    }
}

@Composable
fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1) },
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
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    height: Int = 56,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = contentColor),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

/** Tombol utama yang menyesuaikan mode terang/gelap (Simpan, Catat). */
@Composable
fun StrongButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    BigButton(text, C.Strong, modifier, contentColor = C.OnStrong, enabled = enabled, onClick = onClick)

@Composable
fun Tag(text: String, ink: Color = C.DebtInk, bg: Color = C.DebtSoft) {
    Text(
        text,
        color = ink,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * Keypad angka 3x4 dengan getaran halus tiap ketukan.
 * Tombol kiri bawah: "000" untuk nominal, atau [extraKey] (misalnya sidik jari) untuk PIN.
 */
@Composable
fun NumberPad(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    withThousands: Boolean,
    modifier: Modifier = Modifier,
    keyHeight: Int = 60,
    extraKey: (@Composable () -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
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
                        Box(Modifier.weight(1f).height(keyHeight.dp), contentAlignment = Alignment.Center) {
                            extraKey?.invoke()
                        }
                    } else {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (k == "⌫") onBackspace() else onKey(k)
                            },
                            modifier = Modifier.weight(1f).height(keyHeight.dp)
                                .then(if (k == "⌫") Modifier.semantics { contentDescription = "Hapus angka" } else Modifier),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.textButtonColors(containerColor = C.Ground, contentColor = C.Ink),
                        ) { Text(k, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

/** Titik-titik penanda jumlah digit PIN yang sudah diketik. */
@Composable
fun PinDots(length: Int, max: Int = 6) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.semantics { contentDescription = "$length dari $max angka terisi" },
    ) {
        repeat(max) { i ->
            Box(Modifier.size(14.dp).clip(CircleShape).background(if (i < length) C.Ink else C.Line))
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
                onPick(ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() })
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

/** Ilustrasi buku kasbon kosong dengan tanda tambah, digambar tanpa aset gambar. */
@Composable
fun EmptyBookIllustration(modifier: Modifier = Modifier) {
    val ink = C.Ink
    val surface = C.Surface
    val brand = C.Brand
    val lines = C.Line
    val debt = C.Debt
    val debtSoft = C.DebtSoft
    Canvas(modifier.size(180.dp, 150.dp)) {
        val s = size.width / 180f
        drawOval(lines, topLeft = Offset(20 * s, 128 * s), size = Size(140 * s, 16 * s))
        drawRoundRect(surface, topLeft = Offset(38 * s, 18 * s), size = Size(104 * s, 112 * s), cornerRadius = CornerRadius(10 * s))
        drawRoundRect(
            ink, topLeft = Offset(38 * s, 18 * s), size = Size(104 * s, 112 * s),
            cornerRadius = CornerRadius(10 * s), style = Stroke(2.5f * s),
        )
        drawRoundRect(brand, topLeft = Offset(38 * s, 18 * s), size = Size(18 * s, 112 * s), cornerRadius = CornerRadius(6 * s))
        listOf(56f to 46f, 40f to 64f, 50f to 82f, 30f to 100f).forEach { (w, y) ->
            drawLine(lines, Offset(68 * s, y * s), Offset((68 + w) * s, y * s), strokeWidth = 5 * s, cap = StrokeCap.Round)
        }
        drawCircle(debtSoft, radius = 22 * s, center = Offset(134 * s, 104 * s))
        drawCircle(debt, radius = 22 * s, center = Offset(134 * s, 104 * s), style = Stroke(2.5f * s))
        drawLine(debt, Offset(134 * s, 94 * s), Offset(134 * s, 114 * s), strokeWidth = 3 * s, cap = StrokeCap.Round)
        drawLine(debt, Offset(124 * s, 104 * s), Offset(144 * s, 104 * s), strokeWidth = 3 * s, cap = StrokeCap.Round)
    }
}

@Composable
fun Gap(h: Int) = Spacer(Modifier.height(h.dp))
