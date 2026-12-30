package com.example.ui.screens.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppModuleId
import com.example.data.AppPreferencesState
import com.example.data.OccupationProfile
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun ModuleHubScreen(
  prefs: AppPreferencesState,
  badges: Map<AppModuleId, Int>,
  onOpenModule: (AppModuleId) -> Unit,
  onToggleModule: (AppModuleId, Boolean) -> Unit,
  onSelectOccupation: (OccupationProfile) -> Unit,
  onEnableAllModules: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var query by remember { mutableStateOf("") }
  var customizeMode by remember { mutableStateOf(false) }

  val filteredModules = remember(query, prefs.enabledModules, customizeMode) {
    AppModuleId.entries.filter { mod ->
      val visible = customizeMode || prefs.enabledModules.contains(mod)
      val matches = query.isBlank() ||
        mod.titleFa.contains(query, ignoreCase = true) ||
        mod.subtitleFa.contains(query, ignoreCase = true)
      visible && matches
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Featured AI Assistant Hero Banner
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.horizontalGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent)),
          )
          .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
          .clickable { onOpenModule(AppModuleId.AI_ASSISTANT) }
          .padding(16.dp)
          .testTag("open_ai_assistant_banner"),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = "دستیار هوشمند آفلاین", tint = Color.White, modifier = Modifier.size(28.dp))
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("دستیار هوشمند آفلاین", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            Text("تحلیل حسابداری، پیش‌بینی، ثبت متنی و محاسبه‌گر بدون اینترنت", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
          }
        }
      }
    }

    // Occupation Preset Selector
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("پروفایل شغلی (چیدمان ماژول‌ها)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "فعال‌سازی همه",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.primaryAccent,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onEnableAllModules() }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            )
            Text("ویرایش", style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
            Spacer(Modifier.width(4.dp))
            Switch(checked = customizeMode, onCheckedChange = { customizeMode = it })
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(OccupationProfile.entries) { profile ->
            val selected = profile == prefs.occupationProfile
            Box(
              modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) tokens.primaryAccent else tokens.glassFillTop)
                .border(1.dp, if (selected) tokens.primaryAccent else tokens.glassBorderStart.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .clickable { onSelectOccupation(profile) }
                .padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                profile.titleFa,
                color = if (selected) Color.White else tokens.onGlassPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }

    item {
      GlassInputField(
        value = query,
        onValueChange = { query = it },
        label = "جست‌وجو در ماژول‌ها...",
      )
    }

    items(filteredModules, key = { it.name }) { mod ->
      val enabled = prefs.enabledModules.contains(mod)
      val count = badges[mod] ?: 0
      GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("module_card_${mod.name.lowercase()}"),
        cornerRadius = 20.dp,
        onClick = { onOpenModule(mod) },
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(tokens.primaryAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(moduleIcon(mod), contentDescription = mod.titleFa, tint = tokens.primaryAccent, modifier = Modifier.size(22.dp))
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(mod.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
            Text(mod.subtitleFa, style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          if (customizeMode) {
            Switch(checked = enabled, onCheckedChange = { onToggleModule(mod, it) })
          } else if (count > 0) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(tokens.primaryAccent.copy(alpha = 0.22f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text(JalaliCalendar.toPersianDigits(count), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tokens.primaryAccent)
            }
          }
        }
      }
    }

    item {
      Text(
        text = "سازنده: مهدی رهنما • معماری ماژولار حسابدار",
        style = MaterialTheme.typography.labelSmall,
        color = tokens.onGlassSecondary,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
      )
    }
  }
}

private fun moduleIcon(id: AppModuleId): ImageVector = when (id) {
  AppModuleId.AI_ASSISTANT -> Icons.Rounded.AutoAwesome
  AppModuleId.ACCOUNTS -> Icons.Rounded.AccountBalance
  AppModuleId.DEBTS -> Icons.Rounded.Handshake
  AppModuleId.CHECKS -> Icons.Rounded.ReceiptLong
  AppModuleId.GOALS -> Icons.Rounded.Savings
  AppModuleId.BUSINESS -> Icons.Rounded.Store
  AppModuleId.INVENTORY -> Icons.Rounded.Inventory2
  AppModuleId.VEHICLE -> Icons.Rounded.DirectionsCar
  AppModuleId.PAYROLL -> Icons.Rounded.Badge
  AppModuleId.FAMILY -> Icons.Rounded.FamilyRestroom
  AppModuleId.CURRENCIES -> Icons.Rounded.CurrencyExchange
  AppModuleId.ACCOUNTING_PRO -> Icons.Rounded.MenuBook
  AppModuleId.REMINDERS -> Icons.Rounded.NotificationsActive
  AppModuleId.EXPORT_SECURITY -> Icons.Rounded.Security
}
