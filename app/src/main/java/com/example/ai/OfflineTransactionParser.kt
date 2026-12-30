package com.example.ai

import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.util.JalaliCalendar
import kotlin.math.pow
import kotlin.math.roundToLong

object OfflineTransactionParser {

  private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
  private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

  private val wordNumbers = mapOf(
    "نیم" to 0.5,
    "ربع" to 0.25,
    "یک" to 1.0,
    "یه" to 1.0,
    "دو" to 2.0,
    "سه" to 3.0,
    "چهار" to 4.0,
    "پنج" to 5.0,
    "شش" to 6.0,
    "شیش" to 6.0,
    "هفت" to 7.0,
    "هشت" to 8.0,
    "نه" to 9.0,
    "ده" to 10.0,
    "یازده" to 11.0,
    "دوازده" to 12.0,
    "سیزده" to 13.0,
    "چهارده" to 14.0,
    "پانزده" to 15.0,
    "پونزده" to 15.0,
    "بیست" to 20.0,
    "سی" to 30.0,
    "چهل" to 40.0,
    "پنجاه" to 50.0,
    "شصت" to 60.0,
    "هفتاد" to 70.0,
    "هشتاد" to 80.0,
    "نود" to 90.0,
    "صد" to 100.0,
    "یکصد" to 100.0,
    "دویست" to 200.0,
    "سیصد" to 300.0,
    "چهارصد" to 400.0,
    "پانصد" to 500.0,
    "پونصد" to 500.0,
    "ششصد" to 600.0,
    "هفتصد" to 700.0,
    "هشتصد" to 800.0,
    "نهصد" to 900.0,
  )

  private val incomeKeywords = listOf(
    "درآمد", "درامد", "حقوق", "دستمزد", "واریز", "واریزی", "دریافت", "دریافتی",
    "فروش", "سود", "پاداش", "عیدی", "هدیه", "کادو", "اجاره گرفتم", "کرایه گرفتم",
    "بستانکار", "پورسانت", "کمیسیون", "بازگشت وجه", "سهام", "یارانه", "مزایا",
    "فریلنس", "پروژه", "تسویه از", "گرفتم", "اومد", "آمد",
  )

  private val expenseKeywords = listOf(
    "خرج", "هزینه", "خرید", "خریدم", "پرداخت", "پرداختم", "کرایه دادم", "اجاره",
    "قبض", "قبوض", "برق", "آب", "گاز", "اینترنت", "شارژ", "بنزین", "سوخت",
    "غذا", "رستوران", "کافه", "سوپر", "سوپرمارکت", "نانوایی", "میوه", "گوشت",
    "دارو", "دکتر", "ویزیت", "درمان", "بیمارستان", "بیمه", "اسنپ", "تپسی", "تاکسی",
    "مترو", "اتوبوس", "بلیط", "هتل", "سفر", "سینما", "تفریح", "لباس", "کفش",
    "موبایل", "تعمیر", "سرویس", "قسط", "جریمه", "مالیات", "دانشگاه", "شهریه",
    "کتاب", "کلاس", "دادم", "رفت", "پول دادم",
  )

