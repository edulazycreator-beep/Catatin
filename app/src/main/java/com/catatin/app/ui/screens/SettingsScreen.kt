@file:OptIn(ExperimentalMaterial3Api::class)

package com.catatin.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import com.catatin.app.data.Settings
import com.catatin.app.ui.components.BackTopBar
import com.catatin.app.ui.components.SectionLabel
import com.catatin.app.ui.theme.C
import java.time.LocalDate

@Composable
fun SettingsScreen(
    settings: Settings,
    onBack: () -> Unit,
    onBusiness: (String) -> Unit,
    onCurrency: (symbol: String, country: String) -> Unit,
    onReminders: (Boolean) -> Unit,
    biometricAvailable: Boolean,
    onBiometric: (Boolean) -> Unit,
    onPin: (String?) -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
) {
    var editingName by remember { mutableStateOf(false) }
    var editingPin by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(onExport)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) confirmImport = it
    }

    Scaffold(containerColor = C.Surface, topBar = { BackTopBar("Pengaturan", onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            SectionLabel("Usaha")
            SettingRow("Nama usaha", settings.businessName.ifBlank { "Belum diisi" }) { editingName = true }
            Text("Mata uang", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                CURRENCIES.forEach { c ->
                    FilterChip(
                        selected = settings.currencySymbol == c.first,
                        onClick = { onCurrency(c.first, c.second) },
                        label = { Text(c.first) },
                    )
                }
            }
            Text(
                "Kode negara WhatsApp: +${settings.countryCode}. Nomor yang diawali 0 diubah otomatis.",
                color = C.Muted, fontSize = 12.sp,
            )

            SectionLabel("Keamanan dan pengingat")
            SettingRow("Kunci PIN", if (settings.pinHash != null) "Aktif · ketuk untuk mengubah" else "Nonaktif") {
                editingPin = true
            }
            if (settings.pinHash != null && biometricAvailable) {
                HorizontalDivider(color = C.Line)
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Buka dengan sidik jari", fontWeight = FontWeight.SemiBold)
                        Text("PIN tetap bisa dipakai kapan saja", color = C.Muted, fontSize = 12.sp)
                    }
                    Switch(checked = settings.biometricEnabled, onCheckedChange = onBiometric)
                }
            }
            HorizontalDivider(color = C.Line)
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pengingat jatuh tempo", fontWeight = FontWeight.SemiBold)
                    Text("Notifikasi harian untuk tempo hari ini dan besok", color = C.Muted, fontSize = 12.sp)
                }
                Switch(checked = settings.remindersEnabled, onCheckedChange = onReminders)
            }

            SectionLabel("Backup")
            Text(
                "Simpan berkas backup ke Google Drive atau penyimpanan lain lewat pemilih file. Lakukan rutin agar data aman saat ganti HP.",
                color = C.Muted, fontSize = 12.sp,
            )
            SettingRow("Buat backup", "Simpan semua data ke berkas .json") {
                exportLauncher.launch("catatin-backup-${LocalDate.now()}.json")
            }
            HorizontalDivider(color = C.Line)
            SettingRow("Pulihkan dari backup", "Mengganti semua data di HP ini") {
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }
            Text("Catatin 0.2.0", color = C.Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 24.dp))
        }
    }

    if (editingName) {
        var draft by remember { mutableStateOf(settings.businessName) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            title = { Text("Nama usaha") },
            text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { onBusiness(draft); editingName = false }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { editingName = false }) { Text("Batal") } },
        )
    }

    if (editingPin) {
        var draft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingPin = false },
            title = { Text("PIN baru") },
            text = {
                OutlinedTextField(
                    value = draft, onValueChange = { v -> draft = v.filter { it.isDigit() }.take(6) },
                    label = { Text("4–6 angka") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
            },
            confirmButton = {
                TextButton(enabled = draft.length in 4..6, onClick = { onPin(draft); editingPin = false }) { Text("Simpan") }
            },
            dismissButton = {
                Row {
                    if (settings.pinHash != null) TextButton(onClick = { onPin(null); editingPin = false }) {
                        Text("Hapus PIN", color = C.DebtInk)
                    }
                    TextButton(onClick = { editingPin = false }) { Text("Batal") }
                }
            },
        )
    }

    confirmImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmImport = null },
            title = { Text("Pulihkan dari backup?") },
            text = { Text("Semua kontak dan transaksi di HP ini akan diganti dengan isi berkas backup. Tindakan ini tidak bisa dibatalkan.") },
            confirmButton = {
                TextButton(onClick = { onImport(uri); confirmImport = null }) { Text("Pulihkan", color = C.DebtInk) }
            },
            dismissButton = { TextButton(onClick = { confirmImport = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun SettingRow(title: String, sub: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text(sub, color = C.Muted, fontSize = 12.sp)
    }
}
