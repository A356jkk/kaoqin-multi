package org.eta.kaoqin

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(10)

fun today(): String = LocalDate.now().toString()
fun shiftDate(date: String, days: Long): String = LocalDate.parse(date).plusDays(days).toString()
fun weekdayValue(date: String): Int = LocalDate.parse(date).dayOfWeek.value

fun fmtTime(min: Int?): String {
    if (min == null) return "--:--"
    val m = ((min % 1440) + 1440) % 1440
    return String.format("%02d:%02d", m / 60, m % 60)
}

fun parseTime(text: String): Int? {
    val t = text.trim().replace("：", ":")
    if (t.isEmpty()) return null
    val parts = t.split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun nowMinute(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

fun weekdayCn(date: String): String =
    arrayOf("一", "二", "三", "四", "五", "六", "日")[weekdayValue(date) - 1]

data class Staff(
    val id: String = newId(),
    val name: String = "",
    val code: String = "",
    val group: String = "",
    val color: Long = 0xFF4C8DFF,
    val shiftId: String = "",
    val active: Boolean = true
)

data class Shift(
    val id: String = newId(),
    val name: String = "标准班",
    val inMin: Int = 540,
    val outMin: Int = 1080,
    val breakMin: Int = 60,
    val flexMin: Int = 10,
    val crossDay: Boolean = false,
    val workdays: Set<Int> = setOf(1, 2, 3, 4, 5)
)

data class Schedule(val id: String = newId(), val date: String, val staffId: String, val shiftId: String?)
data class Punch(
    val id: String = newId(),
    val staffId: String,
    val date: String,
    val inMin: Int? = null,
    val outMin: Int? = null,
    val source: String = "手动"
)

data class LeaveRec(
    val id: String = newId(),
    val staffId: String,
    val from: String,
    val to: String,
    val type: String = "事假"
)

data class OtRec(
    val id: String = newId(),
    val staffId: String,
    val date: String,
    val hours: Double,
    val note: String = ""
)

private fun jo(): JSONObject = JSONObject()

private fun readArr(root: JSONObject, key: String): JSONArray =
    root.optJSONArray(key) ?: JSONArray()

class Store(ctx: Context) {

    private val file = File(ctx.filesDir, "kaoqin.json")

    var staff by mutableStateOf<List<Staff>>(emptyList())
    var shifts by mutableStateOf<List<Shift>>(emptyList())
    var schedules by mutableStateOf<List<Schedule>>(emptyList())
    var punches by mutableStateOf<List<Punch>>(emptyList())
    var leaves by mutableStateOf<List<LeaveRec>>(emptyList())
    var overtimes by mutableStateOf<List<OtRec>>(emptyList())

    init {
        load()
        if (shifts.isEmpty()) {
            shifts = listOf(Shift())
            save()
        }
    }

    fun load() {
        if (!file.exists()) return
        try {
            val root = JSONObject(file.readText())
            val sl = mutableListOf<Staff>()
            val arrS = readArr(root, "staff")
            for (i in 0 until arrS.length()) {
                val o = arrS.getJSONObject(i)
                sl.add(
                    Staff(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        code = o.optString("code"),
                        group = o.optString("group"),
                        color = o.optLong("color", 0xFF4C8DFF),
                        shiftId = o.optString("shiftId"),
                        active = o.optBoolean("active", true)
                    )
                )
            }
            staff = sl

            val shl = mutableListOf<Shift>()
            val arrSh = readArr(root, "shifts")
            for (i in 0 until arrSh.length()) {
                val o = arrSh.getJSONObject(i)
                val wd = mutableSetOf<Int>()
                val w = o.optJSONArray("workdays")
                if (w != null) for (k in 0 until w.length()) wd.add(w.getInt(k))
                shl.add(
                    Shift(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        inMin = o.optInt("inMin", 540),
                        outMin = o.optInt("outMin", 1080),
                        breakMin = o.optInt("breakMin", 60),
                        flexMin = o.optInt("flexMin", 10),
                        crossDay = o.optBoolean("crossDay", false),
                        workdays = if (wd.isEmpty()) setOf(1, 2, 3, 4, 5) else wd
                    )
                )
            }
            shifts = shl

            val scl = mutableListOf<Schedule>()
            val arrSc = readArr(root, "schedules")
            for (i in 0 until arrSc.length()) {
                val o = arrSc.getJSONObject(i)
                scl.add(
                    Schedule(
                        id = o.optString("id"),
                        date = o.optString("date"),
                        staffId = o.optString("staffId"),
                        shiftId = if (o.isNull("shiftId")) null else o.optString("shiftId")
                    )
                )
            }
            schedules = scl

            val pl = mutableListOf<Punch>()
            val arrP = readArr(root, "punches")
            for (i in 0 until arrP.length()) {
                val o = arrP.getJSONObject(i)
                pl.add(
                    Punch(
                        id = o.optString("id"),
                        staffId = o.optString("staffId"),
                        date = o.optString("date"),
                        inMin = if (o.isNull("inMin")) null else o.optInt("inMin"),
                        outMin = if (o.isNull("outMin")) null else o.optInt("outMin"),
                        source = o.optString("source")
                    )
                )
            }
            punches = pl

            val ll = mutableListOf<LeaveRec>()
            val arrL = readArr(root, "leaves")
            for (i in 0 until arrL.length()) {
                val o = arrL.getJSONObject(i)
                ll.add(
                    LeaveRec(
                        id = o.optString("id"),
                        staffId = o.optString("staffId"),
                        from = o.optString("from"),
                        to = o.optString("to"),
                        type = o.optString("type")
                    )
                )
            }
            leaves = ll

            val ol = mutableListOf<OtRec>()
            val arrO = readArr(root, "overtimes")
            for (i in 0 until arrO.length()) {
                val o = arrO.getJSONObject(i)
                ol.add(
                    OtRec(
                        id = o.optString("id"),
                        staffId = o.optString("staffId"),
                        date = o.optString("date"),
                        hours = o.optDouble("hours", 0.0),
                        note = o.optString("note")
                    )
                )
            }
            overtimes = ol
        } catch (e: Exception) {
            // 数据损坏时保持空库，不抛给 UI
        }
    }

    fun save() {
        try {
            val root = jo()
            val a1 = JSONArray()
            staff.forEach {
                a1.put(
                    jo().put("id", it.id).put("name", it.name).put("code", it.code)
                        .put("group", it.group).put("color", it.color)
                        .put("shiftId", it.shiftId).put("active", it.active)
                )
            }
            root.put("staff", a1)

            val a2 = JSONArray()
            shifts.forEach {
                val wd = JSONArray()
                it.workdays.sorted().forEach { d -> wd.put(d) }
                a2.put(
                    jo().put("id", it.id).put("name", it.name).put("inMin", it.inMin)
                        .put("outMin", it.outMin).put("breakMin", it.breakMin)
                        .put("flexMin", it.flexMin).put("crossDay", it.crossDay)
                        .put("workdays", wd)
                )
            }
            root.put("shifts", a2)

            val a3 = JSONArray()
            schedules.forEach {
                a3.put(
                    jo().put("id", it.id).put("date", it.date).put("staffId", it.staffId)
                        .put("shiftId", it.shiftId ?: JSONObject.NULL)
                )
            }
            root.put("schedules", a3)

            val a4 = JSONArray()
            punches.forEach {
                a4.put(
                    jo().put("id", it.id).put("staffId", it.staffId).put("date", it.date)
                        .put("inMin", it.inMin ?: JSONObject.NULL)
                        .put("outMin", it.outMin ?: JSONObject.NULL)
                        .put("source", it.source)
                )
            }
            root.put("punches", a4)

            val a5 = JSONArray()
            leaves.forEach {
                a5.put(
                    jo().put("id", it.id).put("staffId", it.staffId).put("from", it.from)
                        .put("to", it.to).put("type", it.type)
                )
            }
            root.put("leaves", a5)

            val a6 = JSONArray()
            overtimes.forEach {
                a6.put(
                    jo().put("id", it.id).put("staffId", it.staffId).put("date", it.date)
                        .put("hours", it.hours).put("note", it.note)
                )
            }
            root.put("overtimes", a6)

            file.writeText(root.toString())
        } catch (e: Exception) {
            // 忽略写盘失败
        }
    }

    fun shiftById(id: String?): Shift? = shifts.firstOrNull { it.id == id }

    fun upsertStaff(s: Staff) {
        staff = staff.filterNot { it.id == s.id } + s
        save()
    }

    fun removeStaff(id: String) {
        staff = staff.filterNot { it.id == id }
        save()
    }

    fun upsertShift(s: Shift) {
        shifts = shifts.filterNot { it.id == s.id } + s
        save()
    }

    fun removeShift(id: String) {
        if (shifts.size <= 1) return
        shifts = shifts.filterNot { it.id == id }
        save()
    }

    fun setSchedule(date: String, staffId: String, shiftId: String?) {
        val old = schedules.firstOrNull { it.date == date && it.staffId == staffId }
        val rec = old?.copy(shiftId = shiftId) ?: Schedule(date = date, staffId = staffId, shiftId = shiftId)
        schedules = schedules.filterNot { it.date == date && it.staffId == staffId } + rec
        save()
    }

    fun punchOf(staffId: String, date: String): Punch? =
        punches.firstOrNull { it.staffId == staffId && it.date == date }

    fun putPunch(p: Punch) {
        punches = punches.filterNot { it.staffId == p.staffId && it.date == p.date } + p
        save()
    }

    fun removePunch(staffId: String, date: String) {
        punches = punches.filterNot { it.staffId == staffId && it.date == date }
        save()
    }

    fun leaveOf(staffId: String, date: String): LeaveRec? =
        leaves.firstOrNull { it.staffId == staffId && it.from <= date && date <= it.to }

    fun addLeave(l: LeaveRec) {
        leaves = leaves + l
        save()
    }

    fun otMinutes(staffId: String, date: String): Int =
        (overtimes.filter { it.staffId == staffId && it.date == date }.sumOf { it.hours } * 60).toInt()

    fun addOvertime(o: OtRec) {
        overtimes = overtimes + o
        save()
    }

    fun wipe() {
        staff = emptyList()
        schedules = emptyList()
        punches = emptyList()
        leaves = emptyList()
        overtimes = emptyList()
        shifts = listOf(Shift())
        save()
    }

    fun staffById(id: String): Staff? = staff.firstOrNull { it.id == id }
}