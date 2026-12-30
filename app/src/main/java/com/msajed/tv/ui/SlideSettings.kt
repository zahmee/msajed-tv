package com.msajed.tv.ui

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Text
import com.msajed.tv.data.SlidePictures
import com.msajed.tv.domain.MosqueConfig
import kotlinx.coroutines.launch
import java.io.IOException

/** Pictures between the home screens, and the time of each. The pictures are files: they change at once, before Save. */
@Composable
internal fun SlideSettings(c: MosqueConfig, f: Formatters, onChange: (MosqueConfig) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var count by remember { mutableIntStateOf(SlidePictures.list(context).size) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val bringRow = remember { FocusRequester() }
    var deletions by remember { mutableIntStateOf(0) }
    LaunchedEffect(deletions) { if (deletions > 0) bringRow.requestFocus() } // the focused row is gone

    fun bring() {
        if (busy) return
        busy = true
        status = null
        scope.launch {
            status = try {
                val found = SlidePictures.bring(context)
                count = SlidePictures.list(context).size
                if (found > 0) "أُحضرت ${pictures(found, f)}، وهي الآن محفوظة في التطبيق" else "لم توجد صور في هذا المجلد"
            } catch (_: IOException) {
                "تعذّر حفظ الصور. تحقق من مساحة التخزين ثم أعد المحاولة"
            } finally {
                busy = false
            }
        }
    }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) bring() else status = "لم يُسمح للتطبيق بقراءة الصور، ويمكن السماح من إعدادات الجهاز ثم التطبيقات"
    }

    // The result takes the place of the hint: one more line would push the focused row down out of sight.
    status?.let { Text(it, color = Gold, fontSize = 18.sp) }
        ?: Hint("لعرض صور بالتناوب مع الشاشة الرئيسية، ضعها في مجلد بهذا الاسم في ذاكرة الجهاز أو في فلاش:")
    Text(SlidePictures.FOLDER, color = Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    ActionRow("إحضار الصور", if (busy) "انتظر…" else if (count == 0) "اضغط موافق" else pictures(count, f), Modifier.focusRequester(bringRow)) {
        if (ContextCompat.checkSelfPermission(context, SlidePictures.permission) == PackageManager.PERMISSION_GRANTED) bring()
        else askPermission.launch(SlidePictures.permission)
    }
    if (count > 0) ActionRow("حذف الصور من التطبيق", "اضغط موافق") {
        SlidePictures.clear(context)
        count = 0
        status = null
        deletions++
    }
    if (count > 0 || c.announcements.any { it.fullScreen }) {
        StepperRow("مدة الشاشة الرئيسية قبل كل شريحة", f.seconds(c.homeSeconds),
            onDec = { onChange(c.copy(homeSeconds = (c.homeSeconds - 10).coerceIn(10, 600))) },
            onInc = { onChange(c.copy(homeSeconds = (c.homeSeconds + 10).coerceIn(10, 600))) })
        StepperRow("مدة الشريحة", f.seconds(c.slideSeconds),
            onDec = { onChange(c.copy(slideSeconds = (c.slideSeconds - 5).coerceIn(5, 120))) },
            onInc = { onChange(c.copy(slideSeconds = (c.slideSeconds + 5).coerceIn(5, 120))) })
    }
}

private fun pictures(n: Int, f: Formatters) = f.counted(n, "صورة واحدة", "صورتان", "صور", "صورة")
