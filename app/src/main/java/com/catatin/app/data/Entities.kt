package com.catatin.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Jenis kontak: pelanggan (mereka berutang ke kita) atau pemasok (kita berutang ke mereka). */
enum class ContactType { CUSTOMER, SUPPLIER }

/** DEBT menambah saldo utang, PAYMENT menguranginya. */
enum class TxKind { DEBT, PAYMENT }

@Entity(tableName = "contact")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String? = null,
    val type: ContactType = ContactType.CUSTOMER,
    val createdAt: Long = System.currentTimeMillis(),
    val archived: Boolean = false,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = ContactEntity::class,
            parentColumns = ["id"],
            childColumns = ["contactId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("contactId")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val kind: TxKind,
    /** Nominal dalam satuan terkecil mata uang (Rupiah penuh). */
    val amount: Long,
    val note: String? = null,
    /** Tanggal transaksi sebagai epoch day (LocalDate.toEpochDay). */
    val date: Long,
    /** Jatuh tempo sebagai epoch day, hanya untuk DEBT. */
    val dueDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** Soft delete: diisi waktu penghapusan agar bisa dibatalkan. */
    val deletedAt: Long? = null,
)
