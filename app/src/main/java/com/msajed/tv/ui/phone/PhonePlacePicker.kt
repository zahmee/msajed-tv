package com.msajed.tv.ui.phone

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Text
import com.msajed.tv.data.DetectResult
import com.msajed.tv.data.LocationDetector
import com.msajed.tv.data.PlacesSource
import com.msajed.tv.domain.CoordinateInput
import com.msajed.tv.domain.Geo
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Places
import com.msajed.tv.domain.Region
import com.msajed.tv.ui.CardBg
import com.msajed.tv.ui.Formatters
import com.msajed.tv.ui.Gold
import com.msajed.tv.ui.Group
import com.msajed.tv.ui.Soft
import com.msajed.tv.ui.describe
import kotlinx.coroutines.launch

/** The first page of the app on a phone, and later the way to change the place. [cfg] is null the first time. */
@Composable
internal fun PhonePlacePicker(
    cfg: MosqueConfig?, onBack: (() -> Unit)?, onBecomeDisplay: () -> Unit, onPick: (name: String, latitude: Double, longitude: Double) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalFocusManager.current
    val f = remember(cfg?.useArabicDigits) { Formatters(cfg?.useArabicDigits ?: true) }
    val places by produceState<Places?>(null) { value = PlacesSource.load(context) }
    val near = remember(places, cfg) { cfg?.let { places?.nearestMain(it.latitude, it.longitude)?.first } }
    var region by rememberSaveable { mutableStateOf<Region?>(null) }
    var group by rememberSaveable { mutableStateOf(Group.CITIES) }
    var query by rememberSaveable { mutableStateOf("") }
    var detecting by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }

    fun detect() {
        if (detecting) return
        detecting = true
        problem = null
        scope.launch {
            try {
                when (val r = LocationDetector.detect(context, mayHaveMoved = true)) {
                    is DetectResult.Found -> when (val v = Geo.check(r.latitude, r.longitude)) {
                        is CoordinateInput.Valid ->
                            onPick(PlacesSource.load(context).nameAt(v.latitude, v.longitude, precise = false)?.label.orEmpty(), v.latitude, v.longitude)
                        else -> problem = "موقعك خارج المملكة، والمواقيت هنا لمدنها. اختر مدينة من القائمة."
                    }
                    DetectResult.NoPermission -> problem = "لم يُسمح للتطبيق بالموقع. اختر المدينة من القائمة."
                    DetectResult.LocationOff -> problem = "خدمة الموقع متوقفة في الجوال. شغّلها أو اختر المدينة من القائمة."
                    DetectResult.Unavailable -> problem = "تعذّر تحديد الموقع الآن. اختر المدينة من القائمة."
                }
            } finally {
                detecting = false
            }
        }
    }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { detect() } // denied: detect() says so

    val shownRegion = region ?: near?.region ?: Region.RIYADH
    val searching = Places.searchKey(query).isNotEmpty()
    val shown = remember(places, shownRegion, group, query) {
        val list = places
        if (list == null) emptyList()
        else if (searching) list.search(query)
        else list.inRegion(shownRegion, group.kinds).sortedBy { it.city != null && it.city != near?.name }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(shown) { listState.scrollToItem(0) }

    Column(Modifier.widthIn(max = PAGE_WIDTH).fillMaxSize()) {
        // Everything scrolls together, so that a turned phone still has room for the list.
        LazyColumn(Modifier.weight(1f), listState, PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PageTitle(if (cfg == null) "أين أنت؟" else "تغيير المكان", onBack)
                    if (cfg == null) PhoneNote("تُحسب مواقيت الصلاة على جوالك بطريقة أم القرى، دون إنترنت. اختر مكانك مرة واحدة.")
                    PhoneButton(if (detecting) "جارٍ تحديد الموقع…" else "تحديد موقعي", Modifier.fillMaxWidth(), icon = Icon.PLACE) {
                        val permission = Manifest.permission.ACCESS_COARSE_LOCATION
                        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) detect()
                        else askLocation.launch(permission)
                    }
                    problem?.let { PhoneNote(it, color = Gold) }
                    // Touch panels hang in mosques too. Asked once only: later it would be one touch away from losing the phone screens.
                    if (cfg == null && !searching) LinkRow("جهاز معلّق في مسجد؟", "اجعله شاشة دائمة", onBecomeDisplay)
                    PhoneField(query, "ابحث عن مدينة أو قرية أو حي", "بحث", ImeAction.Search) { query = it.take(40) }
                    if (!searching) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Region.entries.forEach { r -> Choice(r.arabic, r == shownRegion) { region = r } }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Group.entries.forEach { g -> Choice(g.arabic, g == group) { group = g } }
                        }
                    }
                }
            }
            val list = places
            if (list != null && shown.isEmpty()) item {
                PhoneNote(if (searching) "لا يوجد مكان بهذا الاسم. جرّب كتابة أقل، أو اختر الأقرب." else "لا توجد أماكن من هذا النوع في القائمة لهذه المنطقة.")
            }
            if (list != null) items(shown) { p ->
                val detail = remember(p, searching) { describe(p, list, f, withRegion = searching) }
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(CardBg)
                        .clickable(role = Role.Button) {
                            keyboard.clearFocus()
                            onPick(p.label, p.latitude, p.longitude)
                        }.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(p.name, color = Soft, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (detail.isNotEmpty()) Text(detail, color = Soft.copy(alpha = .75f), fontSize = 14.sp)
                }
            }
            item { PhoneNote("مصادر الأماكن: GeoNames (CC BY 4.0) وWikidata وOpenStreetMap") }
        }
    }
}
