package com.mowasalah.app.ui.driver

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.SeatState
import com.mowasalah.app.domain.SeatStatus
import com.mowasalah.app.domain.TripStatus
import com.mowasalah.app.domain.Vehicle
import com.mowasalah.app.ui.AppCard
import com.mowasalah.app.ui.BarChart
import com.mowasalah.app.ui.EmptyPane
import com.mowasalah.app.ui.LoadingPane
import com.mowasalah.app.ui.MessageBanner
import com.mowasalah.app.ui.PrimaryButton
import com.mowasalah.app.ui.ReportPeriod
import com.mowasalah.app.ui.clock
import com.mowasalah.app.ui.firstName
import com.mowasalah.app.ui.fullDate
import com.mowasalah.app.ui.money
import com.mowasalah.app.ui.mowasalahViewModel
import com.mowasalah.app.ui.startMillis
import com.mowasalah.app.ui.theme.Blue
import com.mowasalah.app.ui.theme.BlueBright
import com.mowasalah.app.ui.theme.BlueSoft
import com.mowasalah.app.ui.theme.Green
import com.mowasalah.app.ui.theme.GreenSoft
import com.mowasalah.app.ui.theme.Ink
import com.mowasalah.app.ui.theme.Muted
import com.mowasalah.app.ui.theme.Red
import com.mowasalah.app.ui.theme.RedSoft
import com.mowasalah.app.ui.theme.SeatGray

@Composable
fun DriverHomeScreen(onSeats: () -> Unit, onSummary: (String) -> Unit, onNotifications: () -> Unit) {
    val vm = mowasalahViewModel { DriverHomeViewModel(it) }
    val ui by vm.ui.collectAsState()
    var confirmEnd by remember { mutableStateOf(false) }
    if (ui.loading) {
        LoadingPane()
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable(onClick = onNotifications), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Notifications, contentDescription = "التنبيهات", tint = Ink)
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("مرحباً كابتن ${firstName(ui.user?.name.orEmpty())} 👋", style = MaterialTheme.typography.titleLarge, color = Blue)
                Text("هيا نبدأ رحلتك اليوم", style = MaterialTheme.typography.bodyMedium)
            }
        }
        MessageBanner(ui.message)
        val trip = ui.trip
        if (trip == null || !trip.isActive()) {
            StartTripCard(
                ui.vehicles,
                ui.config.fareAmount,
                ui.config.currencyLabel,
                ui.busy,
                onStart = { id -> vm.start(id) {} },
                onRegister = vm::register,
            )
        } else {
            val stats = trip.liveStats()
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(BlueBright, Blue))).padding(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("ميكروباص ${trip.vehicleCode} — ${trip.routeLabel}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text("رقم المركبة: ${trip.plate}", color = Color.White.copy(alpha = 0.9f))
                        }
                        Icon(Icons.Filled.DirectionsBus, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimeChip("بداية الرحلة", clock(trip.startedAt), Modifier.weight(1f))
                        TimeChip("الوقت الحالي", clock(System.currentTimeMillis()), Modifier.weight(1f))
                    }
                }
            }
            AppCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("نسبة الإشغال والدفع", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text("${(stats.occupancy * 100).toInt()}%", color = Blue, style = MaterialTheme.typography.titleLarge)
                    LinearProgressIndicator(progress = { stats.occupancy }, modifier = Modifier.fillMaxWidth(), color = Blue)
                    Text("${stats.paid + stats.unpaid} من ${stats.total} مقعد", style = MaterialTheme.typography.bodyMedium)
                    Text("${(stats.paymentRate * 100).toInt()}%", color = Green, style = MaterialTheme.typography.titleLarge)
                    LinearProgressIndicator(progress = { stats.paymentRate }, modifier = Modifier.fillMaxWidth(), color = Green)
                    Text("${stats.paid} دفعوا من ${stats.paid + stats.unpaid} راكب", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CountBox("${stats.paid}", "دفعوا", GreenSoft, Green, Modifier.weight(1f))
                        CountBox("${stats.unpaid}", "مادفعوش", RedSoft, Red, Modifier.weight(1f))
                        CountBox("${stats.available}", "فاضي", SeatGray, Muted, Modifier.weight(1f))
                    }
                }
            }
            PrimaryButton("عرض خريطة المقاعد", onSeats)
            PrimaryButton("إنهاء الرحلة", { confirmEnd = true }, color = Red, busy = ui.busy)
        }
    }
    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text("إنهاء الرحلة؟") },
            text = { Text("سيُسجل نزول من دفع، ويُلغى كل حجز لم يُدفع. المقاعد تعود للرمادي.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmEnd = false
                    vm.end(onSummary)
                }) { Text("إنهاء") }
            },
            dismissButton = { TextButton(onClick = { confirmEnd = false }) { Text("تراجع") } },
        )
    }
}

