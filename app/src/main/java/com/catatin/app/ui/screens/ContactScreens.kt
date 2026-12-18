@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.catatin.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catatin.app.data.ContactEntity
import com.catatin.app.data.ContactSummary
import com.catatin.app.data.ContactType
import com.catatin.app.data.TxKind
import com.catatin.app.ui.components.BackTopBar
import com.catatin.app.ui.components.BigButton
import com.catatin.app.ui.components.SectionLabel
import com.catatin.app.ui.components.Tag
import com.catatin.app.ui.theme.C
import com.catatin.app.util.dueLabel
import com.catatin.app.util.formatDay
import com.catatin.app.util.formatMoney
import com.catatin.app.util.today

@Composable
fun ContactDetailScreen(
    summary: ContactSummary,
    currency: String,
    onBack: () -> Unit,
    onRecord: (TxKind) -> Unit,
    onBill: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDeleteTx: (Long) -> Unit,
) {
    val context = LocalContext.current
    val c = summary.contact
    val isCustomer = c.type == ContactType.CUSTOMER
    var menu by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }
    var deleteTxId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = C.Ground,
        topBar = {
            BackTopBar(c.name, onBack) {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Menu") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Ubah kontak") }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Arsipkan") }, onClick = { menu = false; confirmArchive = true })
                }
            }
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(C.Surface).navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BigButton(if (isCustomer) "Beri utang" else "Ambil barang", C.Debt, Modifier.weight(1f)) {
                    onRecord(TxKind.DEBT)
                }
                BigButton(if (isCustomer) "Terima bayar" else "Bayar", C.Ink, Modifier.weight(1f)) {
                    onRecord(TxKind.PAYMENT)
                }
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Surface).padding(18.dp),
                ) {
                    Text(if (isCustomer) "Sisa utang pelanggan" else "Sisa utang saya", color = C.Muted, fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (summary.balance < 0) formatMoney(-summary.balance, currency) + " lebih bayar"
                            else formatMoney(summary.balance, currency),
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (summary.balance <= 0) C.Brand else C.Ink,
                        )
                    }
                    summary.nearestDue?.let { due ->
                        Spacer(Modifier.height(4.dp))
                        if (due < today()) Tag(dueLabel(due)) else Text(dueLabel(due), color = C.Muted, fontSize = 13.sp)
                    }
                    c.phone?.let { Text(it, color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isCustomer) {
                            BigButton("Tagih via WA", C.Brand, Modifier.weight(1f), enabled = summary.balance > 0) { onBill() }
                        }
                        OutlinedButton(
                            onClick = {
                                c.phone?.let { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) }
                            },
                            enabled = c.phone != null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) { Text("Telepon", fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
            item { SectionLabel("Riwayat") }
            if (summary.ledger.isEmpty()) item {
                Text("Belum ada transaksi.", color = C.Muted, modifier = Modifier.padding(vertical = 16.dp))
            }
            items(summary.ledger, key = { it.tx.id }) { e ->
                val debt = e.tx.kind == TxKind.DEBT
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp))
                        .background(C.Surface)
                        .combinedClickable(onClick = {}, onLongClick = { deleteTxId = e.tx.id })
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            e.tx.note ?: if (debt) (if (isCustomer) "Utang" else "Ambil barang") else "Pembayaran",
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        )
                        val due = e.tx.dueDate?.let { " · tempo ${formatDay(it)}" } ?: ""
                        Text(
                            "${formatDay(e.tx.date)} · saldo ${formatMoney(e.balanceAfter, currency)}$due",
                            color = C.Muted, fontSize = 12.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        (if (debt) "+" else "−") + formatMoney(e.tx.amount, currency),
                        color = if (debt) C.Debt else C.Brand,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    )
                }
            }
            item {
                Text(
                    "Tekan lama sebuah transaksi untuk menghapusnya.",
                    color = C.Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp),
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

    deleteTxId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteTxId = null },
            title = { Text("Hapus transaksi ini?") },
            text = { Text("Saldo akan dihitung ulang tanpa transaksi ini.") },
            confirmButton = { TextButton(onClick = { deleteTxId = null; onDeleteTx(id) }) { Text("Hapus", color = C.Debt) } },
            dismissButton = { TextButton(onClick = { deleteTxId = null }) { Text("Batal") } },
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
            BigButton("Simpan", C.Ink, Modifier.fillMaxWidth(), enabled = name.isNotBlank()) {
                onSave(name, phone.ifBlank { null }, type)
            }
        }
    }
}
