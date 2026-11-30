package org.eta.kaoqin

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/* ---------------- 人员 ---------------- */

@Composable
fun StaffScreen(store: Store) {
    var editing by remember { mutableStateOf<Staff?>(null) }
    var creating by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("人员名单", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Button(onClick = { creating = true }) { Text("新增人员") }
        }
        Spacer(Modifier.height(10.dp))
        val list = store.staff.sortedWith(compareBy({ it.group }, { it.name }))
        if (list.isEmpty()) {
            Text("还没有人员，先新增", color = DimColor, fontSize = 14.sp)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { s ->
                val sh = store.shiftById(s.shiftId)
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardColor),
                    modifier = Modifier.fillMaxWidth().clickable { editing = s }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.width(38.dp).height(38.dp)
                                .background(Color(s.color), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(s.name.takeLast(2), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                if (s.code.isNotEmpty()) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.code, fontSize = 11.sp, color = DimColor)
                                }
                                if (!s.active) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("离职", fontSize = 10.sp, color = BadColor)
                                }
                            }
                            Text(
                                (s.group.ifEmpty { "未分组" }) + " · " +
                                    (sh?.let { it.name + " " + it.inTimeText() + "-" + it.outTimeText() } ?: "未设班次"),
                                fontSize = 12.sp, color = DimColor
                            )
                        }
                    }
                }
            }
        }
    }

    if (creating) StaffDialog(store, null) { creating = false }
    editing?.let { s -> StaffDialog(store, s) { editing = null } }
}

@Composable
fun StaffDialog(store: Store, existing: Staff?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var group by remember { mutableStateOf(existing?.group ?: "") }
    var shiftId by remember { mutableStateOf(existing?.shiftId ?: (store.shifts.firstOrNull()?.id ?: "")) }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "新增人员" else "编辑人员") },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) return@TextButton
                val s = (existing ?: Staff()).copy(
                    name = name.trim(),
                    code = code.trim(),
                    group = group.trim(),
                    shiftId = shiftId,
                    active = active
                )
                store.upsertStaff(s)
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton(onClick = {
                        store.removeStaff(existing.id)
                        onDismiss()
                    }) { Text("删除", color = BadColor) }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("姓名") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("工号") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("班组") }, singleLine = true)
                Spacer(Modifier.height(10.dp))
                Text("默认班次", fontSize = 12.sp, color = DimColor)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    store.shifts.forEach { sh ->
                        ChipBox(sh.name, shiftId == sh.id) { shiftId = sh.id }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChipBox("在职", active) { active = true }
                    ChipBox("离职", !active) { active = false }
                }
            }
        }
    )
}

/* ---------------- 班次与排班 ---------------- */

@Composable
fun ShiftScreen(store: Store) {
    var editing by remember { mutableStateOf<Shift?>(null) }
    var creating by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf(today()) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("班次", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Button(onClick = { creating = true }) { Text("新增班次") }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(store.shifts, key = { it.id }) { sh ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardColor),
                    modifier = Modifier.fillMaxWidth().clickable { editing = sh }
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(sh.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(
                            sh.inTimeText() + "-" + sh.outTimeText() +
                                (if (sh.crossDay) " 次日" else "") +
                                " · 休息" + sh.breakMin + "分 · 弹性" + sh.flexMin + "分",
                            fontSize = 12.sp, color = DimColor
                        )
                        Text(
                            "工作日：" + sh.workdays.sorted().joinToString("") { "周" + listOf("一", "二", "三", "四", "五", "六", "日")[it - 1] },
                            fontSize = 12.sp, color = DimColor
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("按天排班", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("覆盖某人在某天的班次，休息 = 不计应出勤", fontSize = 11.sp, color = DimColor)
                }
                Button(onClick = { showSchedule = true }) { Text("打开") }
            }
        }
    }

    if (creating) ShiftDialog(store, null) { creating = false }
    editing?.let { sh -> ShiftDialog(store, sh) { editing = null } }
    if (showSchedule) ScheduleDialog(store, date, { date = it }) { showSchedule = false }
}