  private val categoryKeywords: Map<TransactionCategory, List<String>> = mapOf(
    TransactionCategory.FOOD to listOf(
      "غذا", "ناهار", "شام", "صبحانه", "رستوران", "کافه", "قهوه", "فست فود", "فست‌فود",
      "پیتزا", "برگر", "ساندویچ", "سوپر", "سوپرمارکت", "مارکت", "خواربار", "میوه",
      "سبزی", "نان", "نانوایی", "شیر", "لبنیات", "گوشت", "مرغ", "ماهی", "برنج", "چای",
      "شیرینی", "کیک", "بستنی", "آبمیوه", "خوراک", "خوراکی", "بقالی", "هایپر",
    ),
    TransactionCategory.TRANSPORT to listOf(
      "اسنپ", "تپسی", "تاکسی", "مترو", "اتوبوس", "بی آرتی", "کرایه", "بنزین", "سوخت",
      "گازوئیل", "پارکینگ", "عوارضی", "تعمیر ماشین", "تعمیرگاه", "روغن", "لاستیک",
      "کارواش", "حمل", "بلیط", "هواپیما", "قطار", "موتور", "خودرو", "ماشین", "پیک", "ارسال",
    ),
    TransactionCategory.SHOPPING to listOf(
      "خرید", "لباس", "کفش", "پوشاک", "شلوار", "پیراهن", "مانتو", "کیف", "ساعت",
      "لوازم", "وسایل", "دیجی", "دیجی‌کالا", "آنلاین", "آرایشی", "بهداشتی", "عطر",
      "موبایل", "گوشی", "لپتاپ", "لپ‌تاپ", "هدفون", "هندزفری", "هدیه خریدم", "کادو خریدم",
      "ابزار", "کالا", "فروشگاه",
    ),
    TransactionCategory.BILLS to listOf(
      "قبض", "قبوض", "برق", "آب", "گاز", "تلفن", "موبایل", "اینترنت", "بسته", "شارژ",
      "سیم کارت", "سیم‌کارت", "شارژ ساختمان", "عوارض", "مالیات", "بیمه", "حق بیمه", "اشتراک",
    ),
    TransactionCategory.HOUSING to listOf(
      "اجاره", "رهن", "مسکن", "خانه", "آپارتمان", "خونه", "تعمیرات خانه", "نقاشی",
      "لوله کشی", "لوله‌کشی", "مبل", "فرش", "پرده", "دکور", "کابینت",
    ),
    TransactionCategory.HEALTH to listOf(
      "دکتر", "پزشک", "دارو", "داروخانه", "بیمارستان", "درمانگاه", "ویزیت", "آزمایش",
      "دندان", "دندانپزشکی", "عینک", "چشم", "فیزیوتراپی", "سلامت", "درمان", "قرص", "باشگاه", "ورزش",
    ),
    TransactionCategory.ENTERTAINMENT to listOf(
      "تفریح", "سینما", "تئاتر", "کنسرت", "سفر", "مسافرت", "تور", "هتل", "ویلا", "اقامت",
      "پارک", "شهربازی", "بازی", "گیم", "پلی استیشن", "استخر", "کافه گردی", "پیک‌نیک", "فیلم",
    ),
    TransactionCategory.EDUCATION to listOf(
      "آموزش", "کلاس", "دوره", "شهریه", "مدرسه", "دانشگاه", "مهد", "کتاب", "جزوه",
      "لوازم تحریر", "دفتر", "خودکار", "زبان", "آزمون", "کنکور", "مدرس", "معلم", "ورکشاپ",
    ),
    TransactionCategory.SALARY to listOf(
      "حقوق", "دستمزد", "مزد", "ماهیانه", "معوقه حقوق", "پایه حقوق", "فیش حقوقی",
    ),
    TransactionCategory.BUSINESS to listOf(
      "فروش", "کسب", "مغازه", "فروشگاه", "پروژه", "فریلنس", "قرارداد", "فاکتور",
      "مشتری", "پورسانت", "کمیسیون", "کرایه مسافر", "اسنپ درآمد", "تپسی درآمد", "سفارش", "کارمزد",
    ),
    TransactionCategory.INVESTMENT to listOf(
      "سود", "سرمایه", "بورس", "سهام", "سپرده", "ارز", "دلار", "یورو", "سکه", "طلا",
      "صندوق", "کریپتو", "بیت", "اجاره ملک", "بهره",
    ),
    TransactionCategory.GIFT to listOf(
      "هدیه", "کادو", "عیدی", "پاداش", "بونوس", "انعام", "جایزه", "یارانه", "كمك", "کمک هزینه",
    ),
  )

