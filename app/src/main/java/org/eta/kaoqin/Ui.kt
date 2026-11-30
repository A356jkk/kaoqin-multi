package org.eta.kaoqin

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

val BgColor = Color(0xFF0F1115)
val CardColor = Color(0xFF171A21)
val CardColor2 = Color(0xFF1E222B)
val LineColor = Color(0xFF262B36)
val FgColor = Color(0xFFE8ECF3)
val DimColor = Color(0xFF8B95A7)
val AccentColor = Color(0xFF4C8DFF)
val OkColor = Color(0xFF33C48D)
val WarnColor = Color(0xFFF0A13A)
val BadColor = Color(0xFFF05A5A)

@Composable
fun KaoqinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AccentColor,
            background = BgColor,
            surface = CardColor,
            onSurface = FgColor
        ),
        content = content
    )
}

@Composable
fun ChipBox(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) Color(0xFF24334D) else CardColor2,
        shape = RoundedCornerShape(50),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (selected) Color(0xFFA8C6FF) else DimColor,
            fontSize = 13.sp
        )
    }
}

@Composable
fun RowScope.Kpi(label: String, value: String, color: Color = FgColor) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
        Text(label, fontSize = 11.sp, color = DimColor)
    }
}

@Composable
fun Separator() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
}

@Composable
fun AppRoot(store: Store) {
    var tab by remember { mutableStateOf(0) }
    Scaffold(
        containerColor = BgColor,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF12151B)) {
                val titles = listOf("今日", "人员", "班次", "统计", "数据")
                titles.forEachIndexed { index, t ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Text(t.take(1), fontSize = 15.sp) },
                        label = { Text(t, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> TodayScreen(store)
                1 -> StaffScreen(store)
                2 -> ShiftScreen(store)
                3 -> StatScreen(store)
                else -> DataScreen(store)
            }
        }
    }
}

@Composable
fun TodayScreen(store: Store) {
    var date by remember { mutableStateOf(today()) }
    var filter by remember { mutableStateOf("all") }
    var batch by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var detailFor by remember { mutableStateOf<String?>(null) }
    var punchFor by remember { mutableStateOf<String?>(null) }

    val people = store.staff.filter { it.active }
    val pairs = people.map { it to calcDay(store, it.id, date) }
    val done = pairs.count { it.second.status == "done" || it.second.status == "late" }
    val onDuty = pairs.count { it.second.status == "in" }
    val missing = pairs.count { it.second.status == "none" }
    val totalMin = pairs.sumOf { it.second.workMin }

    val shown = when (filter) {
        "none" -> pairs.filter { it.second.status == "none" }
        "in" -> pairs.filter { it.second.status == "in" }
        "done" -> pairs.filter { it.second.status == "done" || it.second.status == "late" }
        "leave" -> pairs.filter { it.second.status == "leave" }
        else -> pairs
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { date = shiftDate(date, -1) }) { Text("‹") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$date", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("周${weekdayCn(date)}", fontSize = 11.sp, color = DimColor)
            }
            OutlinedButton(onClick = { date = shiftDate(date, 1) }) { Text("›") }
        }

        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Kpi("在册", people.size.toString())
                Kpi("已完成", done.toString(), OkColor)
                Kpi("在岗", onDuty.toString(), AccentColor)
                Kpi("未打卡", missing.toString(), if (missing > 0) BadColor else FgColor)
                Kpi("工时", String.format("%.1f", totalMin / 60.0))
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipBox("全员 ${pairs.size}", filter == "all") { filter = "all" }
            ChipBox("未打卡 $missing", filter == "none") { filter = "none" }
            ChipBox("在岗 $onDuty", filter == "in") { filter = "in" }
            ChipBox("已完成 $done", filter == "done") { filter = "done" }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChipBox(if (batch) "退出批量" else "批量打卡", batch) {
                batch = !batch
                selected.clear()
            }
            Spacer(Modifier.width(8.dp))
            Text("${selected.size} 已选", fontSize = 12.sp, color = DimColor)
            Spacer(Modifier.weight(1f))
            if (batch) {
                Button(onClick = {
                    selected.forEach { id -> quickPunch(store, id, "in", date) }
                    selected.clear()
                    batch = false
                }) { Text("一键上班") }
            }
        }

        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = { it.first.id }) { pair ->
                val staff = pair.first
                val info = pair.second
                PersonCard(
                    staff = staff,
                    info = info,
                    selectedFlag = selected.contains(staff.id),
                    batchMode = batch,
                    onClick = {
                        if (batch) {
                            if (selected.contains(staff.id)) selected.remove(staff.id) else selected.add(staff.id)
                        } else {
                            detailFor = staff.id
                        }
                    },
                    onIn = { quickPunch(store, staff.id, "in", date) },
                    onOut = { quickPunch(store, staff.id, "out", date) }
                )
            }
        }
    }

    detailFor?.let { id ->
        val staff = store.staffById(id)
        if (staff != null) {
            PersonDetailDialog(
                store = store,
                staff = staff,
                date = date,
                onDismiss = { detailFor = null },
                onEdit = { detailFor = null; punchFor = id },
                onRefresh = { }
            )
        }
    }

    punchFor?.let { id ->
        PunchDialog(
            store = store,
            staffId = id,
            date = date,
            onDismiss = { punchFor = null }
        )
    }
}

