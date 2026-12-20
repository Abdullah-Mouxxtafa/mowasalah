package com.mowasalah.app.ui.passenger

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.mowasalah.app.domain.PaymentStatus
import com.mowasalah.app.domain.SessionStatus
import com.mowasalah.app.ui.AppCard
import com.mowasalah.app.ui.DEMO_WALLET
import com.mowasalah.app.ui.LoadingPane
import com.mowasalah.app.ui.MessageBanner
import com.mowasalah.app.ui.PrimaryButton
import com.mowasalah.app.ui.money
import com.mowasalah.app.ui.mowasalahViewModel
import com.mowasalah.app.ui.theme.Blue
import com.mowasalah.app.ui.theme.BlueSoft
import com.mowasalah.app.ui.theme.Green
import com.mowasalah.app.ui.theme.Ink
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ScanScreen(onPayment: (String) -> Unit) {
    val vm = mowasalahViewModel { ScanViewModel(it) }
    val config by vm.config.collectAsState()
    val message by vm.message.collectAsState()
    val busy by vm.busy.collectAsState()
    val generation by vm.generation.collectAsState()
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED,
        )
    }
    var started by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        asked = true
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("امسح رمز المقعد", style = MaterialTheme.typography.headlineMedium)
        Box(
            Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF101828)),
            contentAlignment = Alignment.Center,
        ) {
            if (started && granted) {
                key(generation) {
                    CameraPreview { raw -> vm.onCode(raw, onPayment) }
                }
            } else {
                Text("صور رمز المقعد داخل الإطار", color = Color.White.copy(alpha = 0.8f))
            }
        }
        PrimaryButton(
            if (granted) "ابدأ المسح" else "السماح بالكاميرا",
            {
                if (!granted) launcher.launch(Manifest.permission.CAMERA) else started = true
            },
            busy = busy,
        )
        if (asked && !granted) {
            PrimaryButton("فتح إعدادات التطبيق", {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            })
        }
        MessageBanner(message)
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تعليمات الاستخدام", color = Blue, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text("• امسح رمز المقعد المثبت داخل الميكروباص.", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                Text("• الأجرة ثابتة: ${money(config.fareAmount)} ${config.currencyLabel} لكل راكب.", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                Text("• أكمل الدفع من المحفظة التجريبية.", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                Text("• المقعد يبقى أحمر حتى يكتمل الدفع.", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CameraPreview(onCode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val callback = rememberUpdatedState(onCode)
    val handled = remember { AtomicBoolean(false) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { executor.shutdown() } }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                val provider = future.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                val scanner = BarcodeScanning.getClient()
                analysis.setAnalyzer(executor) { proxy ->
                    val media = proxy.image
                    if (media == null || handled.get()) {
                        proxy.close()
                        return@setAnalyzer
                    }
                    val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                    scanner.process(image)
                        .addOnSuccessListener { codes ->
                            val raw = codes.firstNotNullOfOrNull { it.rawValue }
                            if (!raw.isNullOrBlank() && handled.compareAndSet(false, true)) {
                                callback.value(raw)
                            }
                        }
                        .addOnFailureListener { Log.e("Mowasalah", "barcode", it) }
                        .addOnCompleteListener { proxy.close() }
                }
                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                } catch (error: Exception) {
                    Log.e("Mowasalah", "camera", error)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
    )
}

@Composable
fun PaymentScreen(sessionId: String, onHome: () -> Unit) {
    val vm = mowasalahViewModel(key = sessionId) { PaymentViewModel(it, sessionId) }
    val ui by vm.ui.collectAsState()
    if (ui.loading) {
        LoadingPane()
        return
    }
    val session = ui.session
    if (session == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("تعذر العثور على الحجز", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("العودة", onHome)
        }
        return
    }
    val paid = session.status == SessionStatus.PAID || ui.payment?.status == PaymentStatus.SUCCESS
    if (paid) {
        SuccessBody(ui, onHome)
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("تأكيد الدفع", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Blue).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("مقعدك", color = Color.White.copy(alpha = 0.85f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text("مقعد ${session.seatNumber}", color = Color.White, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text("ميكروباص ${session.vehicleCode} — ${session.routeLabel}", color = Color.White.copy(alpha = 0.9f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                }
                Icon(Icons.Filled.DirectionsBus, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp))
            }
        }
        AppCard {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الأجرة المطلوبة", color = Ink)
                Text("${money(ui.fare)} ${ui.currency}", style = MaterialTheme.typography.headlineLarge, color = Blue)
                Text("أجرة ثابتة لكل راكب", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text("رصيدك التجريبي ${money(ui.balance)} ${ui.currency}", color = Blue)
                Text(DEMO_WALLET, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
        }
        if (session.status == SessionStatus.CANCELLED) {
            MessageBanner("ألغى السائق هذا الحجز. المقعد أصبح متاحاً.")
        } else {
            MessageBanner(ui.message)
            PrimaryButton("تأكيد الدفع", vm::pay, busy = ui.busy, color = Green, enabled = session.status == SessionStatus.PENDING_PAYMENT)
            PrimaryButton("شحن تجريبي", vm::recharge, busy = ui.busy)
        }
    }
}

@Composable
private fun SuccessBody(ui: PaymentUi, onHome: () -> Unit) {
    val session = ui.session ?: return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Green, modifier = Modifier.size(84.dp))
        Text("تم الدفع بنجاح!", style = MaterialTheme.typography.headlineMedium)
        AppCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ReceiptRow("المركبة", "ميكروباص ${session.vehicleCode}")
                ReceiptRow("المقعد", session.seatNumber.toString())
                ReceiptRow("الخط", session.routeLabel)
                ReceiptRow("الأجرة المدفوعة", "${money(ui.fare)} ${ui.currency}")
                ReceiptRow("رصيدك الحالي", "${money(ui.balance)} ${ui.currency}")
                ReceiptRow("رقم العملية", ui.payment?.reference ?: session.paymentReference.orEmpty())
                Text(DEMO_WALLET, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        Text("المقعد أصبح أخضر ومشغولاً بك حتى يسجّل السائق نزولك.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        PrimaryButton("العودة للرئيسية", onHome)
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(value, color = Ink, style = MaterialTheme.typography.bodyLarge)
        Text(label, color = com.mowasalah.app.ui.theme.Muted)
    }
}