@Composable
fun ShiftDialog(store: Store, existing: Shift?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "新班次") }
    var inText by remember { mutableStateOf(fmtTime(existing?.inMin ?: 540)) }
    var outText by remember { mutableStateOf(fmtTime(existing?.outMin ?: 1080)) }
    var breakText by remember { mutableStateOf((existing?.breakMin ?: 60).toString()) }
    var flexText by remember { mutableStateOf((existing?.flexMin ?: 10).toString()) }
    var cross by remember { mutableStateOf(existing?.crossDay ?: false) }
    val wd = remember { mutableStateListOf<Int>().apply { addAll(existing?.workdays ?: setOf(1, 2, 3, 4, 5)) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "新增班次" else "编辑班次") },
        confirmButton = {
            TextButton(onClick = {
                val i = parseTime(inText) ?: 540
                val o = parseTime(outText) ?: 1080
                val s = (existing ?: Shift()).copy(
                    name = name.trim().ifEmpty { "未命名" },
                    inMin = i,
                    outMin = o,
                    breakMin = breakText.toIntOrNull() ?: 0,
                    flexMin = flexText.toIntOrNull() ?: 0,
                    crossDay = cross,
                    workdays = wd.toSet().ifEmpty { setOf(1, 2, 3, 4, 5) }
                )
                store.upsertShift(s)
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton(onClick = {
                        store.removeShift(existing.id)
                        onDismiss()
                    }) { Text("删除", color = BadColor) }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("名称") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inText, onValueChange = { inText = it },
                        label = { Text("上班") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = outText, onValueChange = { outText = it },
                        label = { Text("下班") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = breakText, onValueChange = { breakText = it.filter { c -> c.isDigit() } },
                        label = { Text("休息(分)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = flexText, onValueChange = { flexText = it.filter { c -> c.isDigit() } },
                        label = { Text("弹性(分)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChipBox("不跨天", !cross) { cross = false }
                    ChipBox("跨天", cross) { cross = true }
                }
                Spacer(Modifier.height(10.dp))
                Text("工作日", fontSize = 12.sp, color = DimColor)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { d ->
                        val label = "周" + listOf("一", "二", "三", "四", "五", "六", "日")[d - 1]
                        ChipBox(label, wd.contains(d)) {
                            if (wd.contains(d)) wd.remove(d) else wd.add(d)
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun ScheduleDialog(store: Store, date: String, onDateChange: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("排班") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
        text = {
            Column(Modifier.height(420.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { onDateChange(shiftDate(date, -1)) }) { Text("‹") }
                    Text(date, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    OutlinedButton(onClick = { onDateChange(shiftDate(date, 1)) }) { Text("›") }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(store.staff.filter { it.active }, key = { it.id }) { s ->
                        val cur = store.schedules.firstOrNull { it.staffId == s.id && it.date == date }?.shiftId
                        Column {
                            Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(4.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ChipBox("休息", cur == null) { store.setSchedule(date, s.id, null) }
                                store.shifts.forEach { sh ->
                                    ChipBox(sh.name, cur == sh.id) { store.setSchedule(date, s.id, sh.id) }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

/* ---------------- 统计 ---------------- */

@Composable
fun StatScreen(store: Store) {
    var month by remember { mutableStateOf(today().substring(0, 7)) }
    var detail by remember { mutableStateOf<String?>(null) }

    val year = month.substring(0, 4).toIntOrNull() ?: 2026
    val mon = month.substring(5, 7).toIntOrNull() ?: 1
    val days = monthDays(year, mon)

    val rows = store.staff.filter { it.active }.map { s ->
        var sched = 0; var done = 0; var late = 0; var early = 0; var miss = 0; var leave = 0; var work = 0; var ot = 0
        for (d in 1..days) {
            val date = month + "-" + d.toString().padStart(2, '0')
            val info = calcDay(store, s.id, date)
            if (info.status == "leave") { leave++; continue }
            if (info.scheduled) sched++
            if (info.punch?.inMin != null && info.punch?.outMin != null) done++
            if (info.late > 0) late++
            if (info.early > 0) early++
            if (info.scheduled && (info.punch == null || info.punch.inMin == null || info.punch.outMin == null)) miss++
            work += info.workMin
            ot += info.otMin
        }
        MonthRow(s, sched, done, late, early, miss, leave, work, ot)
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                var y = year; var m = mon - 1
                if (m < 1) { m = 12; y -= 1 }
                month = y.toString() + "-" + m.toString().padStart(2, '0')
            }) { Text("‹") }
            Text(month, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            OutlinedButton(onClick = {
                var y = year; var m = mon + 1
                if (m > 12) { m = 1; y += 1 }
                month = y.toString() + "-" + m.toString().padStart(2, '0')
            }) { Text("›") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "应出勤 " + rows.sumOf { it.sched } + " 人日 · 工时 " +
                String.format("%.0f", rows.sumOf { it.work } / 60.0) + " h · 加班 " +
                String.format("%.1f", rows.sumOf { it.ot } / 60.0) + " h",
            fontSize = 12.sp, color = DimColor
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("姓名", Modifier.weight(1.4f), fontSize = 11.sp, color = DimColor)
            Text("应出", Modifier.weight(0.8f), fontSize = 11.sp, color = DimColor)
            Text("实出", Modifier.weight(0.8f), fontSize = 11.sp, color = DimColor)
            Text("缺卡", Modifier.weight(0.8f), fontSize = 11.sp, color = DimColor)
            Text("迟到", Modifier.weight(0.8f), fontSize = 11.sp, color = DimColor)
            Text("工时", Modifier.weight(0.9f), fontSize = 11.sp, color = DimColor)
            Text("加班", Modifier.weight(0.9f), fontSize = 11.sp, color = DimColor)
        }
        Spacer(Modifier.height(6.dp))
        Separator()
        LazyColumn {
            items(rows, key = { it.staff.id }) { r ->
                Column(Modifier.clickable { detail = r.staff.id }) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                        Text(r.staff.name, Modifier.weight(1.4f), fontSize = 13.sp)
                        Text(r.sched.toString(), Modifier.weight(0.8f), fontSize = 13.sp)
                        Text(r.done.toString(), Modifier.weight(0.8f), fontSize = 13.sp)
                        Text(r.miss.toString(), Modifier.weight(0.8f), fontSize = 13.sp,
                            color = if (r.miss > 0) BadColor else FgColor)
                        Text(r.late.toString(), Modifier.weight(0.8f), fontSize = 13.sp,
                            color = if (r.late > 0) WarnColor else FgColor)
                        Text(String.format("%.1f", r.work / 60.0), Modifier.weight(0.9f), fontSize = 13.sp)
                        Text(String.format("%.1f", r.ot / 60.0), Modifier.weight(0.9f), fontSize = 13.sp)
                    }
                    Separator()
                }
            }
        }
    }

    detail?.let { id ->
        val s = store.staffById(id)
        if (s != null) MonthDetailDialog(store, s, month, year, mon, days) { detail = null }
    }
}

data class MonthRow(
    val staff: Staff,
    val sched: Int,
    val done: Int,
    val late: Int,
    val early: Int,
    val miss: Int,
    val leave: Int,
    val work: Int,
    val ot: Int
)

@Composable
fun MonthDetailDialog(store: Store, staff: Staff, month: String, year: Int, mon: Int, days: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(staff.name + " · " + month) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
        text = {
            LazyColumn(Modifier.height(420.dp)) {
                items((1..days).toList()) { d ->
                    val date = month + "-" + d.toString().padStart(2, '0')
                    val info = calcDay(store, staff.id, date)
                    if (info.scheduled || info.punch != null || info.leave != null) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text("$d 周${weekdayCn(date)}", Modifier.weight(1f), fontSize = 12.sp)
                            Text(
                                (info.punch?.inMin?.let { fmtTime(it) } ?: "--:--") + "-" +
                                    (info.punch?.outMin?.let { fmtTime(it) } ?: "--:--"),
                                Modifier.weight(1.4f), fontSize = 12.sp
                            )
                            Text(String.format("%.1f", info.workMin / 60.0), Modifier.weight(0.7f), fontSize = 12.sp)
                            Text(statusText(info), Modifier.weight(1f), fontSize = 12.sp, color = DimColor)
                        }
                    }
                }
            }
        }
    )
}

/* ---------------- 数据 ---------------- */

@Composable
fun DataScreen(store: Store) {
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Text("导出与备份", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
            Column(Modifier.padding(12.dp)) {
                Button(onClick = {
                    msg = exportMonthCsv(ctx, store)
                }) { Text("导出本月考勤 CSV") }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    msg = exportStaffCsv(ctx, store)
                }) { Text("导出人员名单 CSV") }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    msg = exportBackup(ctx, store)
                }) { Text("完整备份 JSON") }
                if (msg.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(msg, fontSize = 11.sp, color = DimColor)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
            Column(Modifier.padding(12.dp)) {
                Text("说明", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "数据只保存在本机应用私有目录（kaoqin.json），无网络请求、无账号、无云同步。\n" +
                        "导出文件写到应用外部目录，可用文件管理器复制走。",
                    fontSize = 12.sp, color = DimColor
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { store.wipe(); msg = "已清空" }) {
            Text("清空全部数据", color = BadColor)
        }
    }
}

fun csvEscape(v: String): String = "\"" + v.replace("\"", "\"\"") + "\""

fun exportDir(ctx: Context): File {
    val d = ctx.getExternalFilesDir(null) ?: ctx.filesDir
    if (!d.exists()) d.mkdirs()
    return d
}

fun exportMonthCsv(ctx: Context, store: Store): String {
    val month = today().substring(0, 7)
    val year = month.substring(0, 4).toInt()
    val mon = month.substring(5, 7).toInt()
    val days = monthDays(year, mon)
    val sb = StringBuilder()
    sb.append("\uFEFF日期,姓名,班组,班次,上班,下班,工时h,加班h,迟到分,早退分,请假,来源\n")
    store.staff.filter { it.active }.forEach { s ->
        for (d in 1..days) {
            val date = month + "-" + d.toString().padStart(2, '0')
            val info = calcDay(store, s.id, date)
            if (!info.scheduled && info.punch == null && info.leave == null) continue
            sb.append(
                listOf(
                    date, s.name, s.group, info.shift?.name ?: "",
                    info.punch?.inMin?.let { fmtTime(it) } ?: "",
                    info.punch?.outMin?.let { fmtTime(it) } ?: "",
                    String.format("%.2f", info.workMin / 60.0),
                    String.format("%.2f", info.otMin / 60.0),
                    info.late.toString(), info.early.toString(),
                    info.leave?.type ?: "",
                    info.punch?.source ?: ""
                ).joinToString(",") { csvEscape(it) }
            ).append("\n")
        }
    }
    val f = File(exportDir(ctx), "考勤-$month.csv")
    f.writeText(sb.toString())
    return "已导出：" + f.absolutePath
}

fun exportStaffCsv(ctx: Context, store: Store): String {
    val sb = StringBuilder()
    sb.append("\uFEFF姓名,工号,班组,班次,状态\n")
    store.staff.forEach { s ->
        val sh = store.shiftById(s.shiftId)
        sb.append(
            listOf(s.name, s.code, s.group, sh?.name ?: "", if (s.active) "在职" else "离职")
                .joinToString(",") { csvEscape(it) }
        ).append("\n")
    }
    val f = File(exportDir(ctx), "人员名单.csv")
    f.writeText(sb.toString())
    return "已导出：" + f.absolutePath
}

fun exportBackup(ctx: Context, store: Store): String {
    val src = File(ctx.filesDir, "kaoqin.json")
    val dst = File(exportDir(ctx), "考勤备份-" + today() + ".json")
    if (src.exists()) {
        dst.writeText(src.readText())
        return "已备份：" + dst.absolutePath
    }
    return "暂无数据可备份"
}