package com.catatin.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.catatin.app.data.ContactSummary
import com.catatin.app.data.ContactType
import com.catatin.app.data.Settings
import com.catatin.app.data.TxKind
import com.catatin.app.ui.AppViewModel
import com.catatin.app.ui.screens.BillScreen
import com.catatin.app.ui.screens.ContactDetailScreen
import com.catatin.app.ui.screens.ContactEditScreen
import com.catatin.app.ui.screens.DashboardScreen
import com.catatin.app.ui.screens.LockScreen
import com.catatin.app.ui.screens.OnboardingScreen
import com.catatin.app.ui.screens.RecordScreen
import com.catatin.app.ui.screens.SettingsScreen
import com.catatin.app.ui.theme.C
import com.catatin.app.ui.theme.CatatinTheme
import com.catatin.app.util.biometricAvailable
import com.catatin.app.util.showBiometricPrompt

// FragmentActivity (turunan ComponentActivity) dibutuhkan oleh dialog sidik jari.
class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels()
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent { CatatinTheme { Root(vm) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_OPEN) == OPEN_RECORD) {
            vm.requestRecord()
            intent.removeExtra(EXTRA_OPEN)
        }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Kunci lagi kalau aplikasi ditinggal lebih dari 1 menit. Jeda singkat
        // (membuka WhatsApp atau pemilih file) tidak mengunci.
        if (stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > LOCK_AFTER_MS) vm.lock()
    }

    companion object {
        private const val LOCK_AFTER_MS = 60_000L
        const val EXTRA_OPEN = "open"
        const val OPEN_RECORD = "record"
    }
}

@Composable
private fun Root(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val summaries by vm.summaries.collectAsStateWithLifecycle()
    val unlocked by vm.unlocked.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        val m = message ?: return@LaunchedEffect
        vm.messageShown()
        val result = snackbar.showSnackbar(
            message = m.text,
            actionLabel = if (m.undo != null) "Urungkan" else null,
            duration = if (m.undo != null) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) m.undo?.let { vm.undo(it) }
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    val s = settings
    val list = summaries
    Box(Modifier.fillMaxSize().background(C.Ground)) {
        when {
            s == null || list == null -> Unit // Memuat data, tampilkan latar kosong sebentar.
            !s.onboarded -> OnboardingScreen { business, currency, country, pin ->
                vm.completeOnboarding(business, currency, country, pin)
                if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            s.pinHash != null && !unlocked -> {
                val activity = context as? FragmentActivity
                val bio: (() -> Unit)? =
                    if (s.biometricEnabled && activity != null && biometricAvailable(activity)) {
                        { showBiometricPrompt(activity, s.businessName.ifBlank { "Catatin" }) { vm.unlockWithBiometric() } }
                    } else {
                        null
                    }
                LockScreen(s.businessName, tryUnlock = { vm.tryUnlock(it) }, onBiometric = bio)
            }
            else -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                AppNav(vm, s, list)
            }
        }
        SnackbarHost(
            snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 80.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(14.dp),
                containerColor = Color(0xFF15201B),
                contentColor = Color.White,
                actionColor = Color(0xFF7FD8BE),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun AppNav(vm: AppViewModel, settings: Settings, summaries: List<ContactSummary>) {
    val nav = rememberNavController()
    val sym = settings.currencySymbol
    val context = LocalContext.current
    val openRecord by vm.openRecord.collectAsStateWithLifecycle()

    // Dari tombol "+ Catat" di widget.
    LaunchedEffect(openRecord) {
        if (openRecord) {
            nav.navigate("record/0/${TxKind.DEBT.name}")
            vm.recordOpened()
        }
    }

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            DashboardScreen(
                settings = settings,
                summaries = summaries,
                onOpenContact = { nav.navigate("contact/$it") },
                onAddContact = { nav.navigate("edit/0?type=${it.name}") },
                onRecord = { nav.navigate("record/0/${TxKind.DEBT.name}") },
                onQuickRecord = { nav.navigate("record/$it/${TxKind.DEBT.name}") },
                onBill = { nav.navigate("bill/$it") },
                onSettings = { nav.navigate("settings") },
                onRestore = { nav.navigate("settings") },
            )
        }

        composable("contact/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val summary = summaries.firstOrNull { it.contact.id == id }
            if (summary == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                ContactDetailScreen(
                    summary = summary,
                    currency = sym,
                    onBack = { nav.popBackStack() },
                    onRecord = { kind -> nav.navigate("record/$id/${kind.name}") },
                    onBill = { nav.navigate("bill/$id") },
                    onEdit = { nav.navigate("edit/$id?type=${summary.contact.type.name}") },
                    onArchive = { vm.archiveContact(summary.contact) },
                    onDeleteTx = { txId, label -> vm.deleteTransaction(txId, label) },
                )
            }
        }

        composable(
            "edit/{id}?type={type}",
            arguments = listOf(
                navArgument("id") { type = NavType.LongType },
                navArgument("type") { type = NavType.StringType; defaultValue = ContactType.CUSTOMER.name },
            ),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val type = ContactType.valueOf(entry.arguments?.getString("type") ?: ContactType.CUSTOMER.name)
            val existing = summaries.firstOrNull { it.contact.id == id }?.contact
            ContactEditScreen(
                existing = existing,
                initialType = type,
                onBack = { nav.popBackStack() },
                onSave = { name, phone, t ->
                    if (existing != null) {
                        vm.updateContact(existing.copy(name = name.trim(), phone = phone?.trim(), type = t))
                        nav.popBackStack()
                    } else {
                        vm.addContact(name, phone, t) { newId ->
                            nav.navigate("contact/$newId") { popUpTo("home") }
                        }
                    }
                },
            )
        }

        composable(
            "record/{contactId}/{kind}",
            arguments = listOf(
                navArgument("contactId") { type = NavType.LongType },
                navArgument("kind") { type = NavType.StringType },
            ),
        ) { entry ->
            val contactId = entry.arguments?.getLong("contactId") ?: 0L
            val kind = TxKind.valueOf(entry.arguments?.getString("kind") ?: TxKind.DEBT.name)
            RecordScreen(
                summaries = summaries,
                initialContactId = contactId,
                initialKind = kind,
                currency = sym,
                onBack = { nav.popBackStack() },
                onCreateContact = { name, done -> vm.addContact(name, null, ContactType.CUSTOMER, done) },
                onSave = { cid, k, amount, note, date, due ->
                    vm.addTransaction(cid, k, amount, note, date, due)
                    nav.popBackStack()
                },
            )
        }

        composable("bill/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val summary = summaries.firstOrNull { it.contact.id == id }
            if (summary == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                BillScreen(summary, settings) { nav.popBackStack() }
            }
        }

        composable("settings") {
            SettingsScreen(
                settings = settings,
                onBack = { nav.popBackStack() },
                onBusiness = vm::setBusiness,
                onCurrency = vm::setCurrency,
                onReminders = vm::setReminders,
                biometricAvailable = biometricAvailable(context),
                onBiometric = vm::setBiometric,
                onPin = vm::setPin,
                onExport = vm::exportBackup,
                onImport = vm::importBackup,
            )
        }
    }
}
