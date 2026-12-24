package com.example.mysalary

import android.os.Bundle
import android.content.SharedPreferences
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DayEntry(
    val date: String,
    val workday: Boolean,
    val leaf: Double,
    val shift: Boolean,
    val ot15: Double,
    val holiday: Double
)

val Purple = Color(0xFF6750A4)
val LightPurple = Color(0xFFEADDFF)
val PageBackground = Color(0xFFF8F7FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(
            "salary", MODE_PRIVATE
        )

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Purple,
                    secondary = Purple,
                    background = PageBackground
                )
            ) {
                SalaryScreen(prefs)
            }
        }
    }
}

// รอบเงินเดือนตามวันที่
fun salaryMonth(date: LocalDate): YearMonth {
    val m = YearMonth.from(date)
    return if (date.dayOfMonth >= 21)
        m.plusMonths(1)
    else m
}

// วันเริ่มรอบ
fun startDate(month: YearMonth): LocalDate =
    month.minusMonths(1).atDay(21)

// วันสิ้นสุดรอบ
fun endDate(month: YearMonth): LocalDate =
    month.atDay(20)

fun money(v: Double): String =
    String.format(Locale.US, "%,.2f", v)

fun formatDate(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

@Composable
fun SalaryScreen(prefs: SharedPreferences) {

    var month by remember {
        mutableStateOf(salaryMonth(LocalDate.now()))
    }

    var entries by remember {
        mutableStateOf(load(prefs, month))
    }

    var date by remember {
        mutableStateOf(LocalDate.now().toString())
    }

    var leaf by remember { mutableStateOf("") }
    var ot by remember { mutableStateOf("") }
    var holiday by remember { mutableStateOf("") }
    var workday by remember { mutableStateOf(true) }
    var shift by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val days = entries.count { it.workday }
    val shifts = entries.count { it.shift }
    val hours = entries.sumOf { it.leaf }
    val otHours = entries.sumOf { it.ot15 }
    val holidayHours = entries.sumOf { it.holiday }

    val welfare = days * 150.0
    val performance = hours * 32.0
    val shiftPay = shifts * 100.0
    val otPay = otHours * 75.0
    val holidayPay = holidayHours * 50.0

    val total = 12000.0 + 1600.0 +
        welfare + performance + shiftPay +
        otPay + holidayPay

    fun changeMonth(newMonth: YearMonth) {
        month = newMonth
        entries = load(prefs, month)
        date = if (month == salaryMonth(LocalDate.now()))
            LocalDate.now().toString()
        else startDate(month).toString()
        leaf = ""
        ot = ""
        holiday = ""
        workday = true
        shift = false
        message = ""
    }

    fun saveDay() {
        val parsed = runCatching {
            LocalDate.parse(date.trim())
        }.getOrNull()

        if (parsed == null) {
            message = "กรุณากรอกวันที่ YYYY-MM-DD"
            return
        }

        if (salaryMonth(parsed) != month) {
            message = "วันที่ไม่อยู่ในรอบเงินเดือนนี้"
            return
        }

        val values = listOf(leaf, ot, holiday)

        if (values.any {
            it.isNotBlank() &&
                (it.toDoubleOrNull() == null ||
                !it.toDouble().isFinite() ||
                it.toDouble() < 0)
        }) {
            message = "กรุณากรอกจำนวนชั่วโมงให้ถูกต้อง"
            return
        }

        val item = DayEntry(
            date = parsed.toString(),
            workday = workday,
            leaf = leaf.toDoubleOrNull() ?: 0.0,
            shift = shift,
            ot15 = ot.toDoubleOrNull() ?: 0.0,
            holiday = holiday.toDoubleOrNull() ?: 0.0
        )

        val updated = entries.filterNot {
            it.date == item.date
        } + item

        save(prefs, month, updated)
        entries = load(prefs, month)

        leaf = ""
        ot = ""
        holiday = ""
        message = "บันทึกข้อมูลสำเร็จ"
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = PageBackground
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(
                top = 24.dp,
                bottom = 32.dp
            ),
            verticalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {

            item {
                Text(
                    "MY SALARY",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Purple
                )

                Text(
                    "ระบบบันทึกและคำนวณเงินเดือน",
                    color = Color.DarkGray
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        horizontalAlignment =
                            Alignment.CenterHorizontally
                    ) {
                        Text(
                            "รอบเงินเดือน $month",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Purple
                        )

                        Text(
                            "${formatDate(startDate(month))} - " +
                            formatDate(endDate(month)),
                            color = Color.DarkGray
                        )

                        Spacer(Modifier.height(12.dp))

                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    changeMonth(month.minusMonths(1))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("รอบก่อน")
                            }

                            OutlinedButton(
                                onClick = {
                                    changeMonth(month.plusMonths(1))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("รอบถัดไป")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Purple
                    )
                ) {
                    Column(
                        Modifier.padding(22.dp)
                    ) {
                        Text(
                            "เงินรวมก่อนหัก",
                            color = Color.White
                        )

                        Text(
                            "${money(total)} บาท",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "ทำงาน $days วัน  |  เข้ากะ $shifts วัน",
                            color = LightPurple
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "บันทึกประจำวัน",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Purple
                        )

                        OutlinedTextField(
                            value = date,
                            onValueChange = { date = it },
                            label = { Text("วันที่ YYYY-MM-DD") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        NumberField(
                            leaf,
                            { leaf = it },
                            "ชั่วโมงใบเงิน"
                        )

                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = workday,
                                onCheckedChange = { workday = it }
                            )
                            Text("มาทำงาน +150 บาท")
                        }

                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = shift,
                                onCheckedChange = { shift = it }
                            )
                            Text("เข้ากะ +100 บาท")
                        }

                        NumberField(
                            ot,
                            { ot = it },
                            "OT 1.5 ชั่วโมง (75 บาท)"
                        )

                        NumberField(
                            holiday,
                            { holiday = it },
                            "OT วันหยุด (50 บาท/ชม.)"
                        )

                        Button(
                            onClick = { saveDay() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("บันทึกข้อมูล")
                        }

                        if (message.isNotEmpty()) {
                            Text(message, color = Purple)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "สรุปเงินเดือน",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Purple
                        )

                        PayRow("เงินเดือนพื้นฐาน", 12000.0)
                        PayRow("สวัสดิการ", welfare)
                        PayRow("ค่าผลงาน", performance)
                        PayRow("ความปลอดภัยและคุณภาพ", 1600.0)
                        PayRow("ค่ากะ", shiftPay)
                        PayRow("OT 1.5", otPay)
                        PayRow("OT วันหยุด", holidayPay)

                        HorizontalDivider()

                        PayRow("รวมทั้งหมด", total)
                    }
                }
            }

            item {
                Text(
                    "ประวัติรายวัน",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Purple
                )

                if (entries.isEmpty()) {
                    Text("ยังไม่มีข้อมูลในรอบนี้")
                }
            }

            items(entries.sortedByDescending { it.date }) { e ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        Modifier.padding(16.dp)
                    ) {
                        Text(
                            formatDate(LocalDate.parse(e.date)),
                            fontWeight = FontWeight.Bold,
                            color = Purple
                        )

                        Text("ใบเงิน ${e.leaf} ชั่วโมง")
                        Text("OT 1.5 ${e.ot15} ชั่วโมง")
                        Text("OT วันหยุด ${e.holiday} ชั่วโมง")

                        Text(
                            "สวัสดิการ: " +
                            if (e.workday) "150 บาท" else "ไม่มี"
                        )

                        Text(
                            "ค่ากะ: " +
                            if (e.shift) "100 บาท" else "ไม่มี"
                        )

                        TextButton(
                            onClick = {
                                date = e.date
                                leaf = e.leaf.toString()
                                ot = e.ot15.toString()
                                holiday = e.holiday.toString()
                                workday = e.workday
                                shift = e.shift
                                message = "แก้ไขแล้วกดบันทึกข้อมูล"
                            }
                        ) {
                            Text("แก้ไขข้อมูล")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal
        ),
        singleLine = true
    )
}

@Composable
fun PayRow(label: String, amount: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Text(
            "${money(amount)} ฿",
            fontWeight = FontWeight.Medium,
            color = Purple
        )
    }
}

// อ่านข้อมูลเดิมจากแต่ละเดือน
fun readMonth(
    prefs: SharedPreferences,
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

// รวมข้อมูลสองเดือนตามรอบ 21-20
fun load(
    prefs: SharedPreferences,
    month: YearMonth
): List<DayEntry> {

    val all = readMonth(prefs, month.minusMonths(1)) +
        readMonth(prefs, month)

    return all.filter {
        runCatching {
            salaryMonth(LocalDate.parse(it.date)) == month
        }.getOrDefault(false)
    }.distinctBy { it.date }
}

// เก็บข้อมูลในรูปแบบเดิมเพื่อรักษาประวัติ
fun save(
    prefs: SharedPreferences,
    month: YearMonth,
    entries: List<DayEntry>
) {
    val months = listOf(month.minusMonths(1), month)
    val editor = prefs.edit()

    for (m in months) {
        val other = readMonth(prefs, m).filterNot {
            runCatching {
                salaryMonth(LocalDate.parse(it.date)) == month
            }.getOrDefault(false)
        }

        val current = entries.filter {
            runCatching {
                YearMonth.from(LocalDate.parse(it.date)) == m
            }.getOrDefault(false)
        }

        val arr = JSONArray()

        (other + current).forEach {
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

        editor.putString("month_$m", arr.toString())
    }

    editor.apply()
}
