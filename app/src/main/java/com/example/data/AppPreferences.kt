package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.security.MessageDigest

private val Context.appPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "hesabdar_app_prefs")

enum class AppModuleId(val titleFa: String, val subtitleFa: String) {
  AI_ASSISTANT("دستیار هوشمند آفلاین", "تحلیل حسابداری، ثبت سریع و محاسبه‌گر بدون اینترنت"),
  ACCOUNTS("حساب‌ها و بانک", "نقدی، کارت‌های بانکی و انتقال وجه"),
  DEBTS("بدهکاری و طلبکاری", "پرداخت مرحله‌ای، تسویه و یادآوری"),
  CHECKS("چک و اقساط", "چک دریافتی/پرداختی و مدیریت اقساط"),
  GOALS("پس‌انداز و بودجه", "صندوق‌های هدف و سقف هزینه"),
  BUSINESS("فروشگاه و فاکتور", "فاکتور خرید/فروش، تخفیف، مالیات و مشتریان"),
  INVENTORY("کالا و انبار", "موجودی، هشدار کمبود، ارزش انبار و پرفروش‌ها"),
  VEHICLE("خودرو و رانندگان", "درآمد روزانه، سوخت، تعمیرات و سرویس دوره‌ای"),
  PAYROLL("حقوق و کارمندان", "پایه، اضافه‌کاری، پاداش، کسورات و فیش حقوقی"),
  FAMILY("حسابداری خانوادگی", "اعضای خانواده، تقسیم خرج و بودجه خانه"),
  CURRENCIES("چندارزی و تبدیل", "کیف پول‌های ارزی و نرخ تبدیل"),
  ACCOUNTING_PRO("حسابداری پیشرفته", "سند دوبل، دفتر کل، ترازنامه و سود و زیان"),
  REMINDERS("یادآورهای مالی", "موعد پرداخت قبوض، اقساط و تعهدات"),
  EXPORT_SECURITY("خروجی، پشتیبان و امنیت", "CSV، گزارش PDF، پشتیبان JSON و قفل برنامه"),
}

enum class OccupationProfile(
  val titleFa: String,
  val subtitleFa: String,
  val defaultModules: Set<AppModuleId>,
) {
  PERSONAL(
    "شخصی",
    "مدیریت هزینه‌ها، حساب‌ها، بدهی و پس‌انداز",
    setOf(
      AppModuleId.AI_ASSISTANT,
      AppModuleId.ACCOUNTS,
      AppModuleId.DEBTS,
      AppModuleId.CHECKS,
      AppModuleId.GOALS,
      AppModuleId.REMINDERS,
      AppModuleId.EXPORT_SECURITY,
    ),
  ),
  SHOP(
    "مغازه‌دار / فروشگاه",
    "فاکتور فروش، انبار کالا، چک، بدهکاران و دستیار",
    setOf(
      AppModuleId.AI_ASSISTANT,
      AppModuleId.ACCOUNTS,
      AppModuleId.BUSINESS,
      AppModuleId.INVENTORY,
      AppModuleId.DEBTS,
      AppModuleId.CHECKS,
      AppModuleId.PAYROLL,
      AppModuleId.ACCOUNTING_PRO,
      AppModuleId.EXPORT_SECURITY,
    ),
  ),
  DRIVER(
    "راننده / تاکسی",
    "درآمد روزانه، سوخت، تعمیرات، بیمه و سرویس",
    setOf(
      AppModuleId.AI_ASSISTANT,
      AppModuleId.ACCOUNTS,
      AppModuleId.VEHICLE,
      AppModuleId.GOALS,
      AppModuleId.CHECKS,
      AppModuleId.REMINDERS,
      AppModuleId.EXPORT_SECURITY,
    ),
  ),
  REPAIR(
    "تعمیرکار / فنی",
    "فاکتور خدمات، قطعات، طلبکاری و حساب‌ها",
    setOf(
      AppModuleId.AI_ASSISTANT,
      AppModuleId.ACCOUNTS,
      AppModuleId.BUSINESS,
      AppModuleId.INVENTORY,
      AppModuleId.DEBTS,
      AppModuleId.VEHICLE,
      AppModuleId.EXPORT_SECURITY,
    ),
  ),
  RESTAURANT(
    "رستوران / کافی‌شاپ",
    "فروش، انبار مواد، پرسنل و گزارش سود",
    setOf(
      AppModuleId.AI_ASSISTANT,
      AppModuleId.ACCOUNTS,
      AppModuleId.BUSINESS,
      AppModuleId.INVENTORY,
      AppModuleId.PAYROLL,
      AppModuleId.ACCOUNTING_PRO,
      AppModuleId.EXPORT_SECURITY,
    ),
  ),
  FAMILY(
    "خانوادگی",
    "هزینه‌های مشترک خانه، اعضا و پس‌انداز",
    setOf(
      AppModuleId.AI_ASSISTANT,
      AppModuleId.ACCOUNTS,
      AppModuleId.FAMILY,
      AppModuleId.GOALS,
      AppModuleId.DEBTS,
      AppModuleId.REMINDERS,
      AppModuleId.EXPORT_SECURITY,
    ),
  ),
  COMPANY(
    "شرکت / حرفه‌ای",
    "حسابداری دوبل، حقوق، فاکتور، انبار و چندارزی",
    AppModuleId.entries.toSet(),
  ),
  FREELANCE(
    "فریلنسر / آزاد",
    "پروژه‌ها، چندارزی، فاکتور و پس‌انداز",
    setOf(
      AppModuleId.AI_ASSISTANT,
      AppModuleId.ACCOUNTS,
      AppModuleId.BUSINESS,
      AppModuleId.DEBTS,
      AppModuleId.CURRENCIES,
      AppModuleId.GOALS,
      AppModuleId.EXPORT_SECURITY,
    ),
  ),
}

