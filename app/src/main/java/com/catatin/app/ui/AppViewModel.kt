package com.catatin.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.catatin.app.CatatinApp
import com.catatin.app.data.Backup
import com.catatin.app.data.ContactEntity
import com.catatin.app.data.ContactSummary
import com.catatin.app.data.ContactType
import com.catatin.app.data.Prefs
import com.catatin.app.data.Settings
import com.catatin.app.data.TxKind
import com.catatin.app.widget.CatatinWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Yang dilakukan tombol Urungkan: hapus transaksi yang baru dicatat, atau kembalikan yang baru dihapus. */
sealed interface Undo {
    data class RemoveTx(val id: Long) : Undo
    data class RestoreTx(val id: Long) : Undo
}

/** Pesan singkat di snackbar, dengan tombol Urungkan kalau [undo] diisi. */
data class UiMessage(val text: String, val undo: Undo? = null, val id: Long = System.nanoTime())

/** Satu ViewModel untuk seluruh aplikasi: datanya kecil dan dipakai di hampir semua layar. */
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CatatinApp
    private val repo = app.repository
    private val prefs = app.prefs

    val settings: StateFlow<Settings?> =
        prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val summaries: StateFlow<List<ContactSummary>?> =
        repo.summaries.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Kunci PIN dibuka untuk sesi ini. */
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()
    fun messageShown() { _message.value = null }

    /** Diminta dari widget: buka layar Catat setelah aplikasi terbuka. */
    private val _openRecord = MutableStateFlow(false)
    val openRecord: StateFlow<Boolean> = _openRecord.asStateFlow()
    fun requestRecord() { _openRecord.value = true }
    fun recordOpened() { _openRecord.value = false }

    private fun say(text: String, undo: Undo? = null) { _message.value = UiMessage(text, undo) }

    private fun refreshWidget() = viewModelScope.launch {
        runCatching { CatatinWidget.refresh(app) }
    }

    fun lock() { _unlocked.value = false }
    fun unlockWithBiometric() { _unlocked.value = true }

    fun tryUnlock(pin: String): Boolean {
        val stored = settings.value?.pinHash ?: return true.also { _unlocked.value = true }
        val ok = Prefs.verifyPin(pin, stored)
        if (ok) _unlocked.value = true
        return ok
    }

    fun completeOnboarding(business: String, currency: String, country: String, pin: String?) =
        viewModelScope.launch {
            if (pin != null) prefs.setPin(pin)
            prefs.completeOnboarding(business, currency, country)
            _unlocked.value = true
            refreshWidget()
        }

    fun setBusiness(name: String) = viewModelScope.launch { prefs.setBusiness(name) }
    fun setCurrency(symbol: String, country: String) = viewModelScope.launch {
        prefs.setCurrency(symbol, country)
        refreshWidget()
    }
    fun setReminders(on: Boolean) = viewModelScope.launch { prefs.setReminders(on) }
    fun setBiometric(on: Boolean) = viewModelScope.launch { prefs.setBiometric(on) }
    fun setPin(pin: String?) = viewModelScope.launch {
        prefs.setPin(pin)
        if (pin == null) prefs.setBiometric(false)
        say(if (pin == null) "PIN dihapus" else "PIN disimpan")
        refreshWidget()
    }

    fun addContact(name: String, phone: String?, type: ContactType, onDone: (Long) -> Unit) =
        viewModelScope.launch { onDone(repo.addContact(name, phone, type)) }

    fun updateContact(contact: ContactEntity) = viewModelScope.launch {
        repo.updateContact(contact)
        refreshWidget()
    }

    fun archiveContact(contact: ContactEntity) = viewModelScope.launch {
        repo.updateContact(contact.copy(archived = true))
        say("${contact.name} diarsipkan")
        refreshWidget()
    }

    fun addTransaction(
        contactId: Long, kind: TxKind, amount: Long, note: String?, date: Long, dueDate: Long?,
    ) = viewModelScope.launch {
        val id = repo.addTransaction(contactId, kind, amount, note, date, dueDate)
        say("Transaksi tersimpan", Undo.RemoveTx(id))
        refreshWidget()
    }

    fun deleteTransaction(id: Long, label: String) = viewModelScope.launch {
        repo.deleteTransaction(id)
        say("Transaksi \"$label\" dihapus", Undo.RestoreTx(id))
        refreshWidget()
    }

    /** Urungkan dari snackbar: transaksi yang baru dicatat dihapus, yang baru dihapus dikembalikan. */
    fun undo(action: Undo) = viewModelScope.launch {
        when (action) {
            is Undo.RemoveTx -> repo.deleteTransaction(action.id)
            is Undo.RestoreTx -> repo.restoreTransaction(action.id)
        }
        refreshWidget()
    }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            val (cs, ts) = repo.exportAll()
            val json = Backup.toJson(cs, ts)
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
            }
        }.onSuccess { say("Backup tersimpan") }
            .onFailure { say("Backup gagal: ${it.message}") }
    }

    fun importBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            val text = withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            }
            val (cs, ts) = Backup.fromJson(text)
            repo.replaceAll(cs, ts)
            cs.size
        }.onSuccess { say("Pulihkan berhasil: $it kontak"); refreshWidget() }
            .onFailure { say("Pulihkan gagal: ${it.message}") }
    }
}