fun quickPunch(store: Store, staffId: String, kind: String, date: String) {
    val old = store.punchOf(staffId, date)
    val n = nowMinute()
    val now = if (old == null) {
        Punch(staffId = staffId, date = date, inMin = null, outMin = null, source = "手动")
    } else old

    val updated = when (kind) {
        "in" -> now.copy(inMin = n, source = "手动")
        "out" -> now.copy(outMin = n, source = "手动")
        else -> now
    }
    store.putPunch(updated)
}

@Composable
fun PersonCard(
    staff: Staff,
    info: DayInfo,
    selectedFlag: Boolean,
    batchMode: Boolean,
    onClick: () -> Unit,
    onIn: () -> Unit,
    onOut: () -> Unit
) {
    val statusColor = when (info.status) {
        "done" -> OkColor
        "late" -> WarnColor
        "in" -> AccentColor
        "leave" -> Color(0xFFB9A4FF)
        "none" -> BadColor
        else -> DimColor
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selectedFlag) Color(0xFF22314A) else CardColor
        ),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.width(40.dp).height(40.dp)
                    .background(Color(staff.color), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(staff.name.takeLast(2), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(staff.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    if (staff.group.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(staff.group, fontSize = 11.sp, color = DimColor)
                    }
                }
                val bits = mutableListOf<String>()
                if (info.punch?.inMin != null) bits.add("上 " + fmtTime(info.punch.inMin))
                if (info.punch?.outMin != null) bits.add("下 " + fmtTime(info.punch.outMin))
                if (info.workMin > 0) bits.add("工时 " + String.format("%.1f", info.workMin / 60.0) + "h")
                if (info.late > 0) bits.add("迟" + info.late + "分")
                if (info.early > 0) bits.add("早" + info.early + "分")
                val sub = if (bits.isEmpty()) {
                    info.shift?.let { it.inTimeText() + "-" + it.outTimeText() } ?: "未排班"
                } else bits.joinToString(" · ")
                Text(sub, fontSize = 12.sp, color = DimColor, maxLines = 1)
            }
            if (!batchMode) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(statusText(info), fontSize = 12.sp, color = statusColor, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Row {
                        if (info.punch?.inMin == null) {
                            TextButton(onClick = onIn) { Text("上班", fontSize = 12.sp) }
                        } else if (info.punch?.outMin == null) {
                            TextButton(onClick = onOut) { Text("下班", fontSize = 12.sp) }
                        }
                    }
                }
            } else {
                Text(if (selectedFlag) "✓" else "○", fontSize = 20.sp, color = if (selectedFlag) AccentColor else DimColor)
            }
        }
    }
}

fun Shift.inTimeText(): String = fmtTime(inMin)
fun Shift.outTimeText(): String = fmtTime(outMin)

