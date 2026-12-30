package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ThemeConfig
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionType
import com.example.data.model.UserSettings
import com.example.ui.theme.AppBrightnessMode
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.GlassFrostLevel
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
  initialType: TransactionType,
  editingRecord: TransactionRecord?,
  currency: String,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    editingId: String?,
    type: TransactionType,
    amount: Long,
    title: String,
    category: TransactionCategory,
    date: JalaliDate,
    note: String,
  ) -> Unit,
  onDelete: ((String) -> Unit)? = null,
  customCategories: List<com.example.data.local.CustomCategoryEntity> = emptyList(),
  onCreateRecurringReminder: ((title: String, amount: Long) -> Unit)? = null,
) {
  val tokens = LocalGlassTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedCustomCatName by remember { mutableStateOf<String?>(null) }
  var attachedReceiptLabel by remember { mutableStateOf<String?>(null) }
  var isRecurring by remember { mutableStateOf(false) }

  val receiptPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      attachedReceiptLabel = "رسید پیوست شد"
    }
  }

  var type by remember(editingRecord, initialType) {
    mutableStateOf(editingRecord?.parsedType ?: initialType)
  }
  var amountText by remember(editingRecord) {
    mutableStateOf(editingRecord?.amount?.takeIf { it > 0L }?.toString().orEmpty())
  }
  var title by remember(editingRecord) { mutableStateOf(editingRecord?.title.orEmpty()) }
  var note by remember(editingRecord) { mutableStateOf(editingRecord?.note.orEmpty()) }
  var selectedDate by remember(editingRecord) {
    mutableStateOf(editingRecord?.jalaliDate ?: JalaliCalendar.today())
  }
  var category by remember(editingRecord, type) {
    val existing = editingRecord?.parsedCategory
    mutableStateOf(
      if (existing != null && existing.txType == type) existing
      else TransactionCategory.forType(type).first(),
    )
  }

  val accent = if (type == TransactionType.INCOME) tokens.incomeColor else tokens.expenseColor
  val categories = remember(type) { TransactionCategory.forType(type) }
  val parsedAmount = remember(amountText) {
    JalaliCalendar.normalizeDigitsToAscii(amountText).toLongOrNull() ?: 0L
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.glassStrongFill,
    contentColor = tokens.onGlassPrimary,
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (editingRecord == null) "ثبت ${type.labelFa} جدید" else "ویرایش تراکنش",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = tokens.onGlassPrimary,
        )
        if (editingRecord != null && onDelete != null) {
          IconButton(
            onClick = { onDelete(editingRecord.id) },
            modifier = Modifier.testTag("sheet_delete_tx_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "حذف",
              tint = tokens.expenseColor,
            )
          }
        }
      }

      // Type switcher (Income / Expense)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(tokens.onGlassPrimary.copy(alpha = 0.08f))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        TransactionType.entries.forEach { option ->
          val selected = type == option
          val optionAccent = if (option == TransactionType.INCOME) tokens.incomeColor else tokens.expenseColor
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (selected) optionAccent else Color.Transparent)
              .clickable {
                type = option
                if (category.txType != option) {
                  category = TransactionCategory.forType(option).first()
                }
              }
              .testTag("editor_type_${option.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = option.labelFa,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (selected) Color.White else tokens.onGlassSecondary,
            )
          }
        }
      }

      // Amount field
      OutlinedTextField(
        value = amountText,
        onValueChange = { raw ->
          val clean = JalaliCalendar.normalizeDigitsToAscii(raw).take(12)
          amountText = clean
        },
        label = { Text("مبلغ ($currency)") },
        supportingText = {
          if (parsedAmount > 0L) {
            Text(
              text = JalaliCalendar.formatAmount(parsedAmount, showCurrency = true, currency = currency),
              color = accent,
              fontWeight = FontWeight.SemiBold,
            )
          }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = accent,
          unfocusedBorderColor = tokens.glassBorderStart.copy(alpha = 0.5f),
          focusedTextColor = tokens.onGlassPrimary,
          unfocusedTextColor = tokens.onGlassPrimary,
          focusedLabelColor = accent,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("amount_input"),
      )

      // Title field
      OutlinedTextField(
        value = title,
        onValueChange = { if (it.length <= 100) title = it },
        label = { Text("عنوان (مثلاً خرید نان، حقوق ماهانه)") },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = accent,
          unfocusedBorderColor = tokens.glassBorderStart.copy(alpha = 0.5f),
          focusedTextColor = tokens.onGlassPrimary,
          unfocusedTextColor = tokens.onGlassPrimary,
          focusedLabelColor = accent,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("title_input"),
      )

      // Category Grid
      Text(
        text = "دسته‌بندی",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = tokens.onGlassPrimary,
      )
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        categories.forEach { cat ->
          val selected = category == cat
          Row(
            modifier = Modifier
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (selected) cat.color.copy(alpha = 0.28f)
                else tokens.onGlassPrimary.copy(alpha = 0.06f),
              )
              .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) cat.color else Color.Transparent,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { category = cat }
              .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(cat.icon, contentDescription = cat.labelFa, tint = cat.color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = cat.labelFa,
              style = MaterialTheme.typography.labelMedium,
              color = tokens.onGlassPrimary,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
        customCategories.filter { it.txType == type.name }.forEach { custom ->
          val selected = selectedCustomCatName == custom.name
          Row(
            modifier = Modifier
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (selected) accent.copy(alpha = 0.28f) else tokens.onGlassPrimary.copy(alpha = 0.06f))
              .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(14.dp))
              .clickable {
                selectedCustomCatName = if (selected) null else custom.name
                category = if (type == TransactionType.INCOME) TransactionCategory.OTHER_INCOME else TransactionCategory.OTHER_EXPENSE
              }
              .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = custom.name,
              style = MaterialTheme.typography.labelMedium,
              color = tokens.onGlassPrimary,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
      }

      // Jalali Date selector
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(tokens.onGlassPrimary.copy(alpha = 0.06f))
          .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = {
            selectedDate = JalaliCalendar.fromMillis(JalaliCalendar.toMillis(selectedDate) - 86_400_000L)
          },
        ) {
          Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "روز قبل", tint = tokens.onGlassPrimary)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("تاریخ تراکنش", style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
          Text(
            text = selectedDate.formatFull(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.onGlassPrimary,
          )
        }
        IconButton(
          onClick = {
            selectedDate = JalaliCalendar.fromMillis(JalaliCalendar.toMillis(selectedDate) + 86_400_000L)
          },
        ) {
          Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "روز بعد", tint = tokens.onGlassPrimary)
        }
      }

      // Note field
      OutlinedTextField(
        value = note,
        onValueChange = { if (it.length <= 300) note = it },
        label = { Text("یادداشت اختیاری") },
        maxLines = 2,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = accent,
          unfocusedBorderColor = tokens.glassBorderStart.copy(alpha = 0.5f),
          focusedTextColor = tokens.onGlassPrimary,
          unfocusedTextColor = tokens.onGlassPrimary,
          focusedLabelColor = accent,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("note_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تراکنش تکرارشونده ماهانه (ساخت یادآور)", style = MaterialTheme.typography.labelMedium, color = tokens.onGlassPrimary)
        Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
      }

      OutlinedButton(
        onClick = {
          receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(attachedReceiptLabel ?: "پیوست تصویر فاکتور یا رسید (اختیاری)")
      }

      Button(
        onClick = {
          val enrichedNote = buildString {
            selectedCustomCatName?.let { append("[دسته: $it] ") }
            attachedReceiptLabel?.let { append("[دارای رسید پیوست] ") }
            if (isRecurring) append("[تکرارشونده] ")
            append(note.trim())
          }.trim()
          if (isRecurring && onCreateRecurringReminder != null) {
            onCreateRecurringReminder(title.trim(), parsedAmount)
          }
          onSave(
            editingRecord?.id,
            type,
            parsedAmount,
            title.trim(),
            category,
            selectedDate,
            enrichedNote,
          )
        },
        enabled = !isSaving && parsedAmount > 0L && title.trim().isNotEmpty(),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = accent,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("save_transaction_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (editingRecord == null) "ثبت ${type.labelFa}" else "ذخیره تغییرات",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Spacer(Modifier.height(10.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeStudioSheet(
  currentConfig: ThemeConfig,
  onSelectColorTheme: (AppColorTheme) -> Unit,
  onSelectBrightness: (AppBrightnessMode) -> Unit,
  onSelectFrost: (GlassFrostLevel) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.glassStrongFill,
    contentColor = tokens.onGlassPrimary,
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
              Brush.linearGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent)),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column {
          Text(
            text = "استودیو تم شیشه‌ای",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.onGlassPrimary,
          )
          Text(
            text = "حالت نور، رنگ‌بندی و شفافیت شیشه را انتخاب کنید",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onGlassSecondary,
          )
        }
      }

      // Brightness Mode
      Text("حالت روشنایی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AppBrightnessMode.entries.forEach { mode ->
          val selected = currentConfig.brightnessMode == mode
          val icon = when (mode) {
            AppBrightnessMode.LIGHT -> Icons.Rounded.LightMode
            AppBrightnessMode.DARK -> Icons.Rounded.DarkMode
            AppBrightnessMode.SYSTEM -> Icons.Rounded.SettingsBrightness
          }
          Row(
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(if (selected) tokens.primaryAccent else tokens.onGlassPrimary.copy(alpha = 0.08f))
              .clickable { onSelectBrightness(mode) }
              .testTag("theme_mode_${mode.name.lowercase()}"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = mode.labelFa,
              tint = if (selected) Color.White else tokens.onGlassSecondary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = mode.labelFa,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) Color.White else tokens.onGlassPrimary,
            )
          }
        }
      }

      // Transparency / Frost Level
      Text("شفافیت شیشه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GlassFrostLevel.entries.forEach { level ->
          val selected = currentConfig.frostLevel == level
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (selected) tokens.primaryAccent.copy(alpha = 0.25f) else tokens.onGlassPrimary.copy(alpha = 0.06f))
              .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) tokens.primaryAccent else Color.Transparent,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { onSelectFrost(level) }
              .testTag("frost_${level.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = level.labelFa,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = tokens.onGlassPrimary,
            )
          }
        }
      }

      // Curated Color Themes Grid (2 columns)
      Text("تم‌های رنگی متنوع", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      val rows = AppColorTheme.entries.chunked(2)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            pair.forEach { theme ->
              val selected = currentConfig.colorTheme == theme
              Row(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(18.dp))
                  .background(
                    if (selected) theme.swatchStart.copy(alpha = 0.22f)
                    else tokens.onGlassPrimary.copy(alpha = 0.06f),
                  )
                  .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) theme.swatchEnd else tokens.glassBorderStart.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(18.dp),
                  )
                  .clickable { onSelectColorTheme(theme) }
                  .padding(12.dp)
                  .testTag("color_theme_${theme.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(theme.swatchStart, theme.swatchEnd)))
                    .border(
                      width = if (theme == AppColorTheme.OBSIDIAN_SKY) 1.5.dp else 0.dp,
                      color = if (theme == AppColorTheme.OBSIDIAN_SKY) theme.swatchEnd else Color.Transparent,
                      shape = CircleShape,
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = "انتخاب شده",
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = theme.titleFa,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onGlassPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = theme.subtitleFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onGlassSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
            if (pair.size == 1) {
              Spacer(Modifier.weight(1f))
            }
          }
        }
      }
      Spacer(Modifier.height(10.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetSettingsSheet(
  settings: UserSettings,
  isSaving: Boolean,
  onSave: (monthlyBudget: Long, currency: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var budgetText by remember(settings) {
    mutableStateOf(settings.monthlyBudget.takeIf { it > 0L }?.toString().orEmpty())
  }
  var currency by remember(settings) { mutableStateOf(settings.currency) }
  val parsedBudget = remember(budgetText) {
    JalaliCalendar.normalizeDigitsToAscii(budgetText).toLongOrNull() ?: 0L
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.glassStrongFill,
    contentColor = tokens.onGlassPrimary,
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "تنظیمات بودجه و واحد پول",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = tokens.onGlassPrimary,
      )

      Text("واحد پول نمایشی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        listOf("تومان", "ریال").forEach { unit ->
          val selected = currency == unit
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (selected) tokens.primaryAccent else tokens.onGlassPrimary.copy(alpha = 0.08f))
              .clickable { currency = unit },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = unit,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (selected) Color.White else tokens.onGlassPrimary,
            )
          }
        }
      }

      OutlinedTextField(
        value = budgetText,
        onValueChange = { budgetText = JalaliCalendar.normalizeDigitsToAscii(it).take(12) },
        label = { Text("سقف بودجه هزینه ماهانه ($currency)") },
        supportingText = {
          Text(
            text = if (parsedBudget > 0L) JalaliCalendar.formatAmount(parsedBudget, true, currency)
            else "برای حذف سقف بودجه خالی بگذارید",
            color = tokens.onGlassSecondary,
          )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = tokens.primaryAccent,
          unfocusedBorderColor = tokens.glassBorderStart.copy(alpha = 0.5f),
          focusedTextColor = tokens.onGlassPrimary,
          unfocusedTextColor = tokens.onGlassPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = { onSave(parsedBudget, currency) },
        enabled = !isSaving,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = tokens.primaryAccent,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_budget_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Text("ذخیره تنظیمات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
      }
      Spacer(Modifier.height(10.dp))
    }
  }
}
