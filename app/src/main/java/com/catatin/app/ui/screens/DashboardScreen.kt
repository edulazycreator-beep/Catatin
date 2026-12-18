@file:OptIn(ExperimentalMaterial3Api::class)

package com.catatin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.catatin.app.ui.components.Tag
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
    onSettings: () -> Unit,
) {
    val sym = settings.currencySymbol
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableStateOf(Filter.OPEN) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val type = if (tab == 0) ContactType.CUSTOMER else ContactType.SUPPLIER
    val totals = remember(summaries) { Repository.totals(summaries) }
    val now = today()

    val shown = summaries
        .filter { it.contact.type == type }
        .filter { query.isBlank() || it.contact.name.contains(query.trim(), ignoreCase = true) }
        .filter {
            when (filter) {
                Filter.OPEN -> it.balance > 0
                Filter.OVERDUE -> it.isOverdue(now)
                Filter.ALL -> true
            }
        }
        .sortedWith(compareByDescending<ContactSummary> { it.isOverdue(now) }.thenByDescending { it.balance })

    Scaffold(
        containerColor = C.Ground,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onRecord,
                containerColor = C.Ink,
                contentColor = Color.White,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Catat", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(settings.businessName.ifBlank { "Usaha saya" }, color = C.Muted, fontSize = 13.sp)
                        Text("Buku kasbon", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                        Icon(Icons.Filled.Search, contentDescription = "Cari")
                    }
                    IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = "Pengaturan") }
                }
            }
            item {
                HeroCard(
                    title = if (tab == 0) "Total piutang pelanggan" else "Total utang ke pemasok",
                    amount = formatMoney(if (tab == 0) totals.receivable else totals.payable, sym),
                    sub = if (tab == 0) "dari ${totals.customersWithDebt} pelanggan" else "yang harus dibayar",
                    leftLabel = if (tab == 0) "Utang ke pemasok" else "Piutang pelanggan",
                    leftValue = formatMoney(if (tab == 0) totals.payable else totals.receivable, sym),
                    rightLabel = "Lewat jatuh tempo",
                    rightValue = "${totals.overdueCustomers} pelanggan",
                )
            }
            item {
                Spacer(Modifier.height(16.dp))
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.Transparent,
                    contentColor = C.Ink,
                ) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Pelanggan", fontWeight = FontWeight.Bold) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Pemasok", fontWeight = FontWeight.Bold) })
                }
            }
            if (searching) item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    placeholder = { Text("Cari nama") },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 10.dp),
                ) {
                    Filter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) })
                    }
                }
            }
            if (shown.isEmpty()) item {
                EmptyState(
                    text = when {
                        summaries.none { it.contact.type == type } ->
                            if (type == ContactType.CUSTOMER) "Belum ada pelanggan." else "Belum ada pemasok."
                        filter == Filter.OPEN -> "Semua sudah lunas."
                        else -> "Tidak ada yang cocok."
                    },
                    action = if (type == ContactType.CUSTOMER) "Tambah pelanggan" else "Tambah pemasok",
                    onAction = { onAddContact(type) },
                )
            }
            items(shown, key = { it.contact.id }) { s ->
                ContactRow(s, sym, now) { onOpenContact(s.contact.id) }
            }
            if (shown.isNotEmpty()) item {
                TextButton(onClick = { onAddContact(type) }, modifier = Modifier.padding(top = 8.dp)) {
                    Text(if (type == ContactType.CUSTOMER) "+ Tambah pelanggan" else "+ Tambah pemasok")
                }
            }
        }
    }
}

@Composable
private fun HeroCard(
    title: String, amount: String, sub: String,
    leftLabel: String, leftValue: String, rightLabel: String, rightValue: String,
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Brand).padding(20.dp),
    ) {
        Text(title, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        Text(amount, color = Color.White, style = MaterialTheme.typography.headlineLarge)
        Text(sub, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat(leftLabel, leftValue, Modifier.weight(1f))
            MiniStat(rightLabel, rightValue, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ContactRow(s: ContactSummary, sym: String, now: Long, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(C.Surface)
            .border(1.dp, C.Line, RoundedCornerShape(16.dp)).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(s.contact.name)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.contact.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = when {
                s.nearestDue != null -> dueLabel(s.nearestDue)
                s.lastDate != null -> "Terakhir " + relativeDay(s.lastDate)
                else -> "Belum ada transaksi"
            }
            Text(sub, fontSize = 12.sp, color = if (s.isOverdue(now)) C.Debt else C.Muted)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (s.balance <= 0 && s.ledger.isNotEmpty()) "Lunas" else formatMoney(s.balance, sym),
                fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = if (s.balance <= 0) C.Brand else C.Ink,
            )
            if (s.isOverdue(now)) Tag("Lewat tempo")
        }
    }
}

@Composable
private fun EmptyState(text: String, action: String, onAction: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = C.Muted)
            TextButton(onClick = onAction) { Text(action, fontWeight = FontWeight.Bold) }
        }
    }
}
