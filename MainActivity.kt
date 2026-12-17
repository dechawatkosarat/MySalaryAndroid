package com.example.mysalary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DayEntry(
    val date: String,
    val workday: Boolean = true,
    val leafHours: Double = 0.0,
    val shift: Boolean = false,
    val ot15: Double = 0.0,
    val holidayOt: Double = 0.0
)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("salary_data", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { SalaryApp(prefs) } }
    }
}

@Composable
fun SalaryApp(prefs: android.content.SharedPreferences) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var entries by remember { mutableStateOf(loadEntries(prefs, month)) }
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var leaf by remember { mutableStateOf("") }
    var workday by remember { mutableStateOf(true) }
    var shift by remember { mutableStateOf(false) }
    var ot15 by remember { mutableStateOf("") }
    var holiday by remember { mutableStateOf("") }

    fun refresh() { entries = loadEntries(prefs, month) }
    val totalDays = entries.count { it.workday }
    val leafHours = entries.sumOf { it.leafHours }
    val shifts = entries.count { it.shift }
    val ot15Hours = entries.sumOf { it.ot15 }
    val holidayHours = entries.sumOf { it.holidayOt }
    val salary = 12000.0 + 150.0 * totalDays + 32.0 * leafHours +
            1600.0 + 100.0 * shifts + 75.0 * ot15Hours + 50.0 * holidayHours

    fun money(v: Double) = String.format(Locale("th", "TH"), "%,.2f", v)

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("My Salary", style = MaterialTheme.typography.headlineMedium)
                Text("คำนวณเงินเดือนส่วนตัว • บันทึกข้อมูลในเครื่อง")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        month = month.minusMonths(1); refresh()
                    }) { Text("เดือนก่อน") }
                    Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("th", "TH"))),
                        modifier = Modifier.padding(top = 14.dp))
                    OutlinedButton(onClick = {
                        month = month.plusMonths(1); refresh()
                    }) { Text("เดือนถัดไป") }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("เงินรวมก่อนหัก", style = MaterialTheme.typography.titleMedium)
                        Text("${money(salary)} บาท", style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Text("สวัสดิการนับทุกวันที่มาทำงาน รวมวันหยุดที่มา OT • ค่าความปลอดภัยและคุณภาพ 1,600 บาทเต็มทุกเดือน")
                    }
                }
            }
            item {
                Text("บันทึกข้อมูลรายวัน", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = selectedDate, onValueChange = { selectedDate = it },
                    label = { Text("วันที่ (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = leaf, onValueChange = { leaf = it },
                    label = { Text("ชั่วโมงใบเงินของวันนี้") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth())
                Row {
                    Checkbox(checked = workday, onCheckedChange = { workday = it })
                    Text("มาทำงานวันนี้ (ได้สวัสดิการ 150 บาท รวมวันหยุดที่มา OT)", modifier = Modifier.padding(top = 12.dp))
                }
                Row {
                    Checkbox(checked = shift, onCheckedChange = { shift = it })
                    Text("เข้ากะ (100 บาท)", modifier = Modifier.padding(top = 12.dp))
                }
                OutlinedTextField(value = ot15, onValueChange = { ot15 = it },
                    label = { Text("OT 1.5 (ชั่วโมง × 75 บาท)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = holiday, onValueChange = { holiday = it },
                    label = { Text("OT วันหยุด (ชั่วโมง × 50 บาท)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    val date = runCatching { LocalDate.parse(selectedDate).toString() }.getOrNull()
                    if (date != null && YearMonth.from(LocalDate.parse(date)) == month) {
                        val updated = entries.filterNot { it.date == date } + DayEntry(
                            date, workday, leaf.toDoubleOrNull() ?: 0.0, shift,
                            ot15.toDoubleOrNull() ?: 0.0, holiday.toDoubleOrNull() ?: 0.0
                        )
                        saveEntries(prefs, month, updated)
                        refresh()
                        leaf = ""; ot15 = ""; holiday = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("บันทึกข้อมูลวันนี้") }
                Text("หมายเหตุ: วันที่ต้องกรอกเป็นรูปแบบ 2026-12-17")
            }
            item { Text("สรุปรายการของเดือนนี้", style = MaterialTheme.typography.titleLarge) }
            item { SummaryRow("เงินเดือนพื้นฐาน", 12000.0, ::money) }
            item { SummaryRow("สวัสดิการ ($totalDays วัน × 150)", totalDays * 150.0, ::money) }
            item { SummaryRow("ค่าผลงาน ($leafHours ชม. × 32)", leafHours * 32.0, ::money) }
            item { SummaryRow("ค่าความปลอดภัยและคุณภาพ", 1600.0, ::money) }
            item { SummaryRow("ค่ากะ ($shifts วัน × 100)", shifts * 100.0, ::money) }
            item { SummaryRow("OT 1.5 ($ot15Hours ชม. × 75)", ot15Hours * 75.0, ::money) }
            item { SummaryRow("OT วันหยุด ($holidayHours ชม. × 50)", holidayHours * 50.0, ::money) }
            item { Text("ประวัติรายวัน", style = MaterialTheme.typography.titleLarge) }
            items(entries.sortedByDescending { it.date }) { e ->
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Text(e.date, style = MaterialTheme.typography.titleMedium)
                        Text("ใบเงิน ${e.leafHours} ชม. • ${if (e.workday) "ทำงาน" else "ไม่คิดสวัสดิการ"} • ${if (e.shift) "เข้ากะ" else "ไม่เข้ากะ"}")
                        Text("OT 1.5 ${e.ot15} ชม. • OT วันหยุด ${e.holidayOt} ชม.")
                        TextButton(onClick = {
                            selectedDate = e.date
                            leaf = e.leafHours.toString()
                            workday = e.workday
                            shift = e.shift
                            ot15 = e.ot15.toString()
                            holiday = e.holidayOt.toString()
                        }) { Text("แก้ไขรายการ") }
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryRow(label: String, amount: Double, money: (Double) -> String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Text("${money(amount)} บาท")
    }
}

fun key(month: YearMonth) = "entries_${month}"
fun loadEntries(prefs: android.content.SharedPreferences, month: YearMonth): List<DayEntry> {
    val arr = runCatching { JSONArray(prefs.getString(key(month), "[]")) }.getOrElse { JSONArray() }
    return (0 until arr.length()).mapNotNull { i ->
        runCatching {
            val o = arr.getJSONObject(i)
            DayEntry(o.getString("date"), o.optBoolean("workday", true),
                o.optDouble("leafHours", 0.0), o.optBoolean("shift", false),
                o.optDouble("ot15", 0.0), o.optDouble("holidayOt", 0.0))
        }.getOrNull()
    }
}
fun saveEntries(prefs: android.content.SharedPreferences, month: YearMonth, entries: List<DayEntry>) {
    val arr = JSONArray()
    entries.forEach { e ->
        arr.put(JSONObject().put("date", e.date).put("workday", e.workday)
            .put("leafHours", e.leafHours).put("shift", e.shift)
            .put("ot15", e.ot15).put("holidayOt", e.holidayOt))
    }
    prefs.edit().putString(key(month), arr.toString()).apply()
}
