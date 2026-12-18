package com.catatin.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

/** Satu baris riwayat dengan saldo setelah transaksi itu. */
data class LedgerEntry(val tx: TransactionEntity, val balanceAfter: Long)

/** Ringkasan satu kontak yang dihitung dari transaksinya. */
data class ContactSummary(
    val contact: ContactEntity,
    /** Positif = masih ada utang (pelanggan ke kita, atau kita ke pemasok). Negatif = deposit/lebih bayar. */
    val balance: Long,
    /** Jatuh tempo paling awal dari utang yang belum lunas, epoch day. */
    val nearestDue: Long?,
    /** Tanggal transaksi terakhir, epoch day. */
    val lastDate: Long?,
    val ledger: List<LedgerEntry>,
) {
    fun isOverdue(today: Long = LocalDate.now().toEpochDay()) =
        balance > 0 && nearestDue != null && nearestDue < today
}

data class Totals(val receivable: Long, val payable: Long, val overdueCustomers: Int, val customersWithDebt: Int)

class Repository(private val db: AppDatabase) {
    private val contacts = db.contactDao()
    private val txs = db.transactionDao()

    val summaries: Flow<List<ContactSummary>> =
        combine(contacts.observeActive(), txs.observeAll()) { cs, ts -> summarize(cs, ts) }

    fun contact(id: Long): Flow<ContactEntity?> = contacts.observe(id)

    suspend fun addContact(name: String, phone: String?, type: ContactType): Long =
        contacts.insert(ContactEntity(name = name.trim(), phone = phone?.trim()?.ifBlank { null }, type = type))

    suspend fun updateContact(contact: ContactEntity) = contacts.update(contact)

    suspend fun addTransaction(
        contactId: Long, kind: TxKind, amount: Long, note: String?, date: Long, dueDate: Long?,
    ): Long = txs.insert(
        TransactionEntity(
            contactId = contactId,
            kind = kind,
            amount = amount,
            note = note?.trim()?.ifBlank { null },
            date = date,
            dueDate = if (kind == TxKind.DEBT) dueDate else null,
        ),
    )

    suspend fun deleteTransaction(id: Long) = txs.softDelete(id, System.currentTimeMillis())
    suspend fun restoreTransaction(id: Long) = txs.softDelete(id, null)

    suspend fun currentSummaries(): List<ContactSummary> =
        summarize(contacts.all().filter { !it.archived }, txs.allActive())

    suspend fun exportAll(): Pair<List<ContactEntity>, List<TransactionEntity>> = contacts.all() to txs.all()

    suspend fun replaceAll(cs: List<ContactEntity>, ts: List<TransactionEntity>) {
        db.withTransaction {
            txs.clear()
            contacts.clear()
            contacts.insertAll(cs)
            txs.insertAll(ts)
        }
    }

    companion object {
        fun totals(list: List<ContactSummary>, today: Long = LocalDate.now().toEpochDay()): Totals {
            val customers = list.filter { it.contact.type == ContactType.CUSTOMER }
            val suppliers = list.filter { it.contact.type == ContactType.SUPPLIER }
            return Totals(
                receivable = customers.sumOf { maxOf(it.balance, 0L) },
                payable = suppliers.sumOf { maxOf(it.balance, 0L) },
                overdueCustomers = customers.count { it.isOverdue(today) },
                customersWithDebt = customers.count { it.balance > 0 },
            )
        }

        fun summarize(cs: List<ContactEntity>, ts: List<TransactionEntity>): List<ContactSummary> {
            val byContact = ts.groupBy { it.contactId }
            return cs.map { c ->
                val list = (byContact[c.id] ?: emptyList()).sortedWith(compareBy({ it.date }, { it.createdAt }))
                var balance = 0L
                // Jatuh tempo dari utang yang terjadi sejak saldo terakhir kali lunas.
                val openDues = mutableListOf<Long>()
                val ledger = list.map { t ->
                    balance += if (t.kind == TxKind.DEBT) t.amount else -t.amount
                    val due = t.dueDate
                    if (balance <= 0) {
                        openDues.clear()
                    } else if (t.kind == TxKind.DEBT && due != null) {
                        openDues.add(due)
                    }
                    LedgerEntry(t, balance)
                }
                ContactSummary(
                    contact = c,
                    balance = balance,
                    nearestDue = if (balance > 0) openDues.minOrNull() else null,
                    lastDate = list.lastOrNull()?.date,
                    ledger = ledger.reversed(),
                )
            }
        }
    }
}
