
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
import java.util.Locale

data class DayEntry(
    val date: String,
    val workday: Boolean,
    val leaf: Double,
    val shift: Boolean,
    val ot15: Double,
    val holiday: Double
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("salary", MODE_PRIVATE)
        setContent {
            MaterialTheme {
                SalaryScreen(prefs)
            }
        }
    }
}

@Composable
fun SalaryScreen(prefs: android.content.SharedPreferences) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var entries by remember { mutableStateOf(load(prefs, month)) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var leaf by remember { mutableStateOf("") }
    var ot by remember { mutableStateOf("") }
    var holiday by remember { mutableStateOf("") }
    var workday by remember { mutableStateOf(true) }
    var shift by remember { mutableStateOf(false) }

    val days = entries.count { it.workday }
    val shifts = entries.count { it.shift }
    val hours = entries.sumOf { it.leaf }
    val otHours = entries.sumOf { it.ot15 }
    val holidayHours = entries.sumOf { it.holiday }

    val total = 12000.0 + days * 150.0 +
        hours * 32.0 + 1600.0 +
        shifts * 100.0 +
        otHours * 75.0 +
        holidayHours * 50.0

    fun refresh() {
        entries = load(prefs, month)
    }

    fun saveDay() {
        val parsed = runCatching { LocalDate.parse(date) }.getOrNull()
        if (parsed == null || YearMonth.from(parsed) != month) return

        val item = DayEntry(
            date, workday,
            leaf.toDoubleOrNull() ?: 0.0,
            shift,
            ot.toDoubleOrNull() ?: 0.0,
            holiday.toDoubleOrNull() ?: 0.0
        )

        val updated = entries.filterNot { it.date == date } + item
        save(prefs, month, updated)
        refresh()
        leaf = ""
        ot = ""
        holiday = ""
    }

    fun money(v: Double) =
        String.format(Locale.US, "%,.2f", v)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("MY SALARY", style = MaterialTheme.typography.headlineMedium)
            Text("บันทึกและคำนวณเงินเดือน")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    month = month.minusMonths(1)
                    refresh()
                }) { Text("เดือนก่อน") }

                Text("$month", modifier = Modifier.padding(top = 14.dp))

                Button(onClick = {
                    month = month.plusMonths(1)
                    refresh()
                }) { Text("เดือนถัดไป") }
            }
        }

        item {
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text("เงินรวมก่อนหัก")
                    Text(
                        "${money(total)} บาท",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }

        item {
            Text("บันทึกประจำวัน",
                style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("วันที่ YYYY-MM-DD") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = leaf,
                onValueChange = { leaf = it },
                label = { Text("ชั่วโมงใบเงิน") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row {
                Checkbox(workday, { workday = it })
                Text("มาทำงาน ได้สวัสดิการ 150 บาท")
            }

            Row {
                Checkbox(shift, { shift = it })
                Text("เข้ากะ ได้ 100 บาท")
            }

            OutlinedTextField(
                value = ot,
                onValueChange = { ot = it },
                label = { Text("OT 1.5 ชั่วโมง (75 บาท)") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = holiday,
                onValueChange = { holiday = it },
                label = { Text("OT วันหยุด ชั่วโมง (50 บาท)") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { saveDay() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("บันทึกข้อมูล")
            }
        }

        item {
            Text("สรุปเงินเดือน",
                style = MaterialTheme.typography.titleLarge)
        }

        item { Text("เงินเดือนพื้นฐาน: 12,000 บาท") }
        item { Text("สวัสดิการ: ${money(days * 150.0)} บาท") }
        item { Text("ค่าผลงาน: ${money(hours * 32.0)} บาท") }
        item { Text("ค่าความปลอดภัยและคุณภาพ: 1,600 บาท") }
        item { Text("ค่ากะ: ${money(shifts * 100.0)} บาท") }
        item { Text("OT 1.5: ${money(otHours * 75.0)} บาท") }
        item { Text("OT วันหยุด: ${money(holidayHours * 50.0)} บาท") }

        item {
            Text("ประวัติรายวัน",
                style = MaterialTheme.typography.titleLarge)
        }

        items(entries.sortedByDescending { it.date }) { e ->
            Card {
                Column(Modifier.padding(12.dp)) {
                    Text(e.date)
                    Text("ใบเงิน ${e.leaf} ชั่วโมง")
                    Text("OT 1.5: ${e.ot15} ชั่วโมง")
                    Text("OT วันหยุด: ${e.holiday} ชั่วโมง")
                    TextButton(onClick = {
                        date = e.date
                        leaf = e.leaf.toString()
                        ot = e.ot15.toString()
                        holiday = e.holiday.toString()
                        workday = e.workday
                        shift = e.shift
                    }) {
                        Text("แก้ไขข้อมูล")
                    }
                }
            }
        }
    }
}

fun load(
    prefs: android.content.SharedPreferences,
    month: YearMonth
): List<DayEntry> {
    val arr = runCatching {
        JSONArray(prefs.getString("month_$month", "[]"))
    }.getOrElse { JSONArray() }

    return (0 until arr.length()).mapNotNull {
        runCatching {
            val o = arr.getJSONObject(it)
            DayEntry(
                o.getString("date"),
                o.getBoolean("workday"),
                o.getDouble("leaf"),
                o.getBoolean("shift"),
                o.getDouble("ot15"),
                o.getDouble("holiday")
            )
        }.getOrNull()
    }
}

fun save(
    prefs: android.content.SharedPreferences,
    month: YearMonth,
    entries: List<DayEntry>
) {
    val arr = JSONArray()
    entries.forEach {
        arr.put(
            JSONObject()
                .put("date", it.date)
                .put("workday", it.workday)
                .put("leaf", it.leaf)
                .put("shift", it.shift)
                .put("ot15", it.ot15)
                .put("holiday", it.holiday)
        )
    }
    prefs.edit().putString("month_$month", arr.toString()).apply()
}
