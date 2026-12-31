package com.msajed.tv.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.tv.material3.Text
import com.msajed.tv.BuildConfig
import com.msajed.tv.data.HomeScreen
import com.msajed.tv.data.SettingsTransfer
import com.msajed.tv.data.SlidePictures
import com.msajed.tv.domain.MosqueConfig
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

/** Starting after a power cut, moving the settings to another device, and the version. */
@Composable
internal fun SystemSettings(c: MosqueConfig, today: LocalDate, f: Formatters, onRestore: (MosqueConfig) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var startsAlone by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var isHome by remember { mutableStateOf(HomeScreen.isOurs(context)) }
    var startNote by remember { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(Unit) {
        startsAlone = Settings.canDrawOverlays(context)
        isHome = HomeScreen.isOurs(context)
        onPauseOrDispose { }
    }

    fun open(intent: Intent, missing: String) {
        startNote = null
        try { context.startActivity(intent) }
        catch (_: ActivityNotFoundException) { startNote = missing }
        catch (_: SecurityException) { startNote = missing }
    }

    startNote?.let { Text(it, color = Gold, fontSize = 18.sp) }
        ?: Hint("اختبر بدء التشغيل بفصل الكهرباء. تعود المواقيت وحدها إذا حافظت ساعة الجهاز على وقتها، وإلا طُلب تأكيدها")
    ActionRow("صلاحية التشغيل بعد إعادة التشغيل", if (startsAlone) "ممنوحة" else "تحتاج تفعيل") {
        open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()),
            "هذا الجهاز لا يعرض صفحة الصلاحية. طريقة منحها من كمبيوتر في دليل التثبيت")
    }

    fun homeRefused() {
        HomeScreen.offer(context, false)
        isHome = false
        startNote = "لم يعتمد الجهاز التطبيق شاشةً رئيسية. تكفي صلاحية التشغيل ليعود بعد انقطاع الكهرباء"
    }
    val askHome = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (HomeScreen.isOurs(context)) isHome = true else homeRefused()
    }
    ActionRow("العمل كشاشة رئيسية للجهاز", if (isHome) "مفعّل" else "إيقاف") {
        startNote = null
        if (isHome) {
            HomeScreen.offer(context, false)
            isHome = HomeScreen.isOurs(context)
        } else if (HomeScreen.isLocked(context)) {
            startNote = "هذا الجهاز لا يسمح بتغيير شاشته الرئيسية. تكفي صلاحية التشغيل ليعود التطبيق بعد انقطاع الكهرباء"
        } else {
            HomeScreen.offer(context, true)
            try { askHome.launch(HomeScreen.chooser(context)) } catch (_: ActivityNotFoundException) { homeRefused() }
        }
    }
    // As the home screen, this is the only way to the rest of the device.
    ActionRow("إعدادات الجهاز", "اضغط موافق") { open(Intent(Settings.ACTION_SETTINGS), "افتح إعدادات الجهاز من الريموت") }

    var busy by remember { mutableStateOf(false) }
    var transferNote by remember { mutableStateOf<String?>(null) }
    fun restore() {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val found = SettingsTransfer.find(context)
                if (found == null) transferNote = "لم توجد إعدادات محفوظة في الفلاش ولا في الجهاز"
                else {
                    onRestore(found.config)
                    transferNote = "هذه إعدادات ${found.config.mosqueName}" +
                        (found.savedAt?.let { "، محفوظة في ${f.gregorian(it.toLocalDate())}" } ?: "") + ". راجعها ثم اضغط حفظ لاعتمادها"
                }
            } finally {
                busy = false
            }
        }
    }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) restore() else transferNote = "لم يُسمح للتطبيق بقراءة الصور، والإعدادات محفوظة داخل صورة"
    }
    transferNote?.let { Text(it, color = Gold, fontSize = 18.sp) }
        ?: Hint("لنقل الإعدادات إلى جهاز آخر أو الاحتفاظ بنسخة منها. تُحفظ داخل صورة في الفلاش، أو في الجهاز إن لم يوجد فلاش")
    if (SettingsTransfer.canExport) ActionRow("حفظ نسخة من الإعدادات", if (busy) "انتظر…" else "اضغط موافق") {
        if (!busy) {
            busy = true
            scope.launch {
                transferNote = try {
                    val onStick = SettingsTransfer.export(context, c, LocalDateTime.now(c.zoneId), f.gregorian(today))
                    if (onStick) "حُفظت في الفلاش. ركّبه في الجهاز الآخر واختر استعادة الإعدادات"
                    else "حُفظت في ذاكرة الجهاز، إذ لم يجد التطبيق فلاشاً يمكنه الكتابة عليه"
                } catch (_: IOException) {
                    "تعذّر الحفظ. تحقق من مساحة التخزين ثم أعد المحاولة"
                } finally {
                    busy = false
                }
            }
        }
    }
    ActionRow("استعادة الإعدادات", if (busy) "انتظر…" else "اضغط موافق") {
        if (ContextCompat.checkSelfPermission(context, SlidePictures.permission) == PackageManager.PERMISSION_GRANTED) restore()
        else askPermission.launch(SlidePictures.permission)
    }

    var privacy by remember { mutableStateOf(false) }
    ActionRow("سياسة الخصوصية", "اضغط موافق") { privacy = true }
    if (privacy) PrivacyScreen { privacy = false }

    // A row that takes the focus: plain text under the last row can't be reached with a remote.
    var about by remember { mutableStateOf(false) }
    ActionRow("حول التطبيق", "الإصدار ${f.digits(BuildConfig.VERSION_NAME)}") { about = true }
    if (about) AboutScreen(f) { about = false }
}
