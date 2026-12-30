package com.example.ui.screens.modules

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.BiometricHelper
import com.example.data.AppPreferencesState
import com.example.data.CalendarDisplayMode
import com.example.data.local.CustomCategoryEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar
import com.example.util.ReminderNotificationHelper

@Composable
fun ExportAndSecurityScreen(
  prefs: AppPreferencesState,
  customCategories: List<CustomCategoryEntity>,
  onToggleHideAmounts: (Boolean) -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onChangeFontScale: (Float) -> Unit,
  onChangeCalendar: (CalendarDisplayMode) -> Unit,
  onSetPin: (String) -> Unit,
  onAddCustomCategory: (name: String, txType: String) -> Unit,
  onDeleteCustomCategory: (String) -> Unit,
  onExportCsv: () -> Unit,
  onExportPdf: () -> Unit,
  onPrintReport: () -> Unit,
  onShareJsonBackup: () -> Unit,
  onRestoreJson: (String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  val bioAvailable = remember(context) { BiometricHelper.isAvailable(context) }

  var showPinDialog by remember { mutableStateOf(false) }
  var showAddCategoryDialog by remember { mutableStateOf(false) }

  val openBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
      }.getOrNull()?.let { json ->
        onRestoreJson(json)
      }
    }
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      ReminderNotificationHelper.showNotificationNow(
        context = context,
        id = 1001,
        title = "اعلان‌های حسابدار فعال شد",
        body = "یادآورهای چک، اقساط، بدهی و تراکنش‌های تکرارشونده به موقع نمایش داده می‌شوند.",
      )
    }
  }

  ModuleScaffold(
    title = "خروجی، پشتیبان و امنیت",
    subtitle = "CSV، PDF، چاپ، پشتیبان JSON، بیومتریک و دسته‌های سفارشی",
    onBack = onBack,
  ) {
    LazyColumn(
      contentPadding = PaddingValues(top = 8.dp, bottom = 110.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("گزارش‌گیری، چاپ و پشتیبان", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
            Button(
              onClick = onExportCsv,
              colors = ButtonDefaults.buttonColors(containerColor = tokens.incomeColor, contentColor = Color.White),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.TableChart, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("خروجی اکسل (CSV فارسی)")
            }
            Button(
              onClick = onExportPdf,
              colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("ساخت و اشتراک گزارش PDF")
            }
            Button(
              onClick = onPrintReport,
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9), contentColor = Color.White),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.Print, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("چاپ مستقیم گزارش (Print)")
            }
            Button(
              onClick = onShareJsonBackup,
              colors = ButtonDefaults.buttonColors(containerColor = tokens.secondaryAccent, contentColor = Color.White),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.Backup, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("تهیه فایل پشتیبان کامل (JSON)")
            }
            OutlinedButton(
              onClick = { openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.Restore, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("بازیابی از فایل پشتیبان")
            }
          }
        }
      }

      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("امنیت، حریم خصوصی و اعلان‌ها", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("مخفی کردن مبالغ", color = tokens.onGlassPrimary, fontWeight = FontWeight.SemiBold)
                Text("نمایش اعداد مالی به صورت ••••••", style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
              }
              Switch(checked = prefs.hideAmounts, onCheckedChange = onToggleHideAmounts)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = tokens.primaryAccent)
                  Spacer(Modifier.width(6.dp))
                  Text("قفل اثر انگشت / چهره", color = tokens.onGlassPrimary, fontWeight = FontWeight.SemiBold)
                }
                Text(
                  if (bioAvailable) "بازگشایی سریع و امن با سنسور بیومتریک دستگاه"
                  else "روی این دستگاه حسگر بیومتریک فعال یافت نشد",
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.onGlassSecondary,
                )
              }
              Switch(
                checked = prefs.biometricEnabled,
                onCheckedChange = onToggleBiometric,
                enabled = bioAvailable,
              )
            }
            Button(
              onClick = { showPinDialog = true },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (prefs.hasPinLock) tokens.expenseColor else tokens.primaryAccent,
                contentColor = Color.White,
              ),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.Lock, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(if (prefs.hasPinLock) "تغییر یا حذف رمز عبور ۴ رقمی" else "تنظیم رمز عبور ۴ رقمی ورود")
            }
            OutlinedButton(
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                  !ReminderNotificationHelper.hasNotificationPermission(context)
                ) {
                  notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  ReminderNotificationHelper.showNotificationNow(
                    context = context,
                    id = 1001,
                    title = "اعلان یادآور حسابدار",
                    body = "سیستم یادآور هوشمند حسابدار روی این دستگاه فعال است.",
                  )
                }
              },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("فعال‌سازی و تست اعلان یادآور")
            }
          }
        }
      }

      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("دسته‌بندی‌های سفارشی", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
              TextButton(onClick = { showAddCategoryDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.primaryAccent)
                Spacer(Modifier.width(4.dp))
                Text("افزودن دسته", color = tokens.primaryAccent, fontWeight = FontWeight.Bold)
              }
            }
            if (customCategories.isEmpty()) {
              Text("می‌توانید دسته‌بندی دلخواه برای درآمد یا هزینه بسازید.", style = MaterialTheme.typography.bodySmall, color = tokens.onGlassSecondary)
            } else {
              customCategories.forEach { cat ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(cat.name, color = tokens.onGlassPrimary, fontWeight = FontWeight.SemiBold)
                    Text(if (cat.txType == "INCOME") "درآمد" else "هزینه", style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
                  }
                  IconButton(onClick = { onDeleteCustomCategory(cat.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف دسته", tint = tokens.expenseColor)
                  }
                }
              }
            }
          }
        }
      }

      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("شخصی‌سازی ظاهر و تقویم", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
            Text("نوع تقویم", style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
            GlassChipRow(
              items = CalendarDisplayMode.entries.map { it.name to it.labelFa },
              selectedKey = prefs.calendarMode.name,
              onSelect = { name ->
                CalendarDisplayMode.entries.firstOrNull { it.name == name }?.let(onChangeCalendar)
              },
            )
            Text(
              "اندازه فونت: ${JalaliCalendar.toPersianDigits((prefs.fontScale * 100).toInt())}٪",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.onGlassSecondary,
            )
            Slider(
              value = prefs.fontScale,
              onValueChange = onChangeFontScale,
              valueRange = 0.85f..1.25f,
            )
          }
        }
      }

      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("حسابدار — نسخه جامع ماژولار", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
            Text("سازنده: مهدی رهنما", style = MaterialTheme.typography.titleSmall, color = tokens.primaryAccent, fontWeight = FontWeight.Bold)
            Text("همه ماژول‌ها، اسکن بارکد دوربین، قفل بیومتریک، چاپ و دستیار هوشمند آفلاین فعال است.", style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
          }
        }
      }
    }
  }

  if (showPinDialog) {
    var pinText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      containerColor = tokens.glassStrongFill,
      title = { Text("تنظیم رمز ۴ رقمی", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
      text = {
        GlassInputField(pinText, { pinText = it.take(4) }, "رمز ۴ رقمی (برای حذف خالی بگذارید)", isNumber = true)
      },
      confirmButton = {
        Button(
          onClick = {
            if (pinText.isEmpty() || pinText.length == 4) {
              onSetPin(pinText)
              showPinDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
        ) { Text("ذخیره") }
      },
      dismissButton = {
        TextButton(onClick = { showPinDialog = false }) { Text("انصراف", color = tokens.onGlassPrimary) }
      },
    )
  }

  if (showAddCategoryDialog) {
    var name by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf("EXPENSE") }
    AlertDialog(
      onDismissRequest = { showAddCategoryDialog = false },
      containerColor = tokens.glassStrongFill,
      title = { Text("ایجاد دسته‌بندی سفارشی", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassChipRow(listOf("EXPENSE" to "هزینه", "INCOME" to "درآمد"), txType, { txType = it })
          GlassInputField(name, { name = it }, "نام دسته‌بندی (مثلاً حیوان خانگی)")
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddCustomCategory(name, txType)
            showAddCategoryDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
        ) { Text("افزودن") }
      },
      dismissButton = {
        TextButton(onClick = { showAddCategoryDialog = false }) { Text("انصراف", color = tokens.onGlassPrimary) }
      },
    )
  }
}