  private val fillerWords = setOf(
    "ثبت", "کن", "بکن", "برام", "برایم", "بزن", "اضافه", "وارد", "کردم", "شد", "دادم", "گرفتم",
    "پرداخت", "خریدم", "دریافت", "واریز", "تومان", "تومن", "ریال", "هزار", "میلیون", "ملیون",
    "میلیارد", "بابت", "برای", "به", "از", "در", "روی", "و", "امروز", "دیروز", "پریروز",
    "مبلغ", "مقدار", "پول", "هزینه", "خرج", "درآمد", "درامد", "یه", "یک", "عدد",
  )

  fun normalizeText(raw: String): String {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
      when {
        ch in persianDigits -> sb.append(('0' + persianDigits.indexOf(ch)))
        ch in arabicDigits -> sb.append(('0' + arabicDigits.indexOf(ch)))
        ch == 'ي' || ch == 'ى' -> sb.append('ی')
        ch == 'ك' -> sb.append('ک')
        ch == '٬' -> sb.append(',')
        ch == '٫' -> sb.append('.')
        ch == '\u200C' -> sb.append(' ')
        else -> sb.append(ch)
      }
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
  }

  /**
   * Parses natural-language Persian text into a transaction draft completely offline.
   */
  fun parseTransaction(rawText: String, appCurrency: String): ParsedTransactionDraft? {
    val normalized = normalizeText(rawText)
    if (normalized.isBlank()) return null

    val amount = extractAmount(normalized, appCurrency) ?: return null
    if (amount <= 0L) return null

    val lower = normalized.lowercase()
    val incomeScore = incomeKeywords.count { it in lower }
    val expenseScore = expenseKeywords.count { it in lower }

    val matchedIncomeCat = findBestCategory(lower, TransactionType.INCOME)
    val matchedExpenseCat = findBestCategory(lower, TransactionType.EXPENSE)

    val type = when {
      incomeScore > expenseScore -> TransactionType.INCOME
      expenseScore > incomeScore -> TransactionType.EXPENSE
      matchedIncomeCat != null && matchedExpenseCat == null -> TransactionType.INCOME
      else -> TransactionType.EXPENSE
    }

    val category = if (type == TransactionType.INCOME) {
      matchedIncomeCat ?: TransactionCategory.OTHER_INCOME
    } else {
      matchedExpenseCat ?: TransactionCategory.OTHER_EXPENSE
    }

    val title = extractCleanTitle(normalized, category)
    val noteParts = mutableListOf<String>()
    when {
      "پریروز" in lower -> noteParts += "مربوط به پریروز"
      "دیروز" in lower -> noteParts += "مربوط به دیروز"
    }
    val textHasRial = "ریال" in lower
    val textHasToman = "تومان" in lower || "تومن" in lower
    if (textHasRial && appCurrency == "تومان") {
      noteParts += "تبدیل از ریال به تومان"
    } else if (textHasToman && appCurrency == "ریال") {
      noteParts += "تبدیل از تومان به ریال"
    }
    noteParts += "ثبت هوشمند آفلاین"

    return ParsedTransactionDraft(
      type = type,
      amount = amount,
      title = title,
      category = category,
      note = noteParts.joinToString(" • "),
    )
  }

  /**
   * Returns true if the message looks like a transaction entry rather than a general analytics question.
   */
  fun looksLikeTransactionCommand(rawText: String): Boolean {
    val norm = normalizeText(rawText)
    val lower = norm.lowercase()
    val questionMarkers = listOf("؟", "?", "تحلیل", "گزارش", "وضعیت", "چطور", "چقدر", "پیش‌بینی", "پیشبینی", "صرفه‌جویی", "مقایسه", "روند", "وام", "درصد", "محاسبه", "بدهی", "چک", "انبار", "خلاصه", "تراز", "پیشنهاد", "برنامه")
    if (questionMarkers.any { it in lower }) return false
    val hasAmount = extractAmount(norm, "تومان") != null
    val explicitVerb = listOf("ثبت", "خریدم", "پرداختم", "دادم", "گرفتم", "واریز", "تومان", "تومن", "ریال", "هزار", "میلیون", "ملیون").any { it in lower }
    return hasAmount && explicitVerb
  }

