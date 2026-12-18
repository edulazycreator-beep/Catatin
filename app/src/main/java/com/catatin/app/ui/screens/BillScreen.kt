@file:OptIn(ExperimentalMaterial3Api::class)

package com.catatin.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catatin.app.data.ContactSummary
import com.catatin.app.data.Settings
import com.catatin.app.ui.components.BackTopBar
import com.catatin.app.ui.components.BigButton
import com.catatin.app.ui.theme.C
import com.catatin.app.util.Tone
import com.catatin.app.util.buildBillMessage
import com.catatin.app.util.normalizePhone

@Composable
fun BillScreen(summary: ContactSummary, settings: Settings, onBack: () -> Unit) {
    val context = LocalContext.current
    var tone by rememberSaveable { mutableStateOf(Tone.SOFT) }
    var text by rememberSaveable(tone) {
        mutableStateOf(buildBillMessage(summary, settings.businessName, settings.currencySymbol, tone))
    }
    val phone = summary.contact.phone

    fun openWhatsApp() {
        val url = if (phone != null) {
            "https://wa.me/${normalizePhone(phone, settings.countryCode)}?text=${Uri.encode(text)}"
        } else {
            "https://wa.me/?text=${Uri.encode(text)}"
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "WhatsApp atau browser tidak ditemukan", Toast.LENGTH_SHORT).show()
        }
    }

    fun share() {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, "Kirim tagihan"))
    }

    Scaffold(
        containerColor = C.Surface,
        topBar = { BackTopBar("Tagih ${summary.contact.name}", onBack) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Nada pesan", color = C.Muted, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tone.entries.forEach { t ->
                    val selected = t == tone
                    Column(
                        Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (selected) C.BrandSoft else C.Surface)
                            .border(if (selected) 2.dp else 1.dp, if (selected) C.Brand else C.Line, RoundedCornerShape(14.dp))
                            .clickable { tone = t },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(t.label, fontWeight = FontWeight.Bold)
                        Text(t.hint, fontSize = 11.sp, color = C.Muted)
                    }
                }
            }
            Text("Pesan (bisa diubah)", color = C.Muted, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFD9FDD3),
                    focusedContainerColor = Color(0xFFD9FDD3),
                    unfocusedTextColor = Color(0xFF111B21),
                    focusedTextColor = Color(0xFF111B21),
                ),
            )
            if (phone == null) {
                Text(
                    "Nomor WhatsApp belum diisi. Anda bisa memilih penerima di WhatsApp, atau isi nomornya lewat menu Ubah kontak.",
                    color = C.Muted, fontSize = 12.sp,
                )
            }
            OutlinedButton(
                onClick = { share() },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Bagikan lewat aplikasi lain", color = C.Ink) }
            BigButton("Buka di WhatsApp", C.Brand, Modifier.fillMaxWidth()) { openWhatsApp() }
        }
    }
}