@Composable
fun PersonDetailDialog(
    store: Store,
    staff: Staff,
    date: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRefresh: () -> Unit
) {
    val info = calcDay(store, staff.id, date)
    var showLeave by remember { mutableStateOf(false) }
    var showOt by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
        title = { Text(staff.name + " · " + date) },
        text = {
            Column {
                Text("班组：" + (staff.group.ifEmpty { "—" }), fontSize = 13.sp)
                Text("班次：" + (info.shift?.let { it.name + " " + it.inTimeText() + "-" + it.outTimeText() } ?: "休息/未排班"), fontSize = 13.sp)
                Text("状态：" + statusText(info), fontSize = 13.sp)
                if (info.workMin > 0) Text("工时：" + String.format("%.2f", info.workMin / 60.0) + " h", fontSize = 13.sp)
                if (info.otMin > 0) Text("加班：" + String.format("%.2f", info.otMin / 60.0) + " h", fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit) { Text("补卡", fontSize = 13.sp) }
                    OutlinedButton(onClick = { showLeave = true }) { Text("请假", fontSize = 13.sp) }
                    OutlinedButton(onClick = { showOt = true }) { Text("加班", fontSize = 13.sp) }
                }
            }
        }
    )

    if (showLeave) {
        LeaveDialog(store, staff.id, date, onDismiss = { showLeave = false; onRefresh() })
    }
    if (showOt) {
        OtDialog(store, staff.id, date, onDismiss = { showOt = false; onRefresh() })
    }
}

@Composable
fun PunchDialog(store: Store, staffId: String, date: String, onDismiss: () -> Unit) {
    val old = store.punchOf(staffId, date)
    var inText by remember { mutableStateOf(old?.inMin?.let { fmtTime(it) } ?: "") }
    var outText by remember { mutableStateOf(old?.outMin?.let { fmtTime(it) } ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("补卡 · $date") },
        confirmButton = {
            TextButton(onClick = {
                val i = parseTime(inText)
                val o = parseTime(outText)
                if (i == null && o == null) {
                    store.removePunch(staffId, date)
                } else {
                    store.putPunch(
                        Punch(
                            staffId = staffId,
                            date = date,
                            inMin = i,
                            outMin = o,
                            source = "补卡"
                        )
                    )
                }
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        text = {
            Column {
                OutlinedTextField(
                    value = inText,
                    onValueChange = { inText = it },
                    label = { Text("上班 HH:mm") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = outText,
                    onValueChange = { outText = it },
                    label = { Text("下班 HH:mm") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Text("留空表示缺卡；保存后来源记为「补卡」", fontSize = 11.sp, color = DimColor)
            }
        }
    )
}

@Composable
fun LeaveDialog(store: Store, staffId: String, date: String, onDismiss: () -> Unit) {
    var days by remember { mutableStateOf("1") }
    var type by remember { mutableStateOf("事假") }
    val types = listOf("事假", "病假", "年假", "调休", "婚丧")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("登记请假") },
        confirmButton = {
            TextButton(onClick = {
                val n = (days.toIntOrNull() ?: 1).coerceAtLeast(1)
                store.addLeave(LeaveRec(staffId = staffId, from = date, to = shiftDate(date, (n - 1).toLong()), type = type))
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        text = {
            Column {
                Text("开始：$date", fontSize = 13.sp)
                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it.filter { c -> c.isDigit() } },
                    label = { Text("天数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.forEach { t ->
                        ChipBox(t, type == t) { type = t }
                    }
                }
            }
        }
    )
}

@Composable
fun OtDialog(store: Store, staffId: String, date: String, onDismiss: () -> Unit) {
    var hours by remember { mutableStateOf("2") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("登记加班 · $date") },
        confirmButton = {
            TextButton(onClick = {
                store.addOvertime(OtRec(staffId = staffId, date = date, hours = hours.toDoubleOrNull() ?: 0.0, note = note))
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        text = {
            Column {
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    label = { Text("小时") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("事由") }, singleLine = true)
            }
        }
    )
}