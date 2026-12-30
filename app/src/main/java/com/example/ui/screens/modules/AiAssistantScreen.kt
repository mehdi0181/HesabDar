package com.example.ui.screens.modules

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.OfflineAccountingEngine
import com.example.ai.OfflineFinancialSnapshot
import com.example.ai.ParsedTransactionDraft
import com.example.data.model.TransactionType
import com.example.ui.AiChatMessage
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

private data class AnalysisShortcut(
  val title: String,
  val subtitle: String,
  val prompt: String,
  val icon: ImageVector,
)

@Composable
fun AiAssistantScreen(
  messages: List<AiChatMessage>,
  isBusy: Boolean,
  errorMessage: String?,
  parsedDraft: ParsedTransactionDraft?,
  snapshot: OfflineFinancialSnapshot,
  onAskAi: (prompt: String, snapshot: OfflineFinancialSnapshot) -> Unit,
  onParseText: (text: String, currency: String) -> Unit,
  onEvaluateCalculator: (text: String, currency: String) -> Unit,
  onParseInvoiceBitmap: (Bitmap, String) -> Unit,
  onConfirmSaveDraft: (ParsedTransactionDraft) -> Unit,
  onDismissDraft: () -> Unit,
  onDismissError: () -> Unit,
  onClearChat: () -> Unit,
  onShareReport: (String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  var input by remember { mutableStateOf("") }
  var mode by remember { mutableStateOf("CHAT") }
  val currency = snapshot.currency
  val healthScore = remember(snapshot) { OfflineAccountingEngine.computeHealthScore(snapshot) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      runCatching {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val src = ImageDecoder.createSource(context.contentResolver, uri)
          ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          }
        } else {
          @Suppress("DEPRECATION")
          MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val maxSide = 1280
        val scaled = if (rawBitmap.width > maxSide || rawBitmap.height > maxSide) {
          val ratio = maxSide.toFloat() / maxOf(rawBitmap.width, rawBitmap.height)
          Bitmap.createScaledBitmap(
            rawBitmap,
            (rawBitmap.width * ratio).toInt().coerceAtLeast(1),
            (rawBitmap.height * ratio).toInt().coerceAtLeast(1),
            true,
          )
        } else rawBitmap
        onParseInvoiceBitmap(scaled, currency)
      }
    }
  }

  val onPrimaryText = if (tokens.isDark) Color(0xFF031018) else Color.White

  ModuleScaffold(
    title = "دستیار هوشمند آفلاین",
    subtitle = "کاملاً بدون اینترنت • تحلیل حسابداری، ثبت سریع و محاسبه‌گر",
    onBack = onBack,
  ) {
    // Offline guarantee badge
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp, bottom = 6.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(tokens.incomeSurface)
        .border(1.dp, tokens.incomeColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.OfflineBolt,
        contentDescription = "کاملاً آفلاین",
        tint = tokens.incomeColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "۱۰۰٪ آفلاین و خصوصی — پردازش آنی روی دستگاه بدون نیاز به اینترنت",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = tokens.onGlassPrimary,
        modifier = Modifier.weight(1f),
      )
      if (messages.isNotEmpty() && mode == "CHAT") {
        IconButton(
          onClick = onClearChat,
          modifier = Modifier.testTag("ai_clear_chat_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteSweep,
            contentDescription = "پاک کردن گفتگو",
            tint = tokens.onGlassSecondary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    GlassChipRow(
      items = listOf(
        "CHAT" to "مشاوره و چت",
        "ANALYZE" to "آنالیز سریع",
        "SMART" to "ثبت و محاسبه",
      ),
      selectedKey = mode,
      onSelect = { mode = it },
      modifier = Modifier.padding(bottom = 8.dp),
    )

    if (errorMessage != null) {
      GlassCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        cornerRadius = 16.dp,
        tintColor = tokens.expenseColor,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.expenseColor,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onDismissError) {
            Text("بستن", color = tokens.onGlassPrimary)
          }
        }
      }
    }

    parsedDraft?.let { draft ->
      GlassCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        cornerRadius = 20.dp,
        tintColor = if (draft.type == TransactionType.INCOME) tokens.incomeColor else tokens.primaryAccent,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = tokens.primaryAccent)
            Spacer(Modifier.width(8.dp))
            Text(
              "پیش‌نویس استخراج‌شده (آفلاین)",
              fontWeight = FontWeight.Bold,
              color = tokens.onGlassPrimary,
            )
          }
          Text(
            "نوع: ${draft.type.labelFa} • دسته‌بندی: ${draft.category.labelFa}",
            color = tokens.onGlassSecondary,
          )
          Text("عنوان: ${draft.title}", fontWeight = FontWeight.SemiBold, color = tokens.onGlassPrimary)
          Text(
            "مبلغ: ${JalaliCalendar.formatAmount(draft.amount, true, currency)}",
            fontWeight = FontWeight.Bold,
            color = if (draft.type == TransactionType.INCOME) tokens.incomeColor else tokens.expenseColor,
          )
          if (draft.note.isNotBlank()) {
            Text("توضیحات: ${draft.note}", style = MaterialTheme.typography.bodySmall, color = tokens.onGlassSecondary)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onConfirmSaveDraft(draft) },
              enabled = draft.amount > 0L,
              colors = ButtonDefaults.buttonColors(containerColor = tokens.incomeColor, contentColor = Color.White),
              modifier = Modifier.weight(1f).height(48.dp).testTag("ai_save_draft_button"),
            ) { Text("ذخیره تراکنش") }
            OutlinedButton(
              onClick = onDismissDraft,
              modifier = Modifier.height(48.dp),
            ) { Text("لغو") }
          }
        }
      }
    }

    when (mode) {
      "ANALYZE" -> {
        val shortcuts = remember {
          listOf(
            AnalysisShortcut(
              title = "تحلیل جامع مالی",
              subtitle = "سود و زیان، نرخ پس‌انداز و امتیاز سلامت",
              prompt = "وضعیت مالی این ماه من را به طور جامع تحلیل کن",
              icon = Icons.Rounded.Analytics,
            ),
            AnalysisShortcut(
              title = "صرفه‌جویی و کنترل خرج",
              subtitle = "پیشنهاد کاهش ۱۲٪ روی بیشترین هزینه‌ها",
              prompt = "هزینه‌های این ماه من را تحلیل کن و بگو کجا می‌توانم صرفه‌جویی کنم",
              icon = Icons.Rounded.Savings,
            ),
            AnalysisShortcut(
              title = "پیش‌بینی ماه بعد و بودجه",
              subtitle = "برآورد پایان ماه و سقف مجاز خرج روزانه",
              prompt = "خرج ماه آینده من را پیش‌بینی کن و بودجه را بررسی کن",
              icon = Icons.Rounded.TrendingUp,
            ),
            AnalysisShortcut(
              title = "برنامه ۵۰/۳۰/۲۰ و اهداف",
              subtitle = "تقسیم هوشمند درآمد و زمان رسیدن به اهداف",
              prompt = "برنامه ۵۰/۳۰/۲۰ و زمان تکمیل صندوق‌های پس‌انداز را محاسبه کن",
              icon = Icons.Rounded.AutoAwesome,
            ),
            AnalysisShortcut(
              title = "بررسی بدهی، چک و اقساط",
              subtitle = "تراز طلب/بدهی و هشدار سررسیدهای نزدیک",
              prompt = "گزارش بدهی و طلب و چک‌ها و اقساط من را بده",
              icon = Icons.Rounded.ReceiptLong,
            ),
            AnalysisShortcut(
              title = "گزارش فروش و انبار",
              subtitle = "سود ناخالص فاکتورها، ارزش انبار و کمبودها",
              prompt = "گزارش فروش، فاکتورها و وضعیت انبار را تحلیل کن",
              icon = Icons.Rounded.Inventory2,
            ),
            AnalysisShortcut(
              title = "نقدینگی و خالص دارایی",
              subtitle = "جمع حساب‌ها، ارز، طلا و موجودی خالص",
              prompt = "نقدینگی حساب‌ها و خالص دارایی من را حساب کن",
              icon = Icons.Rounded.AccountBalanceWallet,
            ),
            AnalysisShortcut(
              title = "مقایسه و روند ۶ ماهه",
              subtitle = "درصد تغییر درآمد و هزینه نسبت به ماه قبل",
              prompt = "گزارش روند مقایسه ۶ ماه گذشته را نشان بده",
              icon = Icons.Rounded.TrendingUp,
            ),
            AnalysisShortcut(
              title = "گزارش خودرو و رانندگان",
              subtitle = "سود و زیان، سوخت و موعد سرویس دوره‌ای",
              prompt = "گزارش سود و زیان خودرو را بده",
              icon = Icons.Rounded.DirectionsCar,
            ),
            AnalysisShortcut(
              title = "فیش حقوق و دستمزد",
              subtitle = "خلاصه خالص پرداختی کارمندان",
              prompt = "گزارش حقوق و دستمزد کارمندان را بده",
              icon = Icons.Rounded.Calculate,
            ),
            AnalysisShortcut(
              title = "حسابداری خانوادگی",
              subtitle = "درآمد و سهم هزینه هر عضو خانواده",
              prompt = "گزارش حسابداری خانوادگی و تقسیم هزینه را بده",
              icon = Icons.Rounded.Savings,
            ),
            AnalysisShortcut(
              title = "تراز آزمایشی اسناد دوبل",
              subtitle = "گردش کل بدهکار/بستانکار و اسناد فعال",
              prompt = "تراز آزمایشی اسناد دوبل و دفتر کل را نشان بده",
              icon = Icons.Rounded.Analytics,
            ),
          )
        }

        val scoreColor = when {
          healthScore >= 75 -> tokens.incomeColor
          healthScore >= 45 -> tokens.primaryAccent
          else -> tokens.expenseColor
        }

        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(bottom = 110.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, tintColor = scoreColor) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      "امتیاز سلامت مالی شما",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = tokens.onGlassPrimary,
                    )
                    Text(
                      "محاسبه‌شده به‌صورت زنده و آفلاین",
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.onGlassSecondary,
                    )
                  }
                  Text(
                    text = "${JalaliCalendar.toPersianDigits(healthScore)}/۱۰۰",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = scoreColor,
                  )
                }
                LinearProgressIndicator(
                  progress = { (healthScore / 100f).coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                  color = scoreColor,
                  trackColor = tokens.onGlassPrimary.copy(alpha = 0.12f),
                )
              }
            }
          }

          items(shortcuts) { sc ->
            GlassCard(
              modifier = Modifier.fillMaxWidth().testTag("offline_shortcut_${sc.title}"),
              cornerRadius = 18.dp,
              onClick = {
                onAskAi(sc.prompt, snapshot)
                mode = "CHAT"
              },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tokens.primaryAccent.copy(alpha = 0.18f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(sc.icon, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(sc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                  Text(sc.subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }
      }

      "SMART" -> {
        val smartExamples = listOf(
          "۳۵۰ هزار خرید سوپرمارکت",
          "۲ میلیون و ۵۰۰ هزار حقوق",
          "۱۵۰ هزار بنزین دیروز",
          "وام ۵۰ میلیون ۲۴ ماه ۲۳ درصد",
          "تخفیف ۱۵ درصد ۲ میلیون",
          "مالیات ۱۰ درصد ۴ میلیون",
        )
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(bottom = 110.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  "ثبت متنی تراکنش یا محاسبه حسابداری (آفلاین):",
                  style = MaterialTheme.typography.bodyMedium,
                  color = tokens.onGlassPrimary,
                  fontWeight = FontWeight.SemiBold,
                )
                GlassInputField(
                  value = input,
                  onValueChange = { input = it },
                  label = "مثال: ۳۵۰ هزار تومان سوپرمارکت یا وام ۵۰ میلیون ۲۴ ماه ۲۳ درصد",
                  singleLine = false,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(smartExamples) { ex ->
                    AssistChip(
                      onClick = { input = ex },
                      label = { Text(ex, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                    )
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = { onParseText(input, currency) },
                    enabled = !isBusy && input.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = onPrimaryText),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("ai_parse_text_button"),
                  ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), color = onPrimaryText, strokeWidth = 2.dp)
                    else {
                      Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("ثبت از متن")
                    }
                  }
                  OutlinedButton(
                    onClick = {
                      onEvaluateCalculator(input, currency)
                      mode = "CHAT"
                    },
                    enabled = !isBusy && input.isNotBlank(),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("ai_calculate_button"),
                  ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("محاسبه")
                  }
                }
                OutlinedButton(
                  onClick = {
                    photoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  },
                  enabled = !isBusy,
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_pick_invoice_button"),
                ) {
                  Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("اسکن بارکد/QR فاکتور از گالری (آفلاین)")
                }
              }
            }
          }
        }
      }

      else -> {
        val quickPrompts = listOf(
          "وضعیت مالی این ماه من چطوره؟",
          "کجا می‌تونم صرفه‌جویی کنم؟",
          "خرج ماه بعد را پیش‌بینی کن",
          "گزارش بدهی و چک‌ها",
          "گزارش فروش و انبار",
          "برنامه ۵۰/۳۰/۲۰",
          "راهنما",
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(bottom = 8.dp),
        ) {
          items(quickPrompts) { qp ->
            AssistChip(
              onClick = { onAskAi(qp, snapshot) },
              label = { Text(qp, maxLines = 1) },
              leadingIcon = { Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
          }
        }

        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (messages.isEmpty()) {
            item {
              EmptyModuleState(
                "هر سوال حسابداری، تحلیل هزینه، پیش‌بینی، ثبت تراکنش (مثل «۳۵۰ هزار سوپرمارکت») یا محاسبه وام/تخفیف را کاملاً آفلاین بنویسید.",
              )
            }
          }
          items(messages, key = { it.id }) { msg ->
            Box(
              modifier = Modifier.fillMaxWidth(),
              contentAlignment = if (msg.isUser) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth(0.92f)
                  .clip(RoundedCornerShape(18.dp))
                  .background(
                    if (msg.isUser) tokens.primaryAccent.copy(alpha = 0.22f) else tokens.glassFillTop,
                  )
                  .border(
                    width = 1.dp,
                    color = if (msg.isUser) tokens.primaryAccent.copy(alpha = 0.5f) else tokens.glassBorderStart.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(18.dp),
                  )
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = tokens.onGlassPrimary)
                if (!msg.isUser) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                  ) {
                    TextButton(
                      onClick = { onShareReport(msg.text) },
                      modifier = Modifier.testTag("ai_share_report_button"),
                    ) {
                      Icon(Icons.Rounded.Share, contentDescription = "اشتراک‌گذاری گزارش", tint = tokens.primaryAccent, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("اشتراک گزارش", style = MaterialTheme.typography.labelSmall, color = tokens.primaryAccent)
                    }
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 96.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GlassInputField(
            value = input,
            onValueChange = { input = it },
            label = "سوال، تراکنش یا محاسبه...",
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = {
              val txt = input
              input = ""
              onAskAi(txt, snapshot)
            },
            enabled = !isBusy && input.isNotBlank(),
            modifier = Modifier
              .size(52.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(tokens.primaryAccent)
              .testTag("ai_send_chat_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ارسال", tint = onPrimaryText)
          }
        }
      }
    }
  }
}
