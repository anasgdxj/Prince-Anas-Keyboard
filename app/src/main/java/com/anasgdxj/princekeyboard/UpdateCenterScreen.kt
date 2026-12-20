package com.anasgdxj.princekeyboard

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.update.PublishedRelease
import com.anasgdxj.princekeyboard.update.UpdateCenterRepository
import java.util.concurrent.Executors

private val UpdateNight = Color(0xFF0D1421)
private val UpdatePanel = Color(0xFF182538)
private val UpdateBorder = Color(0xFF35445A)
private val UpdateGold = Color(0xFFD6B36A)
private val UpdateIvory = Color(0xFFF5F0E6)
private val UpdateMuted = Color(0xFFAAB6C6)

@Composable
internal fun UpdateCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val installedVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "غير معروف"
        }.getOrDefault("غير متاح")
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    DisposableEffect(executor) {
        onDispose { executor.shutdownNow() }
    }

    var checking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("لم يتم التحقق من وجود إصدار أحدث في هذه الجلسة.") }
    var latestRelease by remember { mutableStateOf<PublishedRelease?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth()
            .background(UpdateNight)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) { Text("رجوع", color = UpdateGold) }
            Spacer(Modifier.weight(1f))
            Text("مركز التحديثات", color = UpdateIvory, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = UpdatePanel),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, UpdateBorder)
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text("PRINCE ANAS KEYBOARD", color = UpdateGold, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("الإصدار المثبّت: " + installedVersion, color = UpdateIvory,
                    fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp))
                Text("يقرأ مركز التحديثات بيانات آخر إصدار عام منشور في GitHub عبر HTTPS.",
                    color = UpdateMuted, fontSize = 12.sp, lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 7.dp))
            }
        }

        Button(
            enabled = !checking,
            onClick = {
                checking = true
                status = "جارٍ الاتصال بـ GitHub..."
                executor.execute {
                    val result = runCatching { UpdateCenterRepository().fetchLatestRelease() }
                    mainHandler.post {
                        checking = false
                        result.onSuccess { release ->
                            latestRelease = release
                            status = if (release == null) {
                                "لا يوجد إصدار عام منشور حالياً في مستودع GitHub."
                            } else {
                                val comparison = compareReleaseVersions(release.tagName, installedVersion)
                                when {
                                    comparison > 0 -> "يتوفر إصدار أحدث: " + release.tagName
                                    comparison == 0 -> "هذا هو الإصدار المنشور المطابق للإصدار المثبّت."
                                    else -> "آخر إصدار منشور أقدم من الإصدار المثبّت؛ لا تُجرِ خفضاً للإصدار."
                                }
                            }
                        }.onFailure { error ->
                            latestRelease = null
                            status = error.message ?: "تعذر فحص التحديثات."
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = UpdateGold,
                contentColor = UpdateNight
            )
        ) {
            if (checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = UpdateNight,
                    strokeWidth = 2.dp
                )
            } else {
                Text("التحقق من آخر إصدار", fontWeight = FontWeight.Bold)
            }
        }

        Text(status, color = UpdateMuted, fontSize = 12.sp, lineHeight = 18.sp)

        latestRelease?.let { release ->
            Card(
                colors = CardDefaults.cardColors(containerColor = UpdatePanel),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, UpdateBorder)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("آخر إصدار منشور", color = UpdateGold, fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(release.title, color = UpdateIvory, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                    Text(release.tagName, color = UpdateMuted, fontSize = 12.sp)
                    Text(
                        release.apkAssetName ?: "لم يُعثر على ملف APK ضمن أصول هذا الإصدار.",
                        color = UpdateMuted, fontSize = 11.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    release.apkAssetSize?.let { size ->
                        Text("حجم APK: " + String.format("%.2f MB", size / (1024.0 * 1024.0)),
                            color = UpdateMuted, fontSize = 11.sp)
                    }
                    if (release.summary.isNotBlank()) {
                        Text(release.summary, color = UpdateIvory, fontSize = 12.sp,
                            lineHeight = 18.sp, modifier = Modifier.padding(top = 10.dp))
                    }
                    release.apkAssetUrl?.let { apkUrl ->
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                                }.onFailure {
                                    Toast.makeText(context, "تعذر فتح رابط APK.", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = UpdateGold,
                                contentColor = UpdateNight
                            )
                        ) {
                            Text("تنزيل APK الرسمي")
                        }
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.pageUrl)))
                            }.onFailure {
                                Toast.makeText(context, "تعذر فتح صفحة الإصدار.", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF30435B),
                            contentColor = UpdateIvory
                        )
                    ) {
                        Text("فتح صفحة الإصدار")
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = UpdatePanel),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, UpdateBorder)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("قناة Telegram الرسمية", color = UpdateIvory, fontWeight = FontWeight.SemiBold)
                Text("PrinceAnasApp_Official", color = UpdateGold, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp))
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/PrinceAnasApp_Official"))
                            )
                        }.onFailure {
                            Toast.makeText(context, "تعذر فتح القناة.", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF30435B),
                        contentColor = UpdateIvory
                    )
                ) {
                    Text("فتح قناة التحديثات")
                }
            }
        }

        Text(
            "لا يثبت التطبيق ملفات APK تلقائياً. نزّل من صفحة الإصدار الرسمية فقط، ولا تحذف النسخة الحالية؛ Android سيتحقق من توافق توقيع APK قبل قبول التحديث.",
            color = UpdateMuted, fontSize = 11.sp, lineHeight = 17.sp
        )
    }
}

private fun compareReleaseVersions(remote: String, installed: String): Int {
    fun parts(value: String): List<Long> =
        Regex("[0-9]+").findAll(value.removePrefix("v").removePrefix("V"))
            .take(8)
            .mapNotNull { it.value.toLongOrNull() }
            .toList()

    val remoteParts = parts(remote)
    val installedParts = parts(installed)
    if (remoteParts.isEmpty() || installedParts.isEmpty()) return 0
    for (index in 0 until maxOf(remoteParts.size, installedParts.size)) {
        val left = remoteParts.getOrElse(index) { 0L }
        val right = installedParts.getOrElse(index) { 0L }
        if (left != right) return left.compareTo(right)
    }
    return 0
}