  fun extractAmount(normalized: String, appCurrency: String): Long? {
    val lower = normalized.lowercase()
    var total = 0.0
    var found = false

    // 1. Match compound number/word + scale phrases: e.g. "2.5 میلیون", "500 هزار", "1 میلیارد"
    val scalePattern = Regex("""(\d+(?:[.,/]\d+)?)\s*(میلیارد|میلیون|ملیون|هزار|تومان|تومن|ریال)?""")
    val matches = scalePattern.findAll(lower).toList()

    if (matches.isNotEmpty()) {
      var usedCompound = false
      for (m in matches) {
        val numStr = m.groupValues[1].replace(",", "").replace("/", ".")
        val value = numStr.toDoubleOrNull() ?: continue
        val unit = m.groupValues[2]
        when {
          unit == "میلیارد" -> {
            total += value * 1_000_000_000.0
            found = true
            usedCompound = true
          }
          unit == "میلیون" || unit == "ملیون" -> {
            total += value * 1_000_000.0
            found = true
            usedCompound = true
          }
          unit == "هزار" -> {
            total += value * 1_000.0
            found = true
            usedCompound = true
          }
          else -> {
            // Standalone number: if compound already matched (e.g. "2 میلیون و 500" -> treat 500 as 500 thousand)
            if (usedCompound && value < 1000.0) {
              total += value * 1_000.0
            } else if (!found && value >= 1.0) {
              total = value
              found = true
            }
          }
        }
      }
    }

    // 2. Fallback to Persian word multipliers: e.g. "نیم میلیون", "پانصد هزار", "یک میلیون و دویست هزار"
    if (!found) {
      val tokens = lower.split(Regex("[\\s,،]+")).filter { it.isNotBlank() && it != "و" }
      var currentChunk = 0.0
      for (tok in tokens) {
        val numVal = wordNumbers[tok]
        when {
          numVal != null -> currentChunk += numVal
          tok == "میلیارد" -> {
            val base = if (currentChunk > 0) currentChunk else 1.0
            total += base * 1_000_000_000.0
            currentChunk = 0.0
            found = true
          }
          tok == "میلیون" || tok == "ملیون" -> {
            val base = if (currentChunk > 0) currentChunk else 1.0
            total += base * 1_000_000.0
            currentChunk = 0.0
            found = true
          }
          tok == "هزار" -> {
            val base = if (currentChunk > 0) currentChunk else 1.0
            total += base * 1_000.0
            currentChunk = 0.0
            found = true
          }
        }
      }
      if (currentChunk > 0 && found) {
        total += currentChunk * 1_000.0
      }
    }

    if (!found || total <= 0.0) return null

    // Handle unit conversion between Toman & Rial if explicitly specified
    val mentionsRial = "ریال" in lower
    val mentionsToman = "تومان" in lower || "تومن" in lower
    var finalAmount = total
    if (mentionsRial && !mentionsToman && appCurrency == "تومان") {
      finalAmount /= 10.0
    } else if (mentionsToman && !mentionsRial && appCurrency == "ریال") {
      finalAmount *= 10.0
    }

    return finalAmount.roundToLong().takeIf { it > 0L }
  }

  private fun findBestCategory(lower: String, type: TransactionType): TransactionCategory? {
    var best: TransactionCategory? = null
    var bestHits = 0
    for (cat in TransactionCategory.forType(type)) {
      val keywords = categoryKeywords[cat].orEmpty()
      val hits = keywords.count { it in lower }
      if (hits > bestHits) {
        bestHits = hits
        best = cat
      }
    }
    return best
  }

  private fun extractCleanTitle(normalized: String, category: TransactionCategory): String {
    val withoutNumbers = normalized
      .replace(Regex("""\d+(?:[.,/]\d+)?"""), " ")
      .replace(Regex("""[،,.؟?!:؛()]+"""), " ")
    val words = withoutNumbers
      .split(Regex("\\s+"))
      .map { it.trim() }
      .filter { it.length >= 2 && it !in fillerWords && it !in wordNumbers.keys }
    return if (words.isEmpty()) category.labelFa else words.take(4).joinToString(" ")
  }

