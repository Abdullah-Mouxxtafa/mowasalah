package com.mowasalah.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mowasalah.app.R
import com.mowasalah.app.domain.UserRole
import com.mowasalah.app.ui.AppCard
import com.mowasalah.app.ui.MessageBanner
import com.mowasalah.app.ui.PrimaryButton
import com.mowasalah.app.ui.theme.AppSurface
import com.mowasalah.app.ui.theme.Blue
import com.mowasalah.app.ui.theme.BlueSoft
import com.mowasalah.app.ui.theme.Ink
import com.mowasalah.app.ui.theme.Muted

@Composable
fun SplashScreen() {
    Column(
        Modifier.fillMaxSize().background(Blue).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_mowasalah),
            contentDescription = "مواصلة",
            modifier = Modifier.size(220.dp),
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.height(40.dp))
        Text(
            "مواصلاتك أسهل،\nومن غير كاش",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun LoginScreen(vm: AuthViewModel, onSignUp: () -> Unit, onForgot: () -> Unit) {
    val busy by vm.busy.collectAsState()
    val message by vm.message.collectAsState()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    AuthColumn {
        Text("تسجيل الدخول", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("ادخل إلى حسابك في مواصلة", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        AuthField(email, { email = it }, "البريد الإلكتروني", KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        AuthField(password, { password = it }, "كلمة المرور", KeyboardType.Password, password = true)
        TextButton(onClick = onForgot, modifier = Modifier.align(Alignment.Start)) {
            Text("نسيت كلمة المرور؟", color = Blue)
        }
        MessageBanner(message)
        Spacer(Modifier.height(12.dp))
        PrimaryButton("دخول", {
            vm.signIn(email, password)
        }, enabled = email.contains("@") && password.length >= 6, busy = busy)
        TextButton(onClick = onSignUp) { Text("إنشاء حساب جديد", color = Blue) }
    }
}

@Composable
fun SignUpScreen(vm: AuthViewModel, onLogin: () -> Unit) {
    val busy by vm.busy.collectAsState()
    val message by vm.message.collectAsState()
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(UserRole.PASSENGER.wire) }
    var code by rememberSaveable { mutableStateOf("") }
    var plate by rememberSaveable { mutableStateOf("") }
    var route by rememberSaveable { mutableStateOf("") }
    val selected = if (role == UserRole.DRIVER.wire) UserRole.DRIVER else UserRole.PASSENGER
    val driverReady = selected == UserRole.PASSENGER || (code.isNotBlank() && plate.isNotBlank() && route.isNotBlank())
    AuthColumn {
        Text("إنشاء حساب", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        AuthField(name, { name = it }, "الاسم")
        Spacer(Modifier.height(12.dp))
        AuthField(phone, { phone = it }, "رقم الهاتف", KeyboardType.Phone)
        Spacer(Modifier.height(12.dp))
        AuthField(email, { email = it }, "البريد الإلكتروني", KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        AuthField(password, { password = it }, "كلمة المرور", KeyboardType.Password, password = true)
        Spacer(Modifier.height(16.dp))
        Text("نوع الحساب", style = MaterialTheme.typography.bodyLarge, color = Ink)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoleChip("راكب", selected == UserRole.PASSENGER) { role = UserRole.PASSENGER.wire }
            RoleChip("سائق", selected == UserRole.DRIVER) { role = UserRole.DRIVER.wire }
        }
        if (selected == UserRole.DRIVER) {
            Spacer(Modifier.height(16.dp))
            Text("بيانات الميكروباص. الأجرة ثابتة ولا يغيرها السائق.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            AuthField(code, { code = it }, "رقم الميكروباص")
            Spacer(Modifier.height(12.dp))
            AuthField(plate, { plate = it }, "رقم اللوحة")
            Spacer(Modifier.height(12.dp))
            AuthField(route, { route = it }, "الخط")
            Spacer(Modifier.height(8.dp))
            Text("لن يبدأ السائق الرحلات إلا بعد موافقة المسؤول من لوحة Firebase.", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        MessageBanner(message)
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            "إنشاء الحساب",
            {
                vm.signUp(
                    name = name,
                    email = email,
                    phone = phone,
                    password = password,
                    role = selected,
                    vehicleCode = code,
                    plate = plate,
                    routeLabel = route,
                )
            },
            enabled = name.isNotBlank() && phone.length >= 8 && email.contains("@") && password.length >= 6 && driverReady,
            busy = busy,
        )
        TextButton(onClick = onLogin) { Text("لديك حساب؟ تسجيل الدخول", color = Blue) }
    }
}

@Composable
fun ForgotScreen(vm: AuthViewModel, onBack: () -> Unit) {
    val busy by vm.busy.collectAsState()
    val message by vm.message.collectAsState()
    var email by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(false) }
    AuthColumn {
        Text("استعادة كلمة المرور", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("سنرسل رابط إعادة التعيين إلى بريدك.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        AuthField(email, { email = it }, "البريد الإلكتروني", KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        if (sent) {
            MessageBanner("تم إرسال الرسالة إذا كان الحساب موجوداً.", color = com.mowasalah.app.ui.theme.Green)
        } else {
            MessageBanner(message)
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton("إرسال الرابط", {
            vm.sendReset(email) { sent = true }
        }, enabled = email.contains("@"), busy = busy)
        TextButton(onClick = onBack) { Text("العودة لتسجيل الدخول", color = Blue) }
    }
}

@Composable
fun DriverGateScreen(title: String, body: String, onLogout: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppSurface).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppCard {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(body, style = MaterialTheme.typography.bodyLarge, color = Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                PrimaryButton("تسجيل الخروج", onLogout)
            }
        }
    }
}

@Composable
fun SetupScreen() {
    Column(
        Modifier.fillMaxSize().background(AppSurface).verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("يلزم إعداد Firebase", style = MaterialTheme.typography.headlineMedium)
        Text(
            "التطبيق جاهز للعمل مع Firebase، وملف الإعداد غير موجود بعد. لن يتم تنفيذ أي عملية وهمية بنجاح.",
            style = MaterialTheme.typography.bodyLarge,
            color = Muted,
        )
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. أنشئ مشروعاً في Firebase وفعّل Authentication بالبريد وكلمة المرور، وCloud Firestore.")
                Text("2. أضف تطبيق أندرويد بالمعرّف com.mowasalah.app.")
                Text("3. نزّل google-services.json وضعه داخل مجلد app ثم أعد بناء التطبيق.")
                Text("4. انشر ملف firestore.rules من جذر المشروع.")
                Text("5. موافقة السائق تتم من لوحة Firestore بتغيير approvalStatus إلى approved. التطبيق لا يوافق على السائق بنفسه.")
                Text("6. يمكن إنشاء settings/app بالقيم fareAmount و initialDemoBalance و demoRechargeAmount. إذا غاب المستند تُستخدم الأجرة المعتمدة 5 ج.م.")
            }
        }
    }
}

@Composable
private fun AuthColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppSurface).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
    )
}

@Composable
private fun RoleChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        modifier = Modifier
            .background(if (selected) Blue else BlueSoft, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        color = if (selected) Color.White else Ink,
    )
}
