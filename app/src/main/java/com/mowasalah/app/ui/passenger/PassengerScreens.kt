package com.mowasalah.app.ui.passenger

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mowasalah.app.domain.SessionStatus
import com.mowasalah.app.ui.AppCard
import com.mowasalah.app.ui.DEMO_WALLET
import com.mowasalah.app.ui.EmptyPane
import com.mowasalah.app.ui.LineChart
import com.mowasalah.app.ui.LoadingPane
import com.mowasalah.app.ui.MessageBanner
import com.mowasalah.app.ui.PrimaryButton
import com.mowasalah.app.ui.arabic
import com.mowasalah.app.ui.firstName
import com.mowasalah.app.ui.fullDate
import com.mowasalah.app.ui.money
import com.mowasalah.app.ui.mowasalahViewModel
import com.mowasalah.app.ui.theme.Blue
import com.mowasalah.app.ui.theme.BlueBright
import com.mowasalah.app.ui.theme.Green
import com.mowasalah.app.ui.theme.GreenSoft
import com.mowasalah.app.ui.theme.Ink
import com.mowasalah.app.ui.theme.Muted
import com.mowasalah.app.ui.theme.RedSoft

@Composable
fun PassengerHomeScreen(
    onScan: () -> Unit,
    onResume: (String) -> Unit,
    onNotifications: () -> Unit,
) {
    val vm = mowasalahViewModel { PassengerHomeViewModel(it) }
    val ui by vm.ui.collectAsState()
    if (ui.loading && ui.user == null) {
        LoadingPane()
        return
    }
    val user = ui.user
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable(onClick = onNotifications),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Notifications, contentDescription = "التنبيهات", tint = Ink)
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("مرحباً ${firstName(user?.name.orEmpty())} 👋", style = MaterialTheme.typography.titleLarge, color = Blue)
                Text("هيا نبدأ رحلتك اليوم", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(BlueBright, Blue))).padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("رصيدك التجريبي", color = Color.White.copy(alpha = 0.9f))
                Text(money(user?.walletBalance ?: 0.0), style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text("جنيه مصري", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(DEMO_WALLET, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = vm::recharge, enabled = !ui.busy) {
                    Text("شحن تجريبي ${money(ui.config.demoRechargeAmount)} ${ui.config.currencyLabel}", color = Color.White)
                }
            }
        }
        ui.openSeats.forEach { seat ->
            if (seat.status == SessionStatus.PENDING_PAYMENT) {
                AppCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("مقعد ${seat.seatNumber} بانتظار الدفع", style = MaterialTheme.typography.titleMedium, color = com.mowasalah.app.ui.theme.Red)
                        Text("كل مقعد أجرته منفصلة. يبقى أحمر حتى تدفع أو يلغي السائق الحجز.", style = MaterialTheme.typography.bodyMedium)
                        PrimaryButton("ادفع مقعد ${seat.seatNumber}", { onResume(seat.id) })
                    }
                }
            } else {
                AppCard {
                    Text(
                        "مقعد ${seat.seatNumber} مدفوع. يمكن مسح مقعد آخر ودفع أجرته أيضاً.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
        MessageBanner(ui.message, color = Green)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.horizontalGradient(listOf(Blue, BlueBright)))
                .clickable(onClick = onScan).padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("امسح QR Code", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("وادفع الأجرة فوراً", color = Color.White.copy(alpha = 0.85f))
                }
                Icon(Icons.Filled.QrCode, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppCard(Modifier.weight(1f)) {
                Column(Modifier.padding(16.dp)) {
                    Text("عدد الرحلات", color = Green, fontWeight = FontWeight.SemiBold)
                    Text("${ui.monthTrips}", style = MaterialTheme.typography.headlineMedium)
                    Text("رحلة هذا الشهر", style = MaterialTheme.typography.bodyMedium)
                }
            }
            AppCard(Modifier.weight(1f)) {
                Column(Modifier.padding(16.dp)) {
                    Text("أجرة الرحلة", color = Blue, fontWeight = FontWeight.SemiBold)
                    Text(money(ui.config.fareAmount), style = MaterialTheme.typography.headlineMedium)
                    Text("${ui.config.currencyLabel} ثابتة", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الإنفاق الأسبوعي", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("من رحلات الميكروباص المدفوعة", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                LineChart(ui.weekValues, ui.weekLabels)
            }
        }
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("مواصلات الميكروباص فقط", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text(
                    "كل رحلة جديدة على أي مقعد أجرته ${money(ui.config.fareAmount)} ${ui.config.currencyLabel}، سواء استخدم المقعد راكب سابق في الرحلة نفسها.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun HistoryScreen() {
    val vm = mowasalahViewModel { HistoryViewModel(it) }
    val sessions by vm.sessions.collectAsState()
    val config by vm.config.collectAsState()
    val paid = sessions.filter { it.status == SessionStatus.PAID || it.status == SessionStatus.EXITED }
    val total = paid.sumOf { it.fareAmount }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("سجل الرحلات", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStat("عدد الرحلات", paid.size.toString(), Modifier.weight(1f))
            MiniStat("إجمالي المدفوع", money(total), Modifier.weight(1f))
            MiniStat("الأجرة", money(config.fareAmount), Modifier.weight(1f))
        }
        if (sessions.isEmpty()) {
            EmptyPane("لا توجد رحلات", "بعد مسح مقعد والدفع ستظهر الرحلة هنا.")
        }
        sessions.forEach { session ->
            AppCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ميكروباص ${session.vehicleCode}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text(session.routeLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text(fullDate(session.paidAt ?: session.createdAt), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStat("المقعد", session.seatNumber.toString(), Modifier.weight(1f))
                        MiniStat("الأجرة", money(if (session.fareAmount > 0) session.fareAmount else config.fareAmount), Modifier.weight(1f))
                        MiniStat("الحالة", session.status.arabic(), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onNotifications: () -> Unit,
    onHelp: (String) -> Unit,
    biometricEnabled: Boolean,
    onBiometric: (Boolean) -> Unit,
) {
    val vm = mowasalahViewModel { ProfileViewModel(it) }
    val user by vm.user.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val message by vm.message.collectAsState()
    val busy by vm.busy.collectAsState()
    var editing by remember { mutableStateOf(false) }
    var explain by remember { mutableStateOf(false) }
    var name by remember(user?.name) { mutableStateOf(user?.name.orEmpty()) }
    var phone by remember(user?.phone) { mutableStateOf(user?.phone.orEmpty()) }
    var address by remember(user?.address) { mutableStateOf(user?.address.orEmpty()) }
    val paid = sessions.count { it.status == SessionStatus.PAID || it.status == SessionStatus.EXITED }
    val spent = sessions.filter { it.status == SessionStatus.PAID || it.status == SessionStatus.EXITED }.sumOf { it.fareAmount }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("الملف الشخصي", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(BlueBright, Blue))).padding(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(user?.name.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Text(user?.email.orEmpty(), color = Color.White.copy(alpha = 0.85f))
                    }
                    Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Text(firstName(user?.name.orEmpty()).take(1), color = Blue, style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Text("الرصيد التجريبي ${money(user?.walletBalance ?: 0.0)} ج.م", color = Color.White)
                Text(DEMO_WALLET, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        PrimaryButton("تسجيل الخروج", onLogout, color = com.mowasalah.app.ui.theme.Red)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniStat("الرحلات", paid.toString(), Modifier.weight(1f))
            MiniStat("الإنفاق", money(spent), Modifier.weight(1f))
        }
        MessageBanner(message, color = Green)
        AppCard {
            Column {
                InfoRow(Icons.Filled.Person, "الاسم", user?.name.orEmpty()) { editing = true }
                InfoRow(Icons.Filled.Phone, "الهاتف", user?.phone.orEmpty()) { editing = true }
                InfoRow(Icons.Filled.Email, "البريد", user?.email.orEmpty()) {}
                InfoRow(Icons.Filled.Place, "العنوان", user?.address.orEmpty().ifBlank { "أضف عنواناً" }) { editing = true }
            }
        }
        Text("طرق دفع تجريبية", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        AppCard { Text("فودافون كاش — للعرض فقط", modifier = Modifier.padding(16.dp), textAlign = TextAlign.End) }
        AppCard { Text("انستا باي — للعرض فقط", modifier = Modifier.padding(16.dp), textAlign = TextAlign.End) }
        Text(
            "إضافة طريقة دفع",
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).clickable { explain = true }.padding(16.dp),
            textAlign = TextAlign.Center,
            color = Muted,
        )
        AppCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("الإشعارات", modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Switch(checked = user?.notificationsEnabled != false, onCheckedChange = vm::setNotifications)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("القفل بالبصمة", modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Switch(checked = biometricEnabled, onCheckedChange = onBiometric)
                }
                InfoRow(Icons.Filled.Notifications, "التنبيهات", "أحداث رحلاتك") { onNotifications() }
            }
        }
        AppCard {
            Column {
                HelpRow("مركز المساعدة") { onHelp("center") }
                HelpRow("تواصل معنا") { onHelp("contact") }
                HelpRow("الشروط والأحكام") { onHelp("terms") }
                HelpRow("سياسة الخصوصية") { onHelp("privacy") }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("تعديل البيانات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(name, { name = it }, label = { Text("الاسم") })
                    androidx.compose.material3.OutlinedTextField(phone, { phone = it }, label = { Text("الهاتف") })
                    androidx.compose.material3.OutlinedTextField(address, { address = it }, label = { Text("العنوان") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.save(name, phone, address)
                    editing = false
                }, enabled = !busy) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("إلغاء") } },
        )
    }
    if (explain) {
        AlertDialog(
            onDismissRequest = { explain = false },
            title = { Text("دفع تجريبي") },
            text = { Text("لا تُضاف وسائل دفع حقيقية. الخصم يتم من المحفظة التجريبية داخل التطبيق فقط.") },
            confirmButton = { TextButton(onClick = { explain = false }) { Text("حسناً") } },
        )
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    val vm = mowasalahViewModel { HistoryViewModel(it) }
    val profile = mowasalahViewModel { ProfileViewModel(it) }
    val user by profile.user.collectAsState()
    val sessions by vm.sessions.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("رجوع", color = Blue) }
        Text("التنبيهات", style = MaterialTheme.typography.headlineMedium)
        if (user?.notificationsEnabled == false) {
            EmptyPane("الإشعارات متوقفة", "فعّلها من حسابك لعرض أحداث الرحلات.")
        } else if (sessions.isEmpty()) {
            EmptyPane("لا توجد تنبيهات", "ستظهر هنا عمليات الدفع وحالة المقعد.")
        } else {
            sessions.take(20).forEach { session ->
                AppCard {
                    Column(Modifier.padding(16.dp)) {
                        Text("مقعد ${session.seatNumber} — ${session.status.arabic()}", style = MaterialTheme.typography.titleMedium)
                        Text("ميكروباص ${session.vehicleCode} · ${session.routeLabel}", style = MaterialTheme.typography.bodyMedium)
                        Text(fullDate(session.createdAt), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun HelpScreen(page: String, onBack: () -> Unit) {
    val title = when (page) {
        "contact" -> "تواصل معنا"
        "terms" -> "الشروط والأحكام"
        "privacy" -> "سياسة الخصوصية"
        else -> "مركز المساعدة"
    }
    val body = when (page) {
        "contact" -> "هذه نسخة جامعية. للاستفسار راجع فريق مشروع مواصلة. لا يوجد تحويل مالي حقيقي."
        "terms" -> "الأجرة ثابتة لكل جلسة ركوب. المقعد لراكب واحد في كل مرة. إلغاء الحجز غير المدفوع من السائق. موافقة السائق تتم خارج التطبيق."
        "privacy" -> "يُحفظ الاسم والبريد والهاتف وحالة الرحلة في Firebase. المحفظة تجريبية ولا تمثل حساباً بنكياً."
        else -> "امسح رمز المقعد داخل الميكروباص، ثم ادفع 5 ج.م من المحفظة التجريبية. الرمادي متاح، والأحمر بانتظار الدفع، والأخضر مشغول بعد الدفع."
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("رجوع", color = Blue) }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(body, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun MiniStat(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(com.mowasalah.app.ui.theme.BlueSoft).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontWeight = FontWeight.Bold, color = Blue, textAlign = TextAlign.Center)
        Text(title, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Blue)
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun HelpRow(title: String, onClick: () -> Unit) {
    Text(
        title,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.bodyLarge,
    )
}