  /**
   * Offline accounting calculator: loan installment (PMT), percentage/discount/VAT, or arithmetic.
   */
  fun tryEvaluateCalculator(rawText: String, currency: String): OfflineAnalysisReport? {
    val norm = normalizeText(rawText)
    val lower = norm.lowercase()

    // 1. Loan installment calculator (PMT): e.g. "وام 50 میلیون 24 ماه 23 درصد"
    if ("وام" in lower || "قسط" in lower && "درصد" in lower) {
      val principal = extractAmount(norm, currency)
      val monthsMatch = Regex("""(\d+)\s*(ماه|ماهه|قسط)""").find(lower)
      val yearMatch = Regex("""(\d+)\s*(سال|ساله)""").find(lower)
      val rateMatch = Regex("""(\d+(?:[.,]\d+)?)\s*(درصد|%)""").find(lower)
      val months = monthsMatch?.groupValues?.get(1)?.toIntOrNull()
        ?: yearMatch?.groupValues?.get(1)?.toIntOrNull()?.times(12)
      val annualRate = rateMatch?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()

      if (principal != null && months != null && months in 1..600 && annualRate != null && annualRate in 0.0..200.0) {
        val monthlyRate = (annualRate / 100.0) / 12.0
        val payment = if (monthlyRate == 0.0) {
          principal.toDouble() / months
        } else {
          principal * (monthlyRate * (1 + monthlyRate).pow(months)) / ((1 + monthlyRate).pow(months) - 1)
        }
        val monthlyLong = payment.roundToLong()
        val totalPayment = monthlyLong * months
        val totalInterest = (totalPayment - principal).coerceAtLeast(0L)
        return OfflineAnalysisReport(
          title = "محاسبه آفلاین اقساط وام",
          body = buildString {
            appendLine("محاسبه دقیق اقساط وام (فرمول بانکی PMT):")
            appendLine("• مبلغ اصل وام: ${JalaliCalendar.formatAmount(principal, true, currency)}")
            appendLine("• مدت بازپرداخت: ${JalaliCalendar.toPersianDigits(months)} ماه")
            appendLine("• نرخ سود سالانه: ${JalaliCalendar.toPersianDigits(rateMatch.groupValues[1])}٪")
            appendLine("• قسط ماهانه: ${JalaliCalendar.formatAmount(monthlyLong, true, currency)}")
            appendLine("• کل بازپرداخت: ${JalaliCalendar.formatAmount(totalPayment, true, currency)}")
            append("• کل سود پرداختی: ${JalaliCalendar.formatAmount(totalInterest, true, currency)}")
          },
        )
      }
    }

    // 2. Percentage / Discount / VAT calculator: e.g. "تخفیف 20 درصد 5 میلیون" or "مالیات 10 درصد 3000000"
    val pctMatch = Regex("""(\d+(?:[.,]\d+)?)\s*(درصد|%)""").find(lower)
    if (pctMatch != null && ("درصد" in lower || "%" in lower || "تخفیف" in lower || "مالیات" in lower || "ارزش افزوده" in lower)) {
      val percent = pctMatch.groupValues[1].replace(",", ".").toDoubleOrNull()
      val withoutPct = lower.replaceRange(pctMatch.range, " ")
      val baseAmount = extractAmount(withoutPct, currency)
      if (percent != null && baseAmount != null && baseAmount > 0L) {
        val delta = (baseAmount * (percent / 100.0)).roundToLong()
        val body = when {
          "تخفیف" in lower -> buildString {
            appendLine("محاسبه تخفیف:")
            appendLine("• مبلغ اولیه: ${JalaliCalendar.formatAmount(baseAmount, true, currency)}")
            appendLine("• میزان تخفیف (${JalaliCalendar.toPersianDigits(pctMatch.groupValues[1])}٪): ${JalaliCalendar.formatAmount(delta, true, currency)}")
            append("• مبلغ نهایی پس از تخفیف: ${JalaliCalendar.formatAmount((baseAmount - delta).coerceAtLeast(0L), true, currency)}")
          }
          "مالیات" in lower || "ارزش افزوده" in lower -> buildString {
            appendLine("محاسبه مالیات / ارزش افزوده:")
            appendLine("• مبلغ پایه: ${JalaliCalendar.formatAmount(baseAmount, true, currency)}")
            appendLine("• مبلغ مالیات (${JalaliCalendar.toPersianDigits(pctMatch.groupValues[1])}٪): ${JalaliCalendar.formatAmount(delta, true, currency)}")
            append("• مبلغ کل با مالیات: ${JalaliCalendar.formatAmount(baseAmount + delta, true, currency)}")
          }
          else -> buildString {
            appendLine("محاسبه درصد:")
            appendLine("• ${JalaliCalendar.toPersianDigits(pctMatch.groupValues[1])}٪ از ${JalaliCalendar.formatAmount(baseAmount, true, currency)} = ${JalaliCalendar.formatAmount(delta, true, currency)}")
            appendLine("• با افزایش: ${JalaliCalendar.formatAmount(baseAmount + delta, true, currency)}")
            append("• با کاهش: ${JalaliCalendar.formatAmount((baseAmount - delta).coerceAtLeast(0L), true, currency)}")
          }
        }
        return OfflineAnalysisReport(title = "محاسبه‌گر آفلاین حسابداری", body = body)
      }
    }

    // 3. Direct arithmetic expression: e.g. "250000 * 4 + 120000"
    val expr = norm.replace(",", "").replace("×", "*").replace("÷", "/")
    if (Regex("""^\s*[\d.\s+\-*/()]+\s*$""").matches(expr) && Regex("""[+\-*/]""").containsMatchIn(expr)) {
      val result = SafeArithmeticEvaluator.evaluate(expr)
      if (result != null && result.isFinite()) {
        val rounded = result.roundToLong()
        val formatted = if (kotlin.math.abs(result - rounded) < 0.0001) {
          JalaliCalendar.formatAmount(rounded, true, currency)
        } else {
          JalaliCalendar.toPersianDigits(String.format(java.util.Locale.US, "%.2f", result))
        }
        return OfflineAnalysisReport(
          title = "نتیجه محاسبه",
          body = "نتیجه عبارت:\n${JalaliCalendar.toPersianDigits(norm.trim())} = $formatted",
        )
      }
    }

    return null
  }
}

