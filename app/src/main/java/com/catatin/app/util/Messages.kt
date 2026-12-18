package com.catatin.app.util

import com.catatin.app.data.ContactSummary
import com.catatin.app.data.TxKind

enum class Tone(val label: String, val hint: String) {
    SOFT("Halus", "Pengingat ramah"),
    NEUTRAL("Netral", "Rincian jelas"),
    FIRM("Tegas", "Minta tanggal"),
}

/** Susun pesan tagihan WhatsApp dari ringkasan pelanggan. */
fun buildBillMessage(summary: ContactSummary, business: String, symbol: String, tone: Tone): String {
    val name = summary.contact.name
    val shop = business.ifBlank { "toko kami" }
    val total = formatMoney(summary.balance, symbol)
    // Utang terbaru, maksimal 5 baris, dari yang lama ke baru.
    val items = summary.ledger.filter { it.tx.kind == TxKind.DEBT }.take(5).reversed().joinToString("\n") {
        val label = it.tx.note ?: "Belanja"
        "• $label (${formatDay(it.tx.date)}) ${formatMoney(it.tx.amount, symbol)}"
    }
    val detail = if (items.isNotEmpty()) "\n\n$items\n" else "\n"
    return when (tone) {
        Tone.SOFT ->
            "Halo $name, semoga sehat selalu. Mau mengingatkan catatan belanja di $shop:$detail" +
                "Sisa yang belum dibayar $total.\n\nKalau sudah ada rezeki, boleh dibayar kapan saja ya. Terima kasih."
        Tone.NEUTRAL ->
            "Halo $name, berikut rincian catatan di $shop:$detail" +
                "Total sisa tagihan: $total.\n\nPembayaran bisa langsung ke toko. Terima kasih."
        Tone.FIRM ->
            "Halo $name, catatan utang di $shop sebesar $total belum dilunasi.$detail" +
                "\nMohon kabari kapan bisa dibayar, paling lambat minggu ini. Terima kasih atas pengertiannya."
    }
}
