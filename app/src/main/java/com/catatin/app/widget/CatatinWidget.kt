package com.catatin.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.catatin.app.CatatinApp
import com.catatin.app.MainActivity
import com.catatin.app.data.ContactType
import com.catatin.app.data.Repository
import com.catatin.app.util.dueLabel
import com.catatin.app.util.formatMoney

private val Ink = ColorProvider(Color(0xFF15201B))
private val Muted = ColorProvider(Color(0xFF5B6660))
private val DebtInk = ColorProvider(Color(0xFF9A3A0E))
private val White = ColorProvider(Color.White)

private data class WidgetRow(val name: String, val note: String, val amount: String)

/** Widget layar utama: total piutang, dua pelanggan yang lewat tempo, dan tombol Catat. */
class CatatinWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as CatatinApp
        val settings = app.prefs.current()
        val list = app.repository.currentSummaries()
        val totals = Repository.totals(list)
        // Kalau PIN aktif, nominal dan nama disembunyikan karena widget terlihat tanpa membuka kunci.
        val hidden = settings.pinHash != null
        val total = if (hidden) "${settings.currencySymbol}••••" else formatMoney(totals.receivable, settings.currencySymbol)
        val rows = if (hidden) emptyList() else list
            .filter { it.contact.type == ContactType.CUSTOMER && it.isOverdue() }
            .sortedByDescending { it.balance }
            .take(2)
            .map { WidgetRow(it.contact.name, dueLabel(it.nearestDue!!).lowercase(), formatMoney(it.balance, settings.currencySymbol)) }
        val sub = when {
            hidden -> "Buka aplikasi untuk melihat rincian"
            rows.isEmpty() -> "Tidak ada yang lewat tempo"
            else -> null
        }

        provideContent { Content(context, total, rows, sub) }
    }

    @Composable
    private fun Content(context: Context, total: String, rows: List<WidgetRow>, sub: String?) {
        val openApp = actionStartActivity(Intent(context, MainActivity::class.java))
        val openRecord = actionStartActivity(
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_RECORD),
        )
        Column(
            GlanceModifier.fillMaxSize().cornerRadius(24.dp).background(Color.White).padding(16.dp).clickable(openApp),
        ) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.size(18.dp).cornerRadius(6.dp).background(Color(0xFF0F6E5A))) {}
                Spacer(GlanceModifier.size(8.dp))
                Text("Catatin", style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(GlanceModifier.height(8.dp))
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    Text("Total piutang", style = TextStyle(color = Muted, fontSize = 12.sp))
                    Text(total, style = TextStyle(color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
                Box(
                    GlanceModifier.cornerRadius(14.dp).background(Color(0xFF15201B))
                        .padding(horizontal = 14.dp, vertical = 10.dp).clickable(openRecord),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+ Catat", style = TextStyle(color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                }
            }
            Spacer(GlanceModifier.height(8.dp))
            if (sub != null) {
                Text(sub, style = TextStyle(color = Muted, fontSize = 12.sp))
            }
            rows.forEach { r ->
                Row(GlanceModifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(
                        "${r.name} · ${r.note}",
                        style = TextStyle(color = DebtInk, fontSize = 13.sp),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Text(r.amount, style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }

    companion object {
        suspend fun refresh(context: Context) = CatatinWidget().updateAll(context)
    }
}

class CatatinWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CatatinWidget()
}