private object SafeArithmeticEvaluator {
  fun evaluate(expr: String): Double? {
    return runCatching {
      val parser = Parser(expr)
      val value = parser.parseExpression()
      if (!parser.isAtEnd()) null else value
    }.getOrNull()
  }

  private class Parser(private val src: String) {
    private var pos = 0

    fun isAtEnd(): Boolean {
      skipSpaces()
      return pos >= src.length
    }

    private fun skipSpaces() {
      while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun eat(ch: Char): Boolean {
      skipSpaces()
      if (pos < src.length && src[pos] == ch) {
        pos++
        return true
      }
      return false
    }

    fun parseExpression(): Double {
      var x = parseTerm()
      while (true) {
        when {
          eat('+') -> x += parseTerm()
          eat('-') -> x -= parseTerm()
          else -> return x
        }
      }
    }

    private fun parseTerm(): Double {
      var x = parseFactor()
      while (true) {
        when {
          eat('*') -> x *= parseFactor()
          eat('/') -> {
            val d = parseFactor()
            if (d == 0.0) throw ArithmeticException("Divide by zero")
            x /= d
          }
          else -> return x
        }
      }
    }

    private fun parseFactor(): Double {
      if (eat('+')) return parseFactor()
      if (eat('-')) return -parseFactor()
      skipSpaces()
      if (eat('(')) {
        val v = parseExpression()
        if (!eat(')')) throw IllegalArgumentException("Missing ')'")
        return v
      }
      val start = pos
      while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
      if (pos == start) throw IllegalArgumentException("Unexpected char")
      return src.substring(start, pos).toDouble()
    }
  }
}
