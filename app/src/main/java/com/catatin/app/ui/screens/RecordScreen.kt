@file:OptIn(ExperimentalMaterial3Api::class)

package com.catatin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catatin.app.data.ContactSummary
import com.catatin.app.data.ContactType
import com.catatin.app.data.TxKind
import com.catatin.app.ui.components.Avatar
import com.catatin.app.ui.components.BackTopBar
import com.catatin.app.ui.components.BigButton
import com.catatin.app.ui.components.DueDatePicker
import com.catatin.app.ui.components.NumberPad
import com.catatin.app.ui.components.StrongButton
import com.catatin.app.ui.theme.C
import com.catatin.app.util.formatDay
import com.catatin.app.util.formatMoney
import com.catatin.app.util.today

private const val MAX_AMOUNT = 999_999_999_999L

@Composable
fun RecordScreen(
    summaries: List<ContactSummary>,
    initialContactId: Long,
    initialKind: TxKind,
    currency: String,
    onBack: () -> Unit,
    onCreateContact: (name: String, done: (Long) -> Unit) -> Unit,
    onSave: (contactId: Long, kind: TxKind, amount: Long, note: String?, date: Long, due: Long?) -> Unit,
) {
    var contactId by rememberSaveable { mutableLongStateOf(initialContactId) }
    var kind by rememberSaveable { mutableStateOf(initialKind) }
    var amount by rememberSaveable { mutableLongStateOf(0L) }
    var note by rememberSaveable { mutableStateOf("") }
    var due by rememberSaveable { mutableStateOf<Long?>(null) }
    var picking by remember { mutableStateOf(initialContactId == 0L) }
    var editingNote by remember { mutableStateOf(false) }
    var pickingDue by remember { mutableStateOf(false) }

    val summary = summaries.firstOrNull { it.contact.id == contactId }
    val isCustomer = summary?.contact?.type != ContactType.SUPPLIER
    val debtLabel = if (isCustomer) "Beri utang" else "Ambil barang"
    val payLabel = if (isCustomer) "Terima bayar" else "Bayar"
    val kindColor = if (kind == TxKind.DEBT) C.DebtInk else C.BrandInk
    val after = (summary?.balance ?: 0L) + if (kind == TxKind.DEBT) amount else -amount

    fun add(v: Long) { amount = (amount + v).coerceAtMost(MAX_AMOUNT) }

    Scaffold(
        containerColor = C.Surface,
        topBar = { BackTopBar("Catat transaksi", onBack) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Kontak terpilih
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Ground)
                    .border(1.dp, C.Line, RoundedCornerShape(14.dp)).clickable { picking = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (summary != null) {
                    Avatar(summary.contact.name, 36)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(summary.contact.name, fontWeight = FontWeight.SemiBold, color = C.Ink)
                        Text("Sisa utang ${formatMoney(summary.balance, currency)}", color = C.Muted, fontSize = 12.sp)
                    }
                    Text("Ganti", color = C.BrandInk, fontWeight = FontWeight.SemiBold)
                } else {
                    Text("Pilih pelanggan atau pemasok", color = C.Muted, modifier = Modifier.weight(1f))
                    Text("Pilih", color = C.BrandInk, fontWeight = FontWeight.SemiBold)
                }
            }

            // Jenis transaksi
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Ground).padding(4.dp)) {
                listOf(TxKind.DEBT to debtLabel, TxKind.PAYMENT to payLabel).forEach { (k, label) ->
                    val selected = kind == k
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(11.dp))
                            .background(if (selected) (if (k == TxKind.DEBT) C.Debt else C.Brand) else Color.Transparent)
                            .clickable { kind = k; if (k == TxKind.PAYMENT) due = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, color = if (selected) Color.White else C.Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Nominal
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nominal", color = C.Muted, fontSize = 13.sp)
                val shown = formatMoney(amount, currency)
                // Huruf mengecil untuk nominal panjang agar tidak terpotong di HP kecil.
                val size = when {
                    shown.length <= 10 -> 44.sp
                    shown.length <= 13 -> 36.sp
                    else -> 30.sp
                }
                Text(
                    shown,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = size),
                    color = kindColor, textAlign = TextAlign.Center, maxLines = 1,
                )
                if (summary != null && amount > 0) {
                    Text("Sisa utang jadi ${formatMoney(after, currency)}", color = C.Muted, fontSize = 13.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { editingNote = true }, modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                ) { Text(note.ifBlank { "+ Catatan" }, maxLines = 1, color = C.Ink) }
                OutlinedButton(
                    onClick = { pickingDue = true }, enabled = kind == TxKind.DEBT,
                    modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp),
                ) { Text(due?.let { "Tempo: ${formatDay(it)}" } ?: "Jatuh tempo", maxLines = 1, color = C.Ink) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5_000L, 10_000L, 20_000L, 50_000L).forEach { v ->
                    OutlinedButton(
                        onClick = { add(v) }, modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) { Text("+${v / 1000}rb", fontSize = 13.sp, color = C.Ink) }
                }
            }

            Spacer(Modifier.weight(1f))
            NumberPad(
                onKey = { k ->
                    val next = (amount.toString().trimStart('0') + k).take(12)
                    amount = next.toLongOrNull()?.coerceAtMost(MAX_AMOUNT) ?: 0L
                },
                onBackspace = { amount /= 10 },
                withThousands = true,
                modifier = Modifier.fillMaxWidth(),
            )
            StrongButton("Simpan", Modifier.fillMaxWidth(), enabled = summary != null && amount > 0) {
                onSave(contactId, kind, amount, note.ifBlank { null }, today(), if (kind == TxKind.DEBT) due else null)
            }
        }
    }

    if (picking) ContactPicker(
        summaries = summaries,
        currency = currency,
        onPick = { contactId = it; picking = false },
        onCreate = { name -> onCreateContact(name) { id -> contactId = id; picking = false } },
        onDismiss = { picking = false; if (summary == null) onBack() },
    )

    if (editingNote) {
        var draft by remember { mutableStateOf(note) }
        AlertDialog(
            onDismissRequest = { editingNote = false },
            title = { Text("Catatan") },
            text = {
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it.take(120) },
                    placeholder = { Text("Misal: beras 5 kg, minyak") }, modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = { TextButton(onClick = { note = draft; editingNote = false }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { editingNote = false }) { Text("Batal") } },
        )
    }

    if (pickingDue) DueDatePicker(
        initial = due,
        onPick = { due = it; pickingDue = false },
        onDismiss = { pickingDue = false },
    )
}

