package org.eta.kaoqin

data class DayInfo(
    val scheduled: Boolean = false,
    val shift: Shift? = null,
    val punch: Punch? = null,
    val leave: LeaveRec? = null,
    val late: Int = 0,
    val early: Int = 0,
    val workMin: Int = 0,
    val otMin: Int = 0,
    val status: String = "none"
)

fun calcDay(store: Store, staffId: String, date: String): DayInfo {
    val staff = store.staffById(staffId)
    val sc = store.schedules.firstOrNull { it.staffId == staffId && it.date == date }

    val shift: Shift?
    val scheduled: Boolean
    if (sc != null) {
        shift = store.shiftById(sc.shiftId)
        scheduled = sc.shiftId != null && shift != null
    } else {
        shift = store.shiftById(staff?.shiftId)
        scheduled = shift != null && shift.workdays.contains(weekdayValue(date))
    }

    val p = store.punchOf(staffId, date)
    val lv = store.leaveOf(staffId, date)

    var late = 0
    var early = 0
    var work = 0

    if (p != null && (p.inMin != null || p.outMin != null)) {
        if (p.inMin != null && shift != null) {
            val limit = shift.inMin + shift.flexMin
            if (p.inMin > limit) late = p.inMin - limit
        }
        if (p.outMin != null && shift != null) {
            var end = shift.outMin
            if (shift.crossDay || shift.outMin < shift.inMin) end += 1440
            var out = p.outMin
            val start = p.inMin ?: shift.inMin
            if (out < start) out += 1440
            val limit = end - shift.flexMin
            if (out < limit) early = limit - out
        }
        if (p.inMin != null && p.outMin != null) {
            var a = p.inMin
            var b = p.outMin
            if (b < a) b += 1440
            work = (b - a - (shift?.breakMin ?: 0)).coerceAtLeast(0)
        }
    }

    val std: Int = if (shift != null) {
        var a = shift.inMin
        var b = shift.outMin
        if (shift.crossDay || b < a) b += 1440
        (b - a - shift.breakMin).coerceAtLeast(0)
    } else 480

    val ot = (work - std).coerceAtLeast(0) + store.otMinutes(staffId, date)

    val status = when {
        lv != null -> "leave"
        p != null && p.inMin != null && p.outMin != null -> if (late > 0 || early > 0) "late" else "done"
        p != null && (p.inMin != null || p.outMin != null) -> "in"
        scheduled -> "none"
        else -> "rest"
    }

    return DayInfo(scheduled, shift, p, lv, late, early, work, ot, status)
}

fun statusText(info: DayInfo): String = when (info.status) {
    "leave" -> "请假"
    "done" -> "已完成"
    "late" -> if (info.late > 0 && info.early > 0) "迟到·早退" else if (info.late > 0) "迟到" else "早退"
    "in" -> "在岗"
    "none" -> "未打卡"
    else -> "休息"
}

fun monthDays(year: Int, month: Int): Int = java.time.YearMonth.of(year, month).lengthOfMonth()

fun monthPrefix(date: String): String = date.substring(0, 7)