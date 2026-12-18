@file:OptIn(ExperimentalMaterial3Api::class)

package com.catatin.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catatin.app.data.ContactSummary
import com.catatin.app.data.ContactType
import com.catatin.app.data.Repository
import com.catatin.app.data.Settings
import com.catatin.app.ui.components.Avatar
import com.catatin.app.ui.components.EmptyBookIllustration
import com.catatin.app.ui.components.Gap
import com.catatin.app.ui.components.StrongButton
import com.catatin.app.ui.theme.C
import com.catatin.app.util.dueLabel
import com.catatin.app.util.formatMoney
import com.catatin.app.util.relativeDay
import com.catatin.app.util.today

private enum class Filter(val label: String) { OPEN("Belum lunas"), OVERDUE("Lewat tempo"), ALL("Semua") }

@Composable
fun DashboardScreen(
    settings: Settings,
    summaries: List<ContactSummary>,
    onOpenContact: (Long) -> Unit,
    onAddContact: (ContactType) -> Unit,
    onRecord: () -> Unit,
    onQuickRecord: (Long) -> Unit,
    onBill: (Long) -> Unit,
    onSettings: () -> Unit,
    onRestore: () -> Unit,
) {
    if (summaries.isEmpty()) {
        EmptyHome(settings.businessName, onAdd = { onAddContact(ContactType.CUSTOMER) }, onRestore = onRestore)
        return
    }

    val sym = settings.currencySymbol
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableStateOf(Filter.OPEN) }
    var query by rememberSaveable { mutableStateOf("") }
    val type = if (tab == 0) ContactType.CUSTOMER else ContactType.SUPPLIER
    val totals = remember(summaries) { Repository.totals(summaries) }
    val now = today()
    val ofType = summaries.filter { it.contact.type == type }

    val shown = ofType
        .filter { query.isBlank() || it.contact.name.contains(query.trim(), ignoreCase = true) }
        .filter {
            when (filter) {
                Filter.OPEN -> it.balance > 0
                Filter.OVERDUE -> it.isOverdue(now)
                Filter.ALL -> true
            }
        }
        .sortedWith(compareByDescending<ContactSummary> { it.isOverdue(now) }.thenByDescending { it.balance })

    // Geser bisa memicu aksi lebih dari sekali; abaikan pemicu beruntun.
    var lastSwipeAt by remember { mutableLongStateOf(0L) }
    fun once(action: () -> Unit) {
        val t = SystemClock.elapsedRealtime()
        if (t - lastSwipeAt > 800) { lastSwipeAt = t; action() }
    }

    Scaffold(
        containerColor = C.Ground,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onRecord,
                containerColor = C.Strong,
                contentColor = C.OnStrong,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Catat", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(settings.businessName.ifBlank { "Usaha saya" }, color = C.Muted, fontSize = 13.sp)
                        Text("Buku kasbon", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink)
                    }
                    IconButton(
                        onClick = onSettings,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(C.Surface)
                            .border(1.dp, C.Line, RoundedCornerShape(22.dp)),
                    ) { Icon(Icons.Filled.Settings, contentDescription = "Pengaturan", tint = C.Ink) }
                }
            }
            item { SummaryCard(tab, totals, sym) { tab = if (tab == 0) 1 else 0 } }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(if (tab == 0) "Cari dari ${ofType.size} pelanggan" else "Cari dari ${ofType.size} pemasok") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = C.Muted) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Hapus pencarian")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = C.Surface, focusedContainerColor = C.Surface,
                        unfocusedBorderColor = C.Line,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                )
            }
            item {
                val overdueCount = ofType.count { it.isOverdue(now) }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 10.dp),
                ) {
                    items(Filter.entries) { f ->
                        val label = if (f == Filter.OVERDUE && overdueCount > 0) "${f.label} · $overdueCount" else f.label
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = C.Surface,
                                selectedContainerColor = C.Strong,
                                selectedLabelColor = C.OnStrong,
                            ),
                        )
                    }
                }
            }
            if (shown.isEmpty()) item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        when {
                            ofType.isEmpty() -> if (type == ContactType.CUSTOMER) "Belum ada pelanggan." else "Belum ada pemasok."
                            query.isNotBlank() -> "Tidak ada nama \"${query.trim()}\"."
                            filter == Filter.OPEN -> "Semua sudah lunas."
                            else -> "Tidak ada yang lewat tempo."
                        },
                        color = C.Muted,
                    )
                    TextButton(onClick = { onAddContact(type) }) {
                        Text(if (type == ContactType.CUSTOMER) "+ Tambah pelanggan" else "+ Tambah pemasok", fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(shown, key = { it.contact.id }) { s ->
                SwipeRow(
                    canBill = s.contact.type == ContactType.CUSTOMER && s.balance > 0,
                    onRecord = { once { onQuickRecord(s.contact.id) } },
                    onBill = { once { onBill(s.contact.id) } },
                ) {
                    ContactRow(s, sym, now, onClick = { onOpenContact(s.contact.id) }, onAdd = { onQuickRecord(s.contact.id) })
                }
            }
            if (shown.isNotEmpty()) item {
                Text(
                    if (type == ContactType.CUSTOMER) "Geser ke kanan untuk Catat, ke kiri untuk Tagih" else "Geser ke kanan untuk Catat",
                    color = C.Muted, fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
                TextButton(onClick = { onAddContact(type) }) {
                    Text(if (type == ContactType.CUSTOMER) "+ Tambah pelanggan" else "+ Tambah pemasok")
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(tab: Int, totals: com.catatin.app.data.Totals, sym: String, onSwitch: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Brand)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (tab == 0) "Total piutang" else "Utang ke pemasok", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                Text(
                    formatMoney(if (tab == 0) totals.receivable else totals.payable, sym),
                    color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (tab == 0) {
                    Text("${totals.customersWithDebt} pelanggan", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    if (totals.overdueCustomers > 0) {
                        Text(
                            "${totals.overdueCustomers} lewat tempo",
                            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        // Tab pelanggan/pemasok yang ringkas di bawah kartu.
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Pelanggan", "Pemasok").forEachIndexed { i, label ->
                val sel = i == tab
                Box(
                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (sel) C.Surface else Color.Transparent)
                        .border(1.dp, if (sel) C.Line else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { if (!sel) onSwitch() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (i == 1 && tab == 0) "$label · ${formatMoney(totals.payable, sym)}"
                        else if (i == 0 && tab == 1) "$label · ${formatMoney(totals.receivable, sym)}"
                        else label,
                        color = if (sel) C.Ink else C.Muted, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Baris yang bisa digeser: kanan untuk Catat (oranye), kiri untuk Tagih (hijau). Baris kembali ke tempatnya. */
@Composable
private fun SwipeRow(canBill: Boolean, onRecord: () -> Unit, onBill: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            when (v) {
                SwipeToDismissBoxValue.StartToEnd -> onRecord()
                SwipeToDismissBoxValue.EndToStart -> onBill()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = canBill,
        modifier = Modifier.padding(bottom = 8.dp),
        backgroundContent = {
            val toRight = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val toLeft = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                    .background(if (toLeft) C.Brand else C.Debt)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (toLeft) Arrangement.End else Arrangement.Start,
            ) {
                if (toRight) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Catat", color = Color.White, fontWeight = FontWeight.Bold)
                }
                if (toLeft) {
                    Text("Tagih", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.Send, contentDescription = null, tint = Color.White)
                }
            }
        },
    ) { content() }
}

@Composable
private fun ContactRow(s: ContactSummary, sym: String, now: Long, onClick: () -> Unit, onAdd: () -> Unit) {
    val overdue = s.isOverdue(now)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface)
            .border(1.dp, C.Line, RoundedCornerShape(16.dp)).clickable(onClick = onClick)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(s.contact.name)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.contact.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val sub = when {
                s.nearestDue != null -> dueLabel(s.nearestDue)
                s.lastDate != null -> "Terakhir " + relativeDay(s.lastDate)
                else -> "Belum ada transaksi"
            }
            Text(
                sub, fontSize = 12.sp, maxLines = 1,
                color = if (overdue) C.DebtInk else C.Muted,
                fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
        Text(
            if (s.balance <= 0 && s.ledger.isNotEmpty()) "Lunas" else formatMoney(s.balance, sym),
            fontSize = 15.sp, fontWeight = FontWeight.Bold,
            color = if (s.balance <= 0) C.BrandInk else C.Ink,
        )
        Spacer(Modifier.width(6.dp))
        IconButton(
            onClick = onAdd,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(C.Ground),
        ) { Icon(Icons.Filled.Add, contentDescription = "Catat transaksi ${s.contact.name}", tint = C.Ink) }
    }
}

/** Layar pertama untuk pengguna yang belum punya kontak sama sekali. */
@Composable
private fun EmptyHome(business: String, onAdd: () -> Unit, onRestore: () -> Unit) {
    Column(Modifier.fillMaxSize().background(C.Ground).padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(business.ifBlank { "Usaha saya" }, color = C.Muted, fontSize = 13.sp)
        Text("Buku kasbon", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink)
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyBookIllustration()
            Gap(14)
            Text("Buku kasbon Anda masih kosong", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink)
            Gap(10)
            Text(
                "Tambahkan pelanggan yang sering ngebon. Cukup nama saja, nomor WhatsApp bisa menyusul.",
                color = C.Muted, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface)
                .border(1.dp, C.Line, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            listOf("Tambah pelanggan", "Catat utang dengan keypad", "Tagih lewat WhatsApp saat jatuh tempo")
                .forEachIndexed { i, t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).background(C.BrandSoft),
                            contentAlignment = Alignment.Center,
                        ) { Text("${i + 1}", color = C.BrandInk, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) }
                        Spacer(Modifier.width(12.dp))
                        Text(t, color = C.Ink, fontSize = 14.sp)
                    }
                }
        }
        Gap(16)
        StrongButton("+ Tambah pelanggan pertama", Modifier.fillMaxWidth(), onClick = onAdd)
        TextButton(onClick = onRestore, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Pulihkan dari backup", color = C.BrandInk, fontWeight = FontWeight.Bold)
        }
    }
}