@Composable
private fun StartTripCard(
    vehicles: List<Vehicle>,
    fare: Double,
    currency: String,
    busy: Boolean,
    onStart: (String) -> Unit,
    onRegister: (String, String, String) -> Unit,
) {
    var selected by remember(vehicles) { mutableStateOf(vehicles.firstOrNull()?.id) }
    var adding by remember { mutableStateOf(vehicles.isEmpty()) }
    var code by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var route by remember { mutableStateOf("") }
    AppCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ابدأ رحلة", style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            Text("اختر الميكروباص المسجّل. الأجرة ${money(fare)} $currency ولا يمكن تغييرها.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            vehicles.forEach { vehicle ->
                val chosen = selected == vehicle.id
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (chosen) BlueSoft else SeatGray).clickable { selected = vehicle.id }.padding(12.dp),
                ) {
                    Text("ميكروباص ${vehicle.code} — ${vehicle.plate}", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text(vehicle.routeLabel, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                }
            }
            if (adding) {
                OutlinedTextField(code, { code = it }, label = { Text("رقم الميكروباص") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(plate, { plate = it }, label = { Text("رقم اللوحة") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(route, { route = it }, label = { Text("الخط") }, modifier = Modifier.fillMaxWidth())
                PrimaryButton("تسجيل الميكروباص", {
                    onRegister(code, plate, route)
                    adding = false
                }, enabled = code.isNotBlank() && plate.isNotBlank() && route.isNotBlank(), busy = busy)
            } else {
                TextButton(onClick = { adding = true }) { Text("تسجيل ميكروباص آخر", color = Blue) }
            }
            PrimaryButton("بدء الرحلة", { selected?.let(onStart) }, enabled = selected != null, busy = busy)
        }
    }
}

@Composable
fun SeatMapScreen(onQr: () -> Unit) {
    val vm = mowasalahViewModel { SeatMapViewModel(it) }
    val trip by vm.trip.collectAsState()
    val message by vm.message.collectAsState()
    val busy by vm.busy.collectAsState()
    var selected by remember { mutableStateOf<SeatState?>(null) }
    var showUnpaid by remember { mutableStateOf(false) }
    val current = trip
    if (current == null || current.status != TripStatus.ACTIVE) {
        EmptyPane("لا توجد رحلة نشطة", "ابدأ الرحلة من الرئيسية ثم عد إلى المقاعد.")
        return
    }
    val stats = current.liveStats()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onQr) { Icon(Icons.Filled.Print, contentDescription = "طباعة الرموز", tint = Blue) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("خريطة المقاعد", style = MaterialTheme.typography.titleLarge)
                Text("أتوبيس ${current.vehicleCode} - ${current.plate}", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Legend("متاح", SeatGray)
            Legend("لم يدفع", Red)
            Legend("دفع", Green)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            AppCard {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeatRow {
                        DriverSeatMark(Modifier.weight(1f))
                        Microbus.frontSeats.forEach { number ->
                            SeatTile(current.seats.first { it.number == number }, Modifier.weight(1f)) { selected = it }
                        }
                    }
                    Microbus.rearRows.forEach { row ->
                        SeatRow {
                            row.forEach { number ->
                                SeatTile(current.seats.first { it.number == number }, Modifier.weight(1f)) { selected = it }
                            }
                        }
                    }
                }
            }
        }
        if (stats.unpaid > 0) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(RedSoft).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("تنبيه: ركاب لم يدفعوا", color = Red, fontWeight = FontWeight.Bold)
                Text("يوجد ${stats.unpaid} ركاب لم يكملوا الدفع", color = Red)
                Spacer(Modifier.height(8.dp))
                PrimaryButton("عرض التفاصيل", { showUnpaid = true }, color = Red)
            }
        }
        MessageBanner(message)
    }
    val seat = selected
    if (seat != null) {
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("مقعد ${seat.number}") },
            text = {
                Text(
                    when (seat.status) {
                        SeatStatus.AVAILABLE -> "المقعد متاح. ينتظر مسح الراكب للرمز."
                        SeatStatus.PENDING_PAYMENT -> "${seat.passengerName.orEmpty()} مسح الرمز ولم يدفع. يمكنك إلغاء الحجز فيعود المقعد رمادياً."
                        SeatStatus.OCCUPIED -> "${seat.passengerName.orEmpty()} دفع ويشغل المقعد. سجّل النزول عندما يترجّل."
                    },
                )
            },
            confirmButton = {
                when (seat.status) {
                    SeatStatus.PENDING_PAYMENT -> TextButton(onClick = {
                        seat.sessionId?.let(vm::cancel)
                        selected = null
                    }, enabled = !busy) { Text("إلغاء الحجز غير المدفوع") }
                    SeatStatus.OCCUPIED -> TextButton(onClick = {
                        seat.sessionId?.let(vm::exit)
                        selected = null
                    }, enabled = !busy) { Text("تسجيل النزول") }
                    SeatStatus.AVAILABLE -> TextButton(onClick = { selected = null }) { Text("حسناً") }
                }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("إغلاق") } },
        )
    }
    if (showUnpaid) {
        val unpaid = current.seats.filter { it.status == SeatStatus.PENDING_PAYMENT }
        AlertDialog(
            onDismissRequest = { showUnpaid = false },
            title = { Text("لم يدفعوا") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    unpaid.forEach { item ->
                        Text("مقعد ${item.number}: ${item.passengerName.orEmpty()}")
                        TextButton(onClick = { item.sessionId?.let(vm::cancel) }, enabled = !busy) {
                            Text("إلغاء حجز مقعد ${item.number}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showUnpaid = false }) { Text("إغلاق") } },
        )
    }
}

@Composable
private fun SeatRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun DriverSeatMark(modifier: Modifier = Modifier) {
    Column(
        modifier.height(68.dp).clip(RoundedCornerShape(16.dp)).background(BlueSoft),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Person, contentDescription = "مكان السائق", tint = Blue)
        Text("السائق", color = Blue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SeatTile(seat: SeatState, modifier: Modifier = Modifier, onClick: (SeatState) -> Unit) {
    val color = when (seat.status) {
        SeatStatus.AVAILABLE -> SeatGray
        SeatStatus.PENDING_PAYMENT -> Red
        SeatStatus.OCCUPIED -> Green
    }
    val icon = when (seat.status) {
        SeatStatus.AVAILABLE -> null
        SeatStatus.PENDING_PAYMENT -> Icons.Filled.Close
        SeatStatus.OCCUPIED -> Icons.Filled.Check
    }
    Column(
        modifier.height(68.dp).clip(RoundedCornerShape(16.dp)).background(color).clickable { onClick(seat) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = Color.White)
        Text(
            seat.number.toString(),
            color = if (seat.status == SeatStatus.AVAILABLE) Muted else Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun Legend(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun QrBoardScreen(onBack: () -> Unit) {
    val vm = mowasalahViewModel { QrBoardViewModel(it) }
    val vehicles by vm.vehicles.collectAsState()
    val codes by vm.codes.collectAsState()
    val selected by vm.selected.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(vehicles) {
        if (selected == null) vehicles.firstOrNull()?.id?.let(vm::select)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("رجوع", color = Blue) }
        Text("رموز المقاعد للطباعة", style = MaterialTheme.typography.headlineMedium)
        Text("كل رمز مثبت على مقعده. الرمز يخص المقعد لا الراكب.", style = MaterialTheme.typography.bodyMedium)
        vehicles.forEach { vehicle ->
            Text(
                "ميكروباص ${vehicle.code}",
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (selected == vehicle.id) BlueSoft else Color.White).clickable { vm.select(vehicle.id) }.padding(12.dp),
                textAlign = TextAlign.End,
            )
        }
        val vehicle = vehicles.firstOrNull { it.id == selected }
        if (vehicle != null && codes.size == Microbus.SEAT_COUNT) {
            Text(
                "ملف PDF ثابت لهذا الميكروباص. الرموز لا تتغير، وتحت كل رمز رقم الكرسي.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton("طباعة ملف PDF", {
                val activity = context as android.app.Activity
                val file = com.mowasalah.app.data.writeSeatQrPdf(activity, vehicle, codes)
                com.mowasalah.app.data.printSeatQrPdf(activity, file)
            })
            TextButton(onClick = {
                val activity = context as android.app.Activity
                val file = com.mowasalah.app.data.writeSeatQrPdf(activity, vehicle, codes)
                com.mowasalah.app.data.shareSeatQrPdf(activity, file)
            }) { Text("مشاركة ملف PDF", color = Blue) }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeatRow {
                        DriverSeatMark(Modifier.weight(1f))
                        Microbus.frontSeats.forEach { number ->
                            QrTile(codes.first { it.number == number }, Modifier.weight(1f))
                        }
                    }
                    Microbus.rearRows.forEach { row ->
                        SeatRow {
                            row.forEach { number ->
                                QrTile(codes.first { it.number == number }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrTile(item: QrSeat, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            item.bitmap.asImageBitmap(),
            contentDescription = "رمز مقعد ${item.number}",
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.Fit,
        )
        Text(item.number.toString(), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DriverAlertsScreen(onBack: () -> Unit) {
    val vm = mowasalahViewModel { SeatMapViewModel(it) }
    val trip by vm.trip.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("رجوع", color = Blue) }
        Text("تنبيهات الرحلة", style = MaterialTheme.typography.headlineMedium)
        val seats = trip?.seats?.filter { it.status != SeatStatus.AVAILABLE }.orEmpty()
        if (trip == null || seats.isEmpty()) {
            EmptyPane("لا توجد تنبيهات", "ستظهر هنا المقاعد التي مُسحت أو دُفعت أثناء الرحلة النشطة.")
        } else {
            seats.forEach { seat ->
                AppCard {
                    Text(
                        "مقعد ${seat.number} — ${seat.passengerName.orEmpty()} — ${if (seat.status == SeatStatus.OCCUPIED) "دفع" else "لم يدفع"}",
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ReportsScreen() {
    val vm = mowasalahViewModel { ReportsViewModel(it) }
    val ui by vm.ui.collectAsState()
    var period by remember { mutableStateOf(ReportPeriod.TODAY) }
    val start = period.startMillis()
    val payments = ui.payments.successful().filter { it.createdAt >= start }
    val trips = ui.trips.filter { it.startedAt >= start }
    val revenue = payments.sumOf { it.amount }
    val occupancy = trips.map { trip ->
        if (trip.status == TripStatus.ENDED && trip.paidCount + trip.cancelledCount > 0) {
            trip.paidCount.toFloat() / Microbus.SEAT_COUNT
        } else if (trip.isActive()) {
            trip.liveStats().occupancy
        } else {
            0f
        }
    }.let { values -> if (values.isEmpty()) 0f else values.average().toFloat() }
    val routes = payments.groupBy { it.routeLabel.ifBlank { "بدون خط" } }
        .map { (route, rows) -> route to rows.sumOf { it.amount } }
        .sortedByDescending { it.second }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("التقارير والإحصائيات", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text("من الرحلات والمدفوعات الفعلية", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportPeriod.entries.forEach { item ->
                Text(
                    item.label,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (period == item) Blue else Color.White).clickable { period = item }.padding(vertical = 10.dp),
                    color = if (period == item) Color.White else Ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportTile("إجمالي الركاب", payments.size.toString(), Blue, Modifier.weight(1f))
            ReportTile("الإيراد", money(revenue), Green, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportTile("الإشغال", "${(occupancy * 100).toInt()}%", BlueBright, Modifier.weight(1f))
            ReportTile("الرحلات", trips.size.toString(), Color(0xFF7C3AED), Modifier.weight(1f))
        }
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("المدفوعات", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                if (payments.isEmpty()) {
                    EmptyPane("لا توجد مدفوعات", "ستظهر هنا بعد أول عملية دفع ناجحة في هذه الفترة.")
                } else {
                    val buckets = payments.groupBy { fullDate(it.createdAt).substringBefore("،") }
                        .entries.take(7)
                    BarChart(
                        buckets.map { it.value.sumOf { row -> row.amount }.toFloat() }.ifEmpty { listOf(0f) },
                        buckets.map { it.key }.ifEmpty { listOf("—") },
                    )
                }
            }
        }
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الخطوط", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                if (routes.isEmpty()) Text("لا توجد خطوط في هذه الفترة.", style = MaterialTheme.typography.bodyMedium)
                routes.forEach { (route, amount) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${money(amount)} ${ui.currency}", color = Blue, fontWeight = FontWeight.Bold)
                        Text(route)
                    }
                }
            }
        }
    }
}

@Composable
fun TripSummaryScreen(tripId: String, onDone: () -> Unit) {
    val vm = mowasalahViewModel(key = tripId) { SummaryViewModel(it, tripId) }
    val trip by vm.trip.collectAsState()
    val config by vm.config.collectAsState()
    val item = trip
    if (item == null) {
        LoadingPane()
        return
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ملخص الرحلة", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ميكروباص ${item.vehicleCode} — ${item.routeLabel}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("من ${clock(item.startedAt)} إلى ${clock(item.endedAt ?: 0L)}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("ركاب دفعوا: ${item.paidCount}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("حجوزات أُلغيت: ${item.cancelledCount}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("الإيراد: ${money(item.revenue)} ${config.currencyLabel}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("الأجرة الثابتة: ${money(item.fareAmount)} ${config.currencyLabel}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("هذه أرقام الرحلة المحفوظة، والمحفظة تجريبية.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            }
        }
        PrimaryButton("تم", onDone)
    }
}

@Composable
fun DriverProfileScreen(
    onLogout: () -> Unit,
    onHelp: (String) -> Unit,
    biometricEnabled: Boolean,
    onBiometric: (Boolean) -> Unit,
) {
    val home = mowasalahViewModel { DriverHomeViewModel(it) }
    val reports = mowasalahViewModel { ReportsViewModel(it) }
    val ui by home.ui.collectAsState()
    val report by reports.ui.collectAsState()
    val earned = report.payments.successful().sumOf { it.amount }
    var editing by remember { mutableStateOf<Vehicle?>(null) }
    var code by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var route by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("الإعدادات", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Blue).padding(20.dp)) {
            Column {
                Text("الكابتن ${ui.user?.name.orEmpty()}", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text("مجمل الإيرادات ${money(earned)} ج.م", color = Color.White)
                Text("محفظة الركاب تجريبية، وهذا مجموع المدفوعات المسجّلة.", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        PrimaryButton("تسجيل الخروج", onLogout, color = Red)
        Text("معلومات المركبة", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        ui.vehicles.forEach { vehicle ->
            AppCard {
                Column(Modifier.padding(16.dp).clickable {
                    editing = vehicle
                    code = vehicle.code
                    plate = vehicle.plate
                    route = vehicle.routeLabel
                }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("أتوبيس ${vehicle.code}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontWeight = FontWeight.Bold)
                    Text(vehicle.plate, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text(vehicle.routeLabel, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text("اضغط للتعديل. الأجرة لا تُعدَّل من هنا.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                }
            }
        }
        AppCard {
            Column(Modifier.padding(16.dp)) {
                Text("الهاتف ${ui.user?.phone.orEmpty()}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text(ui.user?.email.orEmpty(), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("الحالة: موافق عليه", color = Green, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Switch(checked = biometricEnabled, onCheckedChange = onBiometric)
            Text("القفل بالبصمة", modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
        Text("مركز المساعدة", modifier = Modifier.fillMaxWidth().clickable { onHelp("center") }.padding(8.dp), textAlign = TextAlign.End)
        Text("تواصل معنا", modifier = Modifier.fillMaxWidth().clickable { onHelp("contact") }.padding(8.dp), textAlign = TextAlign.End)
        Text("الشروط والأحكام", modifier = Modifier.fillMaxWidth().clickable { onHelp("terms") }.padding(8.dp), textAlign = TextAlign.End)
        Text("سياسة الخصوصية", modifier = Modifier.fillMaxWidth().clickable { onHelp("privacy") }.padding(8.dp), textAlign = TextAlign.End)
    }
    val vehicle = editing
    if (vehicle != null) {
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("تعديل المركبة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("الرقم") })
                    OutlinedTextField(plate, { plate = it }, label = { Text("اللوحة") })
                    OutlinedTextField(route, { route = it }, label = { Text("الخط") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    home.updateVehicle(vehicle, code, plate, route)
                    editing = null
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun TimeChip(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.15f)).padding(10.dp)) {
        Text(label, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CountBox(value: String, label: String, background: Color, content: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(background).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = content, style = MaterialTheme.typography.titleLarge)
        Text(label, color = content, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReportTile(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(color).padding(16.dp)) {
        Text(label, color = Color.White.copy(alpha = 0.9f))
        Text(value, color = Color.White, style = MaterialTheme.typography.headlineMedium)
    }
}
