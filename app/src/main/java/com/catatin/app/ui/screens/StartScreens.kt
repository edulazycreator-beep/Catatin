package com.catatin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.catatin.app.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.catatin.app.ui.components.StrongButton
import com.catatin.app.ui.components.NumberPad
import com.catatin.app.ui.components.PinDots
import com.catatin.app.ui.theme.C

/** Pilihan mata uang: simbol dan kode negara WhatsApp. */
val CURRENCIES = listOf(
    Triple("Rp", "62", "Rupiah (Indonesia)"),
    Triple("B$", "673", "Dolar Brunei"),
    Triple("RM", "60", "Ringgit (Malaysia)"),
)

@Composable
fun OnboardingScreen(onDone: (business: String, currency: String, country: String, pin: String?) -> Unit) {
    var business by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(CURRENCIES.first()) }
    var usePin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    val pinOk = !usePin || pin.length in 4..6

    Column(
        Modifier.fillMaxSize().background(C.Surface).safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Catatin", style = MaterialTheme.typography.headlineMedium, color = C.BrandInk)
        Text(
            "Buku kasbon digital. Catat utang pelanggan dalam hitungan detik, lalu tagih lewat WhatsApp.",
            style = MaterialTheme.typography.bodyLarge, color = C.Muted,
        )
        OutlinedTextField(
            value = business, onValueChange = { business = it },
            label = { Text("Nama usaha") }, placeholder = { Text("Misal: Warung Bu Sari") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Text("Mata uang", fontWeight = FontWeight.Bold, color = C.Ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CURRENCIES.forEach { c ->
                FilterChip(selected = currency == c, onClick = { currency = c }, label = { Text(c.first) })
            }
        }
        Text(currency.third, color = C.Muted, style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kunci dengan PIN", fontWeight = FontWeight.Bold, color = C.Ink)
                Text("Catatan tidak bisa dibuka orang lain", color = C.Muted, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = usePin, onCheckedChange = { usePin = it })
        }
        if (usePin) {
            OutlinedTextField(
                value = pin, onValueChange = { v -> pin = v.filter { it.isDigit() }.take(6) },
                label = { Text("PIN 4–6 angka") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(8.dp))
        StrongButton("Mulai mencatat", Modifier.fillMaxWidth(), enabled = pinOk) {
            onDone(business, currency.first, currency.second, if (usePin) pin else null)
        }
    }
}

@Composable
fun LockScreen(
    business: String,
    tryUnlock: (String) -> Boolean,
    /** Null kalau sidik jari tidak aktif atau tidak tersedia. */
    onBiometric: (() -> Unit)?,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }

    val bioKey: (@Composable () -> Unit)? = if (onBiometric != null) {
        {
            IconButton(
                onClick = onBiometric,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(C.BrandSoft),
            ) { Icon(painterResource(R.drawable.ic_fingerprint), contentDescription = "Buka dengan sidik jari", tint = C.BrandInk) }
        }
    } else {
        null
    }

    // Langsung tawarkan sidik jari saat layar kunci muncul.
    LaunchedEffect(Unit) { onBiometric?.invoke() }

    LaunchedEffect(pin) {
        // PIN boleh 4–6 digit: coba buka di setiap panjang yang sah.
        if (pin.length >= 4) {
            if (tryUnlock(pin)) return@LaunchedEffect
            if (pin.length == 6) { error = true; pin = "" }
        }
    }

    Column(
        Modifier.fillMaxSize().background(C.Surface).safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(C.Brand),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White) }
        Spacer(Modifier.height(16.dp))
        Text(business.ifBlank { "Catatin" }, style = MaterialTheme.typography.titleLarge, color = C.Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            when {
                error -> "PIN salah, coba lagi"
                onBiometric != null -> "Sentuh sensor sidik jari atau masukkan PIN"
                else -> "Masukkan PIN"
            },
            color = if (error) C.DebtInk else C.Muted,
        )
        Spacer(Modifier.height(28.dp))
        PinDots(pin.length)
        Spacer(Modifier.weight(1f))
        NumberPad(
            onKey = { if (pin.length < 6) { pin += it; error = false } },
            onBackspace = { pin = pin.dropLast(1) },
            withThousands = false,
            keyHeight = 62,
            modifier = Modifier.fillMaxWidth(),
            extraKey = bioKey,
        )
        TextButton(onClick = { forgot = true }, modifier = Modifier.padding(top = 8.dp)) {
            Text("Lupa PIN?", color = C.Muted)
        }
    }

    if (forgot) AlertDialog(
        onDismissRequest = { forgot = false },
        title = { Text("Lupa PIN") },
        text = {
            Text(
                "Demi keamanan, PIN tidak bisa diatur ulang dari sini. Hapus data Catatin lewat Pengaturan Android " +
                    "(Aplikasi › Catatin › Penyimpanan › Hapus data), lalu pulihkan dari berkas backup terakhir.",
            )
        },
        confirmButton = { TextButton(onClick = { forgot = false }) { Text("Mengerti") } },
    )
}
