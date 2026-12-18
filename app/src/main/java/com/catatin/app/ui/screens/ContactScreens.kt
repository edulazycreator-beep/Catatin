@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.catatin.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catatin.app.data.ContactEntity
import com.catatin.app.data.ContactSummary
import com.catatin.app.data.ContactType
import com.catatin.app.data.LedgerEntry
import com.catatin.app.data.TxKind
import com.catatin.app.ui.components.BackTopBar
import com.catatin.app.ui.components.BigButton
import com.catatin.app.ui.components.StrongButton
import com.catatin.app.ui.components.Tag
import com.catatin.app.ui.theme.C
import com.catatin.app.util.dueLabel
import com.catatin.app.util.formatMoney
import com.catatin.app.util.today
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val idLocale = Locale("id", "ID")
private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)

private data class MonthGroup(val month: YearMonth, val entries: List<LedgerEntry>, val debt: Long, val paid: Long)

private fun groupByMonth(ledger: List<LedgerEntry>): List<MonthGroup> =
    ledger.groupBy { YearMonth.from(LocalDate.ofEpochDay(it.tx.date)) }
        .map { (m, list) ->
            MonthGroup(
                month = m,
                entries = list,
                debt = list.filter { it.tx.kind == TxKind.DEBT }.sumOf { it.tx.amount },
                paid = list.filter { it.tx.kind == TxKind.PAYMENT }.sumOf { it.tx.amount },
            )
        }
        .sortedByDescending { it.month }

/** Judul transaksi yang dipakai di daftar dan di pesan hapus. */
fun txLabel(e: LedgerEntry, isCustomer: Boolean): String =
    e.tx.note ?: if (e.tx.kind == TxKind.DEBT) (if (isCustomer) "Utang" else "Ambil barang") else "Pembayaran"

