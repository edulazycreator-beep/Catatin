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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()
    fun toastShown() { _toast.value = null }

    fun lock() { _unlocked.value = false }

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
        }

    fun setBusiness(name: String) = viewModelScope.launch { prefs.setBusiness(name) }
    fun setCurrency(symbol: String, country: String) = viewModelScope.launch { prefs.setCurrency(symbol, country) }
    fun setReminders(on: Boolean) = viewModelScope.launch { prefs.setReminders(on) }
    fun setPin(pin: String?) = viewModelScope.launch {
        prefs.setPin(pin)
        _toast.value = if (pin == null) "PIN dihapus" else "PIN disimpan"
    }

    fun addContact(name: String, phone: String?, type: ContactType, onDone: (Long) -> Unit) =
        viewModelScope.launch { onDone(repo.addContact(name, phone, type)) }

    fun updateContact(contact: ContactEntity) = viewModelScope.launch { repo.updateContact(contact) }

    fun archiveContact(contact: ContactEntity) = viewModelScope.launch {
        repo.updateContact(contact.copy(archived = true))
        _toast.value = "${contact.name} diarsipkan"
    }

    fun addTransaction(
        contactId: Long, kind: TxKind, amount: Long, note: String?, date: Long, dueDate: Long?,
    ) = viewModelScope.launch {
        repo.addTransaction(contactId, kind, amount, note, date, dueDate)
        _toast.value = "Transaksi tersimpan"
    }

    fun deleteTransaction(id: Long) = viewModelScope.launch {
        repo.deleteTransaction(id)
        _toast.value = "Transaksi dihapus"
    }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            val (cs, ts) = repo.exportAll()
            val json = Backup.toJson(cs, ts)
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
            }
        }.onSuccess { _toast.value = "Backup tersimpan" }
            .onFailure { _toast.value = "Backup gagal: ${it.message}" }
    }

    fun importBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            val text = withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            }
            val (cs, ts) = Backup.fromJson(text)
            repo.replaceAll(cs, ts)
            cs.size
        }.onSuccess { _toast.value = "Pulihkan berhasil: $it kontak" }
            .onFailure { _toast.value = "Pulihkan gagal: ${it.message}" }
    }
}