@Composable
private fun ContactPicker(
    summaries: List<ContactSummary>,
    currency: String,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val list = summaries
        .filter { query.isBlank() || it.contact.name.contains(query.trim(), ignoreCase = true) }
        .sortedWith(compareByDescending<ContactSummary> { it.lastDate ?: 0L })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih kontak") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    placeholder = { Text("Cari atau ketik nama baru") }, modifier = Modifier.fillMaxWidth(),
                )
                if (query.isNotBlank() && list.none { it.contact.name.equals(query.trim(), ignoreCase = true) }) {
                    TextButton(onClick = { onCreate(query.trim()) }) {
                        Text("+ Tambah pelanggan \"${query.trim()}\"", fontWeight = FontWeight.Bold, color = C.BrandInk)
                    }
                }
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(list, key = { it.contact.id }) { s ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(s.contact.id) }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(s.contact.name, 32)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.contact.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (s.contact.type == ContactType.SUPPLIER) "Pemasok" else "Pelanggan",
                                    color = C.Muted, fontSize = 12.sp,
                                )
                            }
                            Text(formatMoney(s.balance, currency), fontSize = 13.sp)
                        }
                    }
                }
                if (summaries.isEmpty() && query.isBlank()) {
                    Text("Belum ada kontak. Ketik nama untuk menambah.", color = C.Muted, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
    )
}