@Composable
fun ContactDetailScreen(
    summary: ContactSummary,
    currency: String,
    onBack: () -> Unit,
    onRecord: (TxKind) -> Unit,
    onBill: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDeleteTx: (id: Long, label: String) -> Unit,
) {
    val context = LocalContext.current
    val c = summary.contact
    val isCustomer = c.type == ContactType.CUSTOMER
    var menu by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<LedgerEntry?>(null) }
    val groups = remember(summary.ledger) { groupByMonth(summary.ledger) }

    Scaffold(
        containerColor = C.Ground,
        topBar = {
            BackTopBar(c.name, onBack) {
                if (isCustomer && summary.balance > 0) {
                    Button(
                        onClick = onBill,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = C.Brand, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(40.dp),
                    ) { Text("Tagih WA", fontWeight = FontWeight.Bold) }
                }
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Menu lainnya") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (c.phone != null) DropdownMenuItem(text = { Text("Telepon ${c.phone}") }, onClick = {
                        menu = false
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}")))
                    })
                    DropdownMenuItem(text = { Text("Ubah kontak") }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Arsipkan") }, onClick = { menu = false; confirmArchive = true })
                }
            }
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(C.Surface).padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BigButton(if (isCustomer) "Beri utang" else "Ambil barang", C.Debt, Modifier.weight(1f)) {
                    onRecord(TxKind.DEBT)
                }
                StrongButton(if (isCustomer) "Terima bayar" else "Bayar", Modifier.weight(1f)) {
                    onRecord(TxKind.PAYMENT)
                }
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
        ) {
            item {
                Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    Text(if (isCustomer) "Sisa utang pelanggan" else "Sisa utang saya", color = C.Muted, fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (summary.balance < 0) formatMoney(-summary.balance, currency) else formatMoney(summary.balance, currency),
                            fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (summary.balance <= 0) C.BrandInk else C.Ink,
                        )
                        Spacer(Modifier.width(10.dp))
                        when {
                            summary.balance < 0 -> Tag("Lebih bayar", ink = C.BrandInk, bg = C.BrandSoft)
                            summary.balance == 0L && summary.ledger.isNotEmpty() -> Tag("Lunas", ink = C.BrandInk, bg = C.BrandSoft)
                            summary.nearestDue != null && summary.nearestDue < today() -> Tag(dueLabel(summary.nearestDue))
                        }
                    }
                    summary.nearestDue?.let { due ->
                        if (due >= today()) Text(dueLabel(due), color = C.Muted, fontSize = 13.sp)
                    }
                }
            }
            if (summary.ledger.isEmpty()) item {
                Text(
                    "Belum ada transaksi. Mulai dengan tombol di bawah.",
                    color = C.Muted, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                )
            }
            groups.forEach { g ->
                item(key = "m-${g.month}") {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            g.month.format(monthFmt).replaceFirstChar { it.uppercase() },
                            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = C.Ink, modifier = Modifier.weight(1f),
                        )
                        if (g.debt > 0) Text("+" + formatMoney(g.debt, currency), color = C.DebtInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        if (g.debt > 0 && g.paid > 0) Text(" · ", color = C.Muted, fontSize = 12.sp)
                        if (g.paid > 0) Text("−" + formatMoney(g.paid, currency), color = C.BrandInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                item(key = "g-${g.month}") {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface)
                            .border(1.dp, C.Line, RoundedCornerShape(16.dp)),
                    ) {
                        g.entries.forEachIndexed { i, e ->
                            if (i > 0) HorizontalDivider(color = C.Line)
                            LedgerRow(e, isCustomer, currency) { deleting = e }
                        }
                    }
                }
            }
            if (summary.ledger.isNotEmpty()) item {
                Text(
                    "Tekan lama sebuah transaksi untuk menghapusnya.",
                    color = C.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }

    if (confirmArchive) AlertDialog(
        onDismissRequest = { confirmArchive = false },
        title = { Text("Arsipkan ${c.name}?") },
        text = { Text("Kontak disembunyikan dari daftar. Riwayatnya tetap tersimpan di backup.") },
        confirmButton = { TextButton(onClick = { confirmArchive = false; onArchive() }) { Text("Arsipkan") } },
        dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("Batal") } },
    )

    deleting?.let { e ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus \"${txLabel(e, isCustomer)}\"?") },
            text = { Text("Saldo dihitung ulang tanpa transaksi ini. Anda bisa mengurungkannya sesaat setelah menghapus.") },
            confirmButton = {
                TextButton(onClick = { deleting = null; onDeleteTx(e.tx.id, txLabel(e, isCustomer)) }) {
                    Text("Hapus", color = C.DebtInk)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun LedgerRow(e: LedgerEntry, isCustomer: Boolean, currency: String, onLongPress: () -> Unit) {
    val debt = e.tx.kind == TxKind.DEBT
    val d = LocalDate.ofEpochDay(e.tx.date)
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = {}, onLongClick = onLongPress)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${d.dayOfMonth}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = C.Ink)
            Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, idLocale), fontSize = 11.sp, color = C.Muted)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(txLabel(e, isCustomer), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = C.Ink)
            val due = e.tx.dueDate?.let { " · tempo ${com.catatin.app.util.formatDay(it)}" } ?: ""
            Text("saldo ${formatMoney(e.balanceAfter, currency)}$due", color = C.Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            (if (debt) "+" else "−") + formatMoney(e.tx.amount, currency),
            color = if (debt) C.DebtInk else C.BrandInk,
            fontWeight = FontWeight.Bold, fontSize = 15.sp,
        )
    }
}

/** Tambah atau ubah kontak. [existing] null berarti kontak baru. */
@Composable
fun ContactEditScreen(
    existing: ContactEntity?,
    initialType: ContactType,
    onBack: () -> Unit,
    onSave: (name: String, phone: String?, type: ContactType) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: initialType) }

    Scaffold(
        containerColor = C.Surface,
        topBar = { BackTopBar(if (existing == null) "Kontak baru" else "Ubah kontak", onBack) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = type == ContactType.CUSTOMER, onClick = { type = ContactType.CUSTOMER }, label = { Text("Pelanggan") })
                FilterChip(selected = type == ContactType.SUPPLIER, onClick = { type = ContactType.SUPPLIER }, label = { Text("Pemasok") })
            }
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text("Nama") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone, onValueChange = { phone = it }, label = { Text("Nomor WhatsApp (opsional)") },
                placeholder = { Text("0812…") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.weight(1f))
            StrongButton("Simpan", Modifier.fillMaxWidth(), enabled = name.isNotBlank()) {
                onSave(name, phone.ifBlank { null }, type)
            }
        }
    }
}
