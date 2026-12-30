package com.msajed.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.msajed.tv.BuildConfig
import java.time.LocalDate

/**
 * What the app is, its version and who makes it. The developer's details are those of the About page in the
 * owner's phone app. A TV has no browser, so addresses are written out to be read, not opened.
 */
@Composable
internal fun AboutScreen(f: Formatters, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val back = remember { FocusRequester() }
        LaunchedEffect(Unit) { back.requestFocus() }
        Column(
            Modifier.fillMaxSize().background(Bg).padding(horizontal = 40.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MosqueSeal(Modifier.size(58.dp))
                Column(Modifier.weight(1f)) {
                    Text("شاشة المسجد", color = Gold, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("مواقيت الصلاة على شاشات المساجد، مجاني ومفتوح المصدر، ويعمل دون إنترنت", color = Soft, fontSize = 18.sp)
                }
                ActionButton("رجوع", primary = true, modifier = Modifier.focusRequester(back), compact = true, onClick = onDismiss)
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Card("النظام") {
                    Fact("رقم الإصدار", f.digits(BuildConfig.VERSION_NAME))
                    Fact("تاريخ الإصدار", f.gregorian(LocalDate.parse(BuildConfig.RELEASE_DATE)))
                    Fact("بداية التطوير", "نوفمبر ${f.number(2026)} م")
                    Fact("حساب المواقيت", "أم القرى")
                    Note("للتحديث حمّل أحدث نسخة من هذه الصفحة، وثبّتها فوق الحالية دون حذفها:")
                    Address("github.com/zahmee/msajed-tv")
                }
                Card("الجهة المطوّرة") {
                    Text("مؤسسة إبداع التطوير والبرمجة لتقنية المعلومات", color = Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Note("مؤسسة سعودية متخصصة في تطوير البرمجيات وحلول الأعمال الرقمية، من خميس مشيط")
                    Fact("السجل التجاري", f.digits("5855353571"))
                    Fact("واتساب", f.digits("0502010911"))
                    Fact("البريد", "info@cdit.co")
                    Fact("الموقع", "cdit.co")
                    Note("من أعمالنا للجوال: «اناء» للأذكار والمسبحة، و«نتلو» لقراءة المصحف وتفسيره")
                }
            }
        }
    }
}

@Composable
private fun RowScope.Card(title: String, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.weight(1f).fillMaxHeight().background(CardBg, shape).border(1.dp, Gold.copy(alpha = .35f), shape)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(title, color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Soft.copy(alpha = .8f), fontSize = 19.sp)
        Text(value, color = Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Note(text: String) = Text(text, color = Soft.copy(alpha = .8f), fontSize = 17.sp)

@Composable
private fun Address(text: String) = Text(text, color = Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold)
