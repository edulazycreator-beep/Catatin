package com.catatin.app

import com.catatin.app.data.ContactEntity
import com.catatin.app.data.Repository
import com.catatin.app.data.TransactionEntity
import com.catatin.app.data.TxKind
import com.catatin.app.util.formatMoney
import com.catatin.app.util.normalizePhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {
    private val ani = ContactEntity(id = 1, name = "Bu Ani")

    private fun tx(id: Long, kind: TxKind, amount: Long, date: Long, due: Long? = null) =
        TransactionEntity(id = id, contactId = 1, kind = kind, amount = amount, date = date, dueDate = due, createdAt = id)

    @Test fun moneyFormat() {
        assertEquals("Rp2.450.000", formatMoney(2_450_000, "Rp"))
        assertEquals("Rp0", formatMoney(0, "Rp"))
        assertEquals("-Rp5.000", formatMoney(-5_000, "Rp"))
    }

    @Test fun phoneNormalize() {
        assertEquals("6281234567890", normalizePhone("0812-3456-7890", "62"))
        assertEquals("6281234567890", normalizePhone("+62 812 3456 7890", "62"))
        assertEquals("6738123456", normalizePhone("8123456", "673"))
    }

    @Test fun balanceAndDue() {
        val s = Repository.summarize(
            listOf(ani),
            listOf(
                tx(1, TxKind.DEBT, 100_000, date = 10, due = 20),
                tx(2, TxKind.PAYMENT, 100_000, date = 12),
                tx(3, TxKind.DEBT, 50_000, date = 15, due = 30),
                tx(4, TxKind.PAYMENT, 20_000, date = 16),
            ),
        ).single()
        assertEquals(30_000L, s.balance)
        // Utang pertama sudah lunas, jadi tempo yang berlaku adalah dari utang kedua.
        assertEquals(30L, s.nearestDue)
        assertEquals(16L, s.lastDate)
        assertEquals(30_000L, s.ledger.first().balanceAfter)
    }

    @Test fun settledHasNoDue() {
        val s = Repository.summarize(
            listOf(ani),
            listOf(tx(1, TxKind.DEBT, 10_000, 1, due = 5), tx(2, TxKind.PAYMENT, 10_000, 2)),
        ).single()
        assertEquals(0L, s.balance)
        assertNull(s.nearestDue)
    }
}
