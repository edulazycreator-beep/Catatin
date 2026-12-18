package com.catatin.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Backup sederhana ke berkas JSON. Pengguna memilih lokasinya (misalnya Google Drive) lewat pemilih file Android. */
object Backup {
    private const val VERSION = 1

    fun toJson(contacts: List<ContactEntity>, txs: List<TransactionEntity>): String {
        val root = JSONObject()
        root.put("app", "catatin")
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("contacts", JSONArray().apply {
            contacts.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone ?: JSONObject.NULL)
                    put("type", c.type.name)
                    put("createdAt", c.createdAt)
                    put("archived", c.archived)
                })
            }
        })
        root.put("transactions", JSONArray().apply {
            txs.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("contactId", t.contactId)
                    put("kind", t.kind.name)
                    put("amount", t.amount)
                    put("note", t.note ?: JSONObject.NULL)
                    put("date", t.date)
                    put("dueDate", t.dueDate ?: JSONObject.NULL)
                    put("createdAt", t.createdAt)
                    put("deletedAt", t.deletedAt ?: JSONObject.NULL)
                })
            }
        })
        return root.toString(2)
    }

    /** @throws IllegalArgumentException kalau berkas bukan backup Catatin. */
    fun fromJson(text: String): Pair<List<ContactEntity>, List<TransactionEntity>> {
        val root = JSONObject(text)
        require(root.optString("app") == "catatin") { "Berkas ini bukan backup Catatin" }
        val cs = root.getJSONArray("contacts")
        val ts = root.getJSONArray("transactions")
        val contacts = (0 until cs.length()).map { i ->
            val o = cs.getJSONObject(i)
            ContactEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                phone = o.optStringOrNull("phone"),
                type = ContactType.valueOf(o.getString("type")),
                createdAt = o.getLong("createdAt"),
                archived = o.optBoolean("archived", false),
            )
        }
        val txs = (0 until ts.length()).map { i ->
            val o = ts.getJSONObject(i)
            TransactionEntity(
                id = o.getLong("id"),
                contactId = o.getLong("contactId"),
                kind = TxKind.valueOf(o.getString("kind")),
                amount = o.getLong("amount"),
                note = o.optStringOrNull("note"),
                date = o.getLong("date"),
                dueDate = o.optLongOrNull("dueDate"),
                createdAt = o.getLong("createdAt"),
                deletedAt = o.optLongOrNull("deletedAt"),
            )
        }
        return contacts to txs
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key)

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (isNull(key)) null else getLong(key)
}