enum class CalendarDisplayMode(val labelFa: String) {
  JALALI("شمسی"),
  GREGORIAN("میلادی"),
}

data class AppPreferencesState(
  val enabledModules: Set<AppModuleId> = AppModuleId.entries.toSet(),
  val occupationProfile: OccupationProfile = OccupationProfile.PERSONAL,
  val hideAmounts: Boolean = false,
  val fontScale: Float = 1.0f,
  val calendarMode: CalendarDisplayMode = CalendarDisplayMode.JALALI,
  val pinHash: String = "",
  val biometricEnabled: Boolean = false,
) {
  val hasPinLock: Boolean get() = pinHash.isNotBlank()
}

class AppPreferences(private val context: Context) {
  private val keyEnabledModules = stringSetPreferencesKey("enabled_modules")
  private val keyOccupation = stringPreferencesKey("occupation_profile")
  private val keyHideAmounts = booleanPreferencesKey("hide_amounts")
  private val keyFontScale = floatPreferencesKey("font_scale")
  private val keyCalendarMode = stringPreferencesKey("calendar_mode")
  private val keyPinHash = stringPreferencesKey("pin_hash")
  private val keyBiometric = booleanPreferencesKey("biometric_enabled")

  val state: Flow<AppPreferencesState> = context.applicationContext.appPrefsDataStore.data
    .catch { error ->
      if (error is IOException) emit(emptyPreferences())
      else throw error
    }
    .map { prefs ->
      val rawModules = prefs[keyEnabledModules]
      val modules = if (rawModules == null) {
        AppModuleId.entries.toSet()
      } else {
        rawModules.mapNotNull { name -> AppModuleId.entries.firstOrNull { it.name == name } }.toSet()
      }
      val profile = OccupationProfile.entries.firstOrNull { it.name == prefs[keyOccupation] }
        ?: OccupationProfile.PERSONAL
      val calendar = CalendarDisplayMode.entries.firstOrNull { it.name == prefs[keyCalendarMode] }
        ?: CalendarDisplayMode.JALALI
      AppPreferencesState(
        enabledModules = modules,
        occupationProfile = profile,
        hideAmounts = prefs[keyHideAmounts] ?: false,
        fontScale = (prefs[keyFontScale] ?: 1.0f).coerceIn(0.85f, 1.3f),
        calendarMode = calendar,
        pinHash = prefs[keyPinHash].orEmpty(),
        biometricEnabled = prefs[keyBiometric] ?: false,
      )
    }

  suspend fun setModuleEnabled(module: AppModuleId, enabled: Boolean) {
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      val current = prefs[keyEnabledModules]?.toMutableSet()
        ?: AppModuleId.entries.map { it.name }.toMutableSet()
      if (enabled) current.add(module.name) else current.remove(module.name)
      prefs[keyEnabledModules] = current
    }
  }

  suspend fun applyOccupationProfile(profile: OccupationProfile) {
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      prefs[keyOccupation] = profile.name
      prefs[keyEnabledModules] = profile.defaultModules.map { it.name }.toSet()
    }
  }

  suspend fun setHideAmounts(hide: Boolean) {
    context.applicationContext.appPrefsDataStore.edit { it[keyHideAmounts] = hide }
  }

  suspend fun setFontScale(scale: Float) {
    context.applicationContext.appPrefsDataStore.edit {
      it[keyFontScale] = scale.coerceIn(0.85f, 1.3f)
    }
  }

  suspend fun setCalendarMode(mode: CalendarDisplayMode) {
    context.applicationContext.appPrefsDataStore.edit { it[keyCalendarMode] = mode.name }
  }

  suspend fun setPin(rawPin: String) {
    context.applicationContext.appPrefsDataStore.edit {
      it[keyPinHash] = if (rawPin.isBlank()) "" else hashPin(rawPin)
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.applicationContext.appPrefsDataStore.edit {
      it[keyBiometric] = enabled
    }
  }

  suspend fun enableAllModules() {
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      prefs[keyEnabledModules] = AppModuleId.entries.map { it.name }.toSet()
    }
  }

  companion object {
    fun hashPin(pin: String): String {
      val salted = "hesabdar_v1_salt:$pin"
      val bytes = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
      return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(rawPin: String, storedHash: String): Boolean {
      if (storedHash.isBlank()) return true
      return hashPin(rawPin) == storedHash
    }
  }
}
