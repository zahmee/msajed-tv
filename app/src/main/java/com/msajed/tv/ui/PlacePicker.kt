package com.msajed.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.msajed.tv.domain.Place
import com.msajed.tv.domain.PlaceKind
import com.msajed.tv.domain.Places
import com.msajed.tv.domain.Region
import kotlin.math.roundToInt

internal enum class Group(val arabic: String, val kinds: Set<PlaceKind>) {
    CITIES("المحافظات والمدن", setOf(PlaceKind.GOVERNORATE, PlaceKind.TOWN)),
    DISTRICTS("أحياء المدن", setOf(PlaceKind.DISTRICT)),
    VILLAGES("القرى والهجر", setOf(PlaceKind.VILLAGE)),
}

private val itemShape = RoundedCornerShape(10.dp)

/**
 * Full-screen choice of the mosque's place, for a remote: regions on the right follow the focus,
 * their places are on the left. Typing searches the whole Kingdom, but is never required.
 */
@Composable
internal fun PlacePicker(places: Places, start: Place?, f: Formatters, onPick: (Place) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var region by remember { mutableStateOf(start?.region ?: Region.MAKKAH) }
        var group by remember { mutableStateOf(Group.CITIES) }
        var query by remember { mutableStateOf("") }
        val regionFocus = remember { Region.entries.associateWith { FocusRequester() } }
        val searching = Places.searchKey(query).isNotEmpty()
        val shown = remember(region, group, query) {
            // Districts of the city already chosen come first.
            if (searching) places.search(query)
            else places.inRegion(region, group.kinds).sortedBy { it.city != null && it.city != start?.name }
        }
        val listState = rememberLazyListState()
        LaunchedEffect(shown) { listState.scrollToItem(0) }
        LaunchedEffect(Unit) { regionFocus.getValue(region).requestFocus() }

        Column(
            Modifier.fillMaxSize().background(Bg).padding(horizontal = 36.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text("اختيار مكان المسجد", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.weight(1f)) {
                    TextRow("بحث", query, { query = it.take(40) }, imeAction = ImeAction.Search, placeholder = "اسم المدينة أو الحي")
                }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(
                    Modifier.width(210.dp).fillMaxHeight()
                        // Coming back from the list lands on the chosen region, not the one level with the row.
                        .focusProperties { onEnter = { regionFocus.getValue(region).requestFocus() } }
                        .focusGroup()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Region.entries.forEach { r ->
                        PickerItem(r.arabic, null, selected = r == region && !searching,
                            modifier = Modifier.focusRequester(regionFocus.getValue(r))
                                .onFocusChanged { if (it.isFocused) region = r },
                        ) { query = "" }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!searching) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Group.entries.forEach { g ->
                                val count = remember(region, g) { places.inRegion(region, g.kinds).size }
                                PickerItem("${g.arabic} (${f.number(count)})", null, selected = g == group,
                                    modifier = Modifier.weight(1f)) { group = g }
                            }
                        }
                    }
                    if (shown.isEmpty()) {
                        Text(
                            if (searching) "لا يوجد مكان بهذا الاسم. جرّب كتابة أقل، أو أدخل الإحداثيات من الإعدادات."
                            else "لا توجد أماكن من هذا النوع في القائمة لهذه المنطقة.",
                            color = Soft, fontSize = 20.sp, modifier = Modifier.padding(16.dp),
                        )
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(shown) { p ->
                            val detail = remember(p, searching) { describe(p, places, f, withRegion = searching) }
                            PickerItem(p.name, detail, modifier = Modifier.fillMaxWidth()) { onPick(p) }
                        }
                    }
                }
            }
            Text(
                "إن لم تجد حي المسجد أو قريته فاختر الأقرب، ثم أدخل الإحداثيات بدقة. المصادر: GeoNames (CC BY 4.0) وWikidata وOpenStreetMap",
                color = Soft.copy(alpha = .65f), fontSize = 14.sp, maxLines = 1,
            )
        }
    }
}

/** Tells apart the many places that share a name: the city of a district, the town nearest a village. */
internal fun describe(p: Place, places: Places, f: Formatters, withRegion: Boolean): String {
    val near = when (p.kind) {
        PlaceKind.DISTRICT -> "حي في ${p.city}"
        PlaceKind.VILLAGE -> places.nearestMain(p.latitude, p.longitude)?.let { (town, km) ->
            "${f.number(km.roundToInt().coerceAtLeast(1))} كم عن ${town.name}"
        }
        PlaceKind.GOVERNORATE, PlaceKind.TOWN -> null
    }
    val region = if (withRegion) "منطقة ${p.region.arabic}" else null
    return listOfNotNull(near, region).joinToString(" • ")
}

@Composable
private fun PickerItem(
    title: String,
    detail: String?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Row(
        modifier
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .background(if (focused || selected) Focus else CardBg, itemShape)
            .border(2.dp, if (focused) Gold else Color.Transparent, itemShape)
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, Modifier.weight(1f), color = if (focused || selected) Gold else Soft, fontSize = 20.sp,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!detail.isNullOrEmpty()) Text(detail, color = Soft.copy(alpha = .7f), fontSize = 16.sp, maxLines = 1)
    }
}
