package com.example.ai

import com.example.util.JalaliCalendar
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object OfflineAccountingEngine {

  private const val DAY_MS = 86_400_000L

  fun computeHealthScore(s: OfflineFinancialSnapshot): Int {
    var score = 50
    val stats = s.stats

    if (stats.totalIncome > 0L) {
      val savingsRate = stats.savingsRatePercent
      score += when {
        savingsRate >= 30 -> 25
        savingsRate >= 20 -> 18
        savingsRate >= 10 -> 10
        savingsRate >= 0 -> 2
        else -> -18
      }
    } else if (stats.totalExpense > 0L) {
      score -= 10
    }

    if (s.monthlyBudget > 0L) {
      val ratio = stats.totalExpense.toFloat() / s.monthlyBudget.toFloat()
      score += when {
        ratio <= 0.75f -> 15
        ratio <= 1.0f -> 8
        ratio <= 1.2f -> -8
        else -> -18
      }
    }

    val totalLiquidity = s.accounts.sumOf { it.balance }
    val unpaidDebt = s.debts.filter { !it.isSettled && it.kind == "DEBT" }
      .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
    if (totalLiquidity > 0L || unpaidDebt > 0L) {
      if (unpaidDebt == 0L) score += 8
      else if (totalLiquidity >= unpaidDebt) score += 5
      else score -= 8
    }

    val now = System.currentTimeMillis()
    val overdueChecks = s.checks.count { it.status == "PENDING" && it.direction == "ISSUED" && it.dueDateMillis < now }
    val bouncedChecks = s.checks.count { it.status == "BOUNCED" }
    score -= (overdueChecks * 5 + bouncedChecks * 8)

    val lowStockCount = s.inventory.count { it.quantity <= it.minAlertQty }
    if (lowStockCount > 0) score -= (lowStockCount.coerceAtMost(3) * 2)

    return score.coerceIn(5, 100)
  }

  fun answer(prompt: String, s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val norm = OfflineTransactionParser.normalizeText(prompt)
    val lower = norm.lowercase()

    // 1. Check inline accounting calculator (loans, discounts, VAT, math)
    OfflineTransactionParser.tryEvaluateCalculator(norm, s.currency)?.let { return it }

    // 2. Check if user is entering a transaction right inside chat
    if (OfflineTransactionParser.looksLikeTransactionCommand(norm)) {
      val draft = OfflineTransactionParser.parseTransaction(norm, s.currency)
      if (draft != null) {
        return OfflineAnalysisReport(
          title = "تشخیص تراکنش (آفلاین)",
          body = buildString {
            appendLine("این تراکنش از متن شما استخراج شد:")
            appendLine("• نوع: ${draft.type.labelFa}")
            appendLine("• عنوان: ${draft.title}")
            appendLine("• دسته‌بندی: ${draft.category.labelFa}")
            appendLine("• مبلغ: ${JalaliCalendar.formatAmount(draft.amount, true, s.currency)}")
            append("برای ثبت قطعی در دفترچه، روی دکمه «ذخیره تراکنش» در کارت بالا بزنید.")
          },
          extractedDraft = draft,
        )
      }
    }

    // 3. Route by accounting & analytics intent
    return when {
      anyOf(lower, "سلام", "درود", "راهنما", "کمک", "چه کاری", "چیکار", "قابلیت") -> buildHelpReport()

      anyOf(lower, "پیش‌بینی", "پیشبینی", "پیش بینی", "آینده", "ماه آینده", "ماه بعد", "سقف") ->
        buildForecastReport(s)

      anyOf(lower, "صرفه‌جویی", "صرفه جویی", "کاهش خرج", "کجا", "بیشترین", "دسته", "خرج ها", "هزینه ها", "هزینه‌های") ->
        buildSavingsAndSpendingReport(s)

      anyOf(lower, "۵۰/۳۰/۲۰", "50/30/20", "پس‌انداز", "پس انداز", "صندوق", "هدف", "برنامه ریزی", "برنامه‌ریزی") ->
        buildGoalsAndBudgetPlanReport(s)

      anyOf(lower, "بدهی", "بدهکار", "طلب", "طلبکار", "قرض", "تسویه") ->
        buildDebtsReport(s)

      anyOf(lower, "چک", "قسط", "اقساط", "سررسید", "معوق", "یادآور") ->
        buildChecksAndInstallmentsReport(s)

      anyOf(lower, "انبار", "کالا", "موجودی کالا", "کمبود", "فاکتور", "فروش", "مغازه", "فروشگاه", "پرفروش") ->
        buildBusinessAndInventoryReport(s)

      anyOf(lower, "حساب", "بانک", "نقد", "کارت", "ارز", "دلار", "یورو", "طلا", "دارایی", "خالص دارایی") ->
        buildLiquidityAndNetWorthReport(s)

      anyOf(lower, "خودرو", "ماشین", "تاکسی", "بنزین", "سوخت", "سرویس", "کیلومتر") ->
        buildVehicleReport(s)

      anyOf(lower, "کارمند", "پرسنل", "فیش", "اضافه کاری", "پاداش پرسنل", "دستمزد کارمند") ->
        buildPayrollReport(s)

      anyOf(lower, "خانواده", "خانوادگی", "اعضا", "تقسیم هزینه", "سهم اعضا") ->
        buildFamilyReport(s)

      anyOf(lower, "سند", "دوبل", "دفتر کل", "بستانکار", "تراز آزمایشی", "ترازنامه") ->
        buildJournalTrialBalanceReport(s)

      anyOf(lower, "روند", "مقایسه", "ماه قبل", "۶ ماه", "6 ماه", "تغییر", "نمودار") ->
        buildTrendComparisonReport(s)

      else -> buildComprehensiveSummaryReport(s)
    }
  }

  fun buildComprehensiveSummaryReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val st = s.stats
    val c = s.currency
    val score = computeHealthScore(s)
    val healthLabel = when {
      score >= 80 -> "عالی"
      score >= 65 -> "خوب"
      score >= 45 -> "متعادل (نیازمند توجه)"
      else -> "هشدار (نیاز به اصلاح بودجه)"
    }
    val topCat = st.expenseByCategory.firstOrNull()
    val totalCash = s.accounts.sumOf { it.balance }
    val unpaidDebt = s.debts.filter { !it.isSettled && it.kind == "DEBT" }
      .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
    val unpaidCredit = s.debts.filter { !it.isSettled && it.kind == "CREDIT" }
      .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
    val pendingChecks = s.checks.count { it.status == "PENDING" }
    val lowStock = s.inventory.count { it.quantity <= it.minAlertQty }

    val body = buildString {
      appendLine("گزارش جامع حسابداری (${st.selectedMonth.formatMonthYear()}):")
      appendLine("امتیاز سلامت مالی: ${JalaliCalendar.toPersianDigits(score)} از ۱۰۰ ($healthLabel)")
      appendLine("")
      appendLine("• درآمد ماه: ${JalaliCalendar.formatAmount(st.totalIncome, true, c)}")
      appendLine("• هزینه ماه: ${JalaliCalendar.formatAmount(st.totalExpense, true, c)}")
      appendLine("• سود/زیان خالص ماه: ${JalaliCalendar.formatAmount(st.netBalance, true, c)}")
      appendLine("• نرخ پس‌انداز: ${JalaliCalendar.toPersianDigits(st.savingsRatePercent)}٪")
      appendLine("• میانگین خرج روزانه: ${JalaliCalendar.formatAmount(st.averageDailyExpense, true, c)}")
      if (topCat != null) {
        appendLine("• بیشترین خرج: ${topCat.category.labelFa} (${JalaliCalendar.formatAmount(topCat.total, true, c)} • ${JalaliCalendar.toPersianDigits(topCat.percentage.roundToInt())}٪)")
      }
      if (s.monthlyBudget > 0L) {
        val pct = ((st.totalExpense * 100f) / s.monthlyBudget).roundToInt()
        val remain = s.monthlyBudget - st.totalExpense
        appendLine("• مصرف بودجه ماهانه: ${JalaliCalendar.toPersianDigits(pct)}٪ (${if (remain >= 0) "باقی‌مانده" else "اضافه‌خرج"}: ${JalaliCalendar.formatAmount(abs(remain), true, c)})")
      }
      appendLine("")
      appendLine("وضعیت تعهدات و دارایی‌ها:")
      appendLine("• موجودی حساب‌ها: ${JalaliCalendar.formatAmount(totalCash, true, c)} (${JalaliCalendar.toPersianDigits(s.accounts.size)} حساب)")
      if (unpaidDebt > 0L || unpaidCredit > 0L) {
        appendLine("• بدهی تسویه‌نشده: ${JalaliCalendar.formatAmount(unpaidDebt, true, c)} | طلب: ${JalaliCalendar.formatAmount(unpaidCredit, true, c)}")
      }
      if (pendingChecks > 0) {
        appendLine("• چک‌های در انتظار: ${JalaliCalendar.toPersianDigits(pendingChecks)} فقره")
      }
      if (lowStock > 0) {
        appendLine("• هشدار کمبود کالا در انبار: ${JalaliCalendar.toPersianDigits(lowStock)} قلم")
      }
      appendLine("")
      appendLine("پیشنهاد هوشمند:")
      append(
        when {
          st.totalExpense > st.totalIncome && st.totalIncome > 0L ->
            "هزینه‌های این ماه از درآمد بیشتر است. روی دسته «${topCat?.category?.labelFa ?: "سایر"}» تمرکز کنید و خریدهای غیرضروری را ۱۵٪ کاهش دهید."
          s.monthlyBudget > 0L && st.totalExpense > s.monthlyBudget ->
            "از سقف بودجه ماهانه عبور کرده‌اید. بهتر است برای روزهای باقی‌مانده فقط هزینه‌های ضروری را ثبت کنید."
          st.savingsRatePercent >= 20 ->
            "نرخ پس‌انداز شما عالی است! می‌توانید مازاد نقدینگی را به صندوق‌های هدف پس‌انداز منتقل کنید."
          st.totalIncome == 0L && st.totalExpense == 0L ->
            "برای شروع تحلیل دقیق‌تر، چند تراکنش درآمد یا هزینه در بخش روزانه یا تب «ثبت و محاسبه» وارد کنید."
          else ->
            "روند مالی متعادل است؛ تلاش کنید نرخ پس‌انداز را به حداقل ۲۰٪ درآمد برسانید."
        },
      )
    }

    return OfflineAnalysisReport(
      title = "تحلیل جامع مالی",
      body = body,
      healthScore = score,
    )
  }

  fun buildSavingsAndSpendingReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val st = s.stats
    val c = s.currency
    if (st.expenseByCategory.isEmpty()) {
      return OfflineAnalysisReport(
        title = "تحلیل هزینه‌ها",
        body = "در ماه ${st.selectedMonth.formatMonthYear()} هنوز هزینه‌ای ثبت نشده است تا تحلیل دسته‌بندی انجام شود.",
      )
    }

    val top3 = st.expenseByCategory.take(3)
    val potentialSaving = top3.sumOf { (it.total * 0.12).roundToLong() }
    val largestTx = st.monthTransactions
      .filter { it.parsedType == com.example.data.model.TransactionType.EXPENSE }
      .maxByOrNull { it.amount }
    val avgTx = st.monthTransactions
      .filter { it.parsedType == com.example.data.model.TransactionType.EXPENSE }
      .let { list -> if (list.isEmpty()) 0L else list.sumOf { it.amount } / list.size }
    val outliers = st.monthTransactions.filter {
      it.parsedType == com.example.data.model.TransactionType.EXPENSE && avgTx > 0L && it.amount >= avgTx * 2.2
    }.sortedByDescending { it.amount }.take(3)

    val body = buildString {
      appendLine("تحلیل دقیق هزینه‌ها و فرصت‌های صرفه‌جویی:")
      appendLine("کل هزینه ماه: ${JalaliCalendar.formatAmount(st.totalExpense, true, c)}")
      appendLine("")
      appendLine("بیشترین دسته‌های خرج:")
      st.expenseByCategory.take(5).forEachIndexed { idx, cat ->
        val cut12 = (cat.total * 0.12).roundToLong()
        appendLine("${JalaliCalendar.toPersianDigits(idx + 1)}. ${cat.category.labelFa}: ${JalaliCalendar.formatAmount(cat.total, true, c)} (${JalaliCalendar.toPersianDigits(cat.percentage.roundToInt())}٪ • ${JalaliCalendar.toPersianDigits(cat.count)} مورد)")
        if (idx < 3) {
          appendLine("   ↳ با کاهش ۱۲٪ در این دسته: ${JalaliCalendar.formatAmount(cut12, true, c)} صرفه‌جویی")
        }
      }
      if (largestTx != null) {
        appendLine("")
        appendLine("بزرگ‌ترین هزینه ماه: «${largestTx.title}» با مبلغ ${JalaliCalendar.formatAmount(largestTx.amount, true, c)}")
      }
      if (outliers.isNotEmpty()) {
        appendLine("")
        appendLine("تراکنش‌های غیرعادی (بیش از ۲ برابر میانگین):")
        outliers.forEach { tx ->
          appendLine("• ${tx.title}: ${JalaliCalendar.formatAmount(tx.amount, true, c)}")
        }
      }
      appendLine("")
      append("جمع پتانسیل صرفه‌جویی ماهانه (با ۱۲٪ مدیریت روی ۳ دسته اول): ${JalaliCalendar.formatAmount(potentialSaving, true, c)}")
    }
    return OfflineAnalysisReport("تحلیل هزینه و صرفه‌جویی", body)
  }

  fun buildForecastReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val st = s.stats
    val c = s.currency
    val today = JalaliCalendar.today()
    val daysInMonth = JalaliCalendar.daysInMonth(st.selectedMonth.year, st.selectedMonth.month)
    val isCurrentMonth = st.selectedMonth.year == today.year && st.selectedMonth.month == today.month
    val elapsedDays = if (isCurrentMonth) today.day.coerceIn(1, daysInMonth) else daysInMonth
    val remainingDays = (daysInMonth - elapsedDays).coerceAtLeast(0)

    val runRateProjection = if (elapsedDays > 0 && st.totalExpense > 0L) {
      ((st.totalExpense.toDouble() / elapsedDays) * daysInMonth).roundToLong()
    } else 0L

    val histExpenses = st.sixMonthComparison.map { it.expense }.filter { it > 0L }
    val histAvg = if (histExpenses.isNotEmpty()) histExpenses.sum() / histExpenses.size else st.totalExpense
    val nextMonthForecast = when {
      histExpenses.size >= 2 && runRateProjection > 0L -> ((histAvg * 0.6) + (runRateProjection * 0.4)).roundToLong()
      histExpenses.isNotEmpty() -> histAvg
      else -> runRateProjection
    }

    val safeDaily = if (s.monthlyBudget > 0L && remainingDays > 0) {
      ((s.monthlyBudget - st.totalExpense).coerceAtLeast(0L)) / remainingDays
    } else 0L

    val body = buildString {
      appendLine("پیش‌بینی هزینه و پایش بودجه:")
      appendLine("• هزینه فعلی ماه (${JalaliCalendar.toPersianDigits(elapsedDays)} روز گذشته): ${JalaliCalendar.formatAmount(st.totalExpense, true, c)}")
      appendLine("• برآورد پایان این ماه با سرعت فعلی: ${JalaliCalendar.formatAmount(runRateProjection, true, c)}")
      if (histExpenses.isNotEmpty()) {
        appendLine("• میانگین ماهانه اخیر (${JalaliCalendar.toPersianDigits(histExpenses.size)} ماه): ${JalaliCalendar.formatAmount(histAvg, true, c)}")
      }
      appendLine("• پیش‌بینی هزینه ماه آینده: ${JalaliCalendar.formatAmount(nextMonthForecast, true, c)}")
      if (s.monthlyBudget > 0L) {
        appendLine("")
        appendLine("تحلیل سقف بودجه ماهانه (${JalaliCalendar.formatAmount(s.monthlyBudget, true, c)}):")
        if (runRateProjection > s.monthlyBudget) {
          val excess = runRateProjection - s.monthlyBudget
          appendLine("هشدار: با روند فعلی حدود ${JalaliCalendar.formatAmount(excess, true, c)} از بودجه فراتر خواهید رفت.")
        } else {
          appendLine("عالی: طبق برآورد فعلی در محدوده بودجه باقی می‌مانید.")
        }
        if (isCurrentMonth && remainingDays > 0) {
          append("سقف خرج مجاز روزانه در ${JalaliCalendar.toPersianDigits(remainingDays)} روز باقی‌مانده: ${JalaliCalendar.formatAmount(safeDaily, true, c)}")
        }
      } else {
        appendLine("")
        append("پیشنهاد: برای کنترل دقیق‌تر، یک سقف بودجه ماهانه حدود ${JalaliCalendar.formatAmount((nextMonthForecast * 0.95).roundToLong(), true, c)} تنظیم کنید.")
      }
    }

    return OfflineAnalysisReport("پیش‌بینی و پایش بودجه", body)
  }

  fun buildGoalsAndBudgetPlanReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val st = s.stats
    val c = s.currency
    val baseIncome = if (st.totalIncome > 0L) st.totalIncome else {
      st.sixMonthComparison.map { it.income }.filter { it > 0L }.average().takeIf { !it.isNaN() }?.roundToLong() ?: 0L
    }
    val surplus = (st.totalIncome - st.totalExpense).coerceAtLeast(0L)

    val body = buildString {
      appendLine("برنامه‌ریزی پس‌انداز و بودجه‌بندی ۵۰/۳۰/۲۰:")
      if (baseIncome > 0L) {
        appendLine("بر مبنای درآمد ${JalaliCalendar.formatAmount(baseIncome, true, c)}:")
        appendLine("• ۵۰٪ نیازهای ضروری (مسکن، خوراک، قبوض): ${JalaliCalendar.formatAmount((baseIncome * 0.50).roundToLong(), true, c)}")
        appendLine("• ۳۰٪ خواسته‌ها (خرید، تفریح، سبک زندگی): ${JalaliCalendar.formatAmount((baseIncome * 0.30).roundToLong(), true, c)}")
        appendLine("• ۲۰٪ پس‌انداز و سرمایه‌گذاری: ${JalaliCalendar.formatAmount((baseIncome * 0.20).roundToLong(), true, c)}")
      } else {
        appendLine("هنوز درآمدی ثبت نشده است تا تقسیم ۵۰/۳۰/۲۰ محاسبه شود.")
      }

      appendLine("")
      if (s.savingsGoals.isEmpty()) {
        append("صندوق پس‌اندازی تعریف نشده است. می‌توانید در بخش «پس‌انداز و بودجه» هدف جدید بسازید.")
      } else {
        appendLine("وضعیت صندوق‌های پس‌انداز (${JalaliCalendar.toPersianDigits(s.savingsGoals.size)} هدف):")
        val monthlyContribution = if (surplus > 0L) surplus else (baseIncome * 0.20).roundToLong()
        s.savingsGoals.forEach { goal ->
          val pct = if (goal.targetAmount > 0L) ((goal.currentAmount * 100f) / goal.targetAmount).roundToInt().coerceIn(0, 100) else 0
          val remain = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0L)
          val etaMonths = if (remain > 0L && monthlyContribution > 0L) {
            kotlin.math.ceil(remain.toDouble() / monthlyContribution.toDouble()).toInt()
          } else null
          appendLine("• ${goal.title}: ${JalaliCalendar.toPersianDigits(pct)}٪ تکمیل (باقی‌مانده: ${JalaliCalendar.formatAmount(remain, true, c)})")
          if (etaMonths != null) {
            appendLine("  ↳ تخمین رسیدن به هدف با پس‌انداز فعلی: حدود ${JalaliCalendar.toPersianDigits(etaMonths)} ماه")
          }
        }
      }
    }
    return OfflineAnalysisReport("برنامه پس‌انداز و ۵۰/۳۰/۲۰", body)
  }

  fun buildDebtsReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    val now = System.currentTimeMillis()
    val openDebts = s.debts.filter { !it.isSettled && it.kind == "DEBT" }
    val openCredits = s.debts.filter { !it.isSettled && it.kind == "CREDIT" }
    val debtSum = openDebts.sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
    val creditSum = openCredits.sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
    val netPos = creditSum - debtSum
    val overdueDebts = openDebts.filter { it.dueDateMillis in 1..now }

    val body = buildString {
      appendLine("گزارش تحلیلی بدهکاری و طلبکاری:")
      appendLine("• کل بدهی‌های تسویه‌نشده: ${JalaliCalendar.formatAmount(debtSum, true, c)} (${JalaliCalendar.toPersianDigits(openDebts.size)} مورد)")
      appendLine("• کل طلب‌های تسویه‌نشده: ${JalaliCalendar.formatAmount(creditSum, true, c)} (${JalaliCalendar.toPersianDigits(openCredits.size)} مورد)")
      appendLine("• تراز خالص (طلب − بدهی): ${JalaliCalendar.formatAmount(netPos, true, c)}")
      if (overdueDebts.isNotEmpty()) {
        appendLine("")
        appendLine("هشدار بدهی‌های سررسیدگذشته (${JalaliCalendar.toPersianDigits(overdueDebts.size)} مورد):")
        overdueDebts.take(5).forEach { d ->
          val rem = (d.totalAmount - d.paidAmount).coerceAtLeast(0L)
          appendLine("• ${d.partyName}: ${JalaliCalendar.formatAmount(rem, true, c)}")
        }
      }
      if (openDebts.isNotEmpty()) {
        appendLine("")
        appendLine("بیشترین بدهی‌ها:")
        openDebts.sortedByDescending { it.totalAmount - it.paidAmount }.take(3).forEach { d ->
          appendLine("• ${d.partyName}: ${JalaliCalendar.formatAmount((d.totalAmount - d.paidAmount).coerceAtLeast(0L), true, c)}")
        }
      }
      if (openCredits.isNotEmpty()) {
        appendLine("")
        appendLine("بیشترین طلب‌ها:")
        openCredits.sortedByDescending { it.totalAmount - it.paidAmount }.take(3).forEach { d ->
          appendLine("• ${d.partyName}: ${JalaliCalendar.formatAmount((d.totalAmount - d.paidAmount).coerceAtLeast(0L), true, c)}")
        }
      }
      if (openDebts.isEmpty() && openCredits.isEmpty()) {
        append("\nهمه حساب‌های بدهکاری و طلبکاری شما تسویه شده است یا موردی ثبت نشده.")
      }
    }
    return OfflineAnalysisReport("گزارش بدهکاری و طلبکاری", body)
  }

  fun buildChecksAndInstallmentsReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    val now = System.currentTimeMillis()
    val twoWeeks = now + 14L * DAY_MS

    val pendingReceived = s.checks.filter { it.status == "PENDING" && it.direction == "RECEIVED" }
    val pendingIssued = s.checks.filter { it.status == "PENDING" && it.direction == "ISSUED" }
    val upcomingChecks = s.checks.filter { it.status == "PENDING" && it.dueDateMillis in now..twoWeeks }
    val overdueChecks = s.checks.filter { it.status == "PENDING" && it.dueDateMillis < now }

    val activeInst = s.installments.filter { it.paidCount < it.totalCount }
    val remainingInstPayable = activeInst.filter { it.direction == "PAYABLE" }
      .sumOf { (it.totalCount - it.paidCount).toLong() * it.installmentAmount }
    val remainingInstReceivable = activeInst.filter { it.direction == "RECEIVABLE" }
      .sumOf { (it.totalCount - it.paidCount).toLong() * it.installmentAmount }
    val overdueInst = activeInst.filter { it.nextDueDateMillis < now }

    val pendingReminders = s.reminders.count { !it.isDone }

    val body = buildString {
      appendLine("گزارش چک‌ها، اقساط و سررسیدها:")
      appendLine("• چک‌های دریافتی در انتظار: ${JalaliCalendar.toPersianDigits(pendingReceived.size)} فقره (${JalaliCalendar.formatAmount(pendingReceived.sumOf { it.amount }, true, c)})")
      appendLine("• چک‌های پرداختی در انتظار: ${JalaliCalendar.toPersianDigits(pendingIssued.size)} فقره (${JalaliCalendar.formatAmount(pendingIssued.sumOf { it.amount }, true, c)})")
      if (overdueChecks.isNotEmpty()) {
        appendLine("هشدار: ${JalaliCalendar.toPersianDigits(overdueChecks.size)} چک از سررسید گذشته است!")
      }
      if (upcomingChecks.isNotEmpty()) {
        appendLine("چک‌های نزدیک به سررسید (۱۴ روز آینده):")
        upcomingChecks.sortedBy { it.dueDateMillis }.take(5).forEach { chk ->
          val dir = if (chk.direction == "RECEIVED") "دریافتی" else "پرداختی"
          appendLine("• $dir - ${chk.partyName} (${chk.bankName}): ${JalaliCalendar.formatAmount(chk.amount, true, c)}")
        }
      }
      appendLine("")
      appendLine("اقساط فعال (${JalaliCalendar.toPersianDigits(activeInst.size)} مورد):")
      appendLine("• مانده اقساط پرداختی: ${JalaliCalendar.formatAmount(remainingInstPayable, true, c)}")
      appendLine("• مانده اقساط دریافتی: ${JalaliCalendar.formatAmount(remainingInstReceivable, true, c)}")
      if (overdueInst.isNotEmpty()) {
        appendLine("• اقساط عقب‌افتاده: ${JalaliCalendar.toPersianDigits(overdueInst.size)} مورد")
      }
      if (pendingReminders > 0) {
        append("\nیادآورهای باز: ${JalaliCalendar.toPersianDigits(pendingReminders)} مورد")
      }
    }
    return OfflineAnalysisReport("گزارش چک و اقساط", body)
  }

  fun buildBusinessAndInventoryReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    val sales = s.invoices.filter { it.invoiceType == "SALE" }.sumOf { it.total }
    val saleReturns = s.invoices.filter { it.invoiceType == "RETURN_SALE" }.sumOf { it.total }
    val purchases = s.invoices.filter { it.invoiceType == "PURCHASE" }.sumOf { it.total }
    val purchaseReturns = s.invoices.filter { it.invoiceType == "RETURN_PURCHASE" }.sumOf { it.total }
    val netSales = (sales - saleReturns).coerceAtLeast(0L)
    val netPurchases = (purchases - purchaseReturns).coerceAtLeast(0L)
    val totalDiscounts = s.invoices.sumOf { it.discount }
    val totalTax = s.invoices.sumOf { it.tax }
    val grossProfit = netSales - netPurchases

    val stockBuyValue = s.inventory.sumOf { it.buyPrice * it.quantity }
    val stockSellValue = s.inventory.sumOf { it.sellPrice * it.quantity }
    val potentialProfit = (stockSellValue - stockBuyValue).coerceAtLeast(0L)
    val lowStock = s.inventory.filter { it.quantity in 1..it.minAlertQty }
    val outOfStock = s.inventory.filter { it.quantity <= 0 }
    val topSold = s.inventory.sortedByDescending { it.soldCount }.filter { it.soldCount > 0 }.take(3)

    val body = buildString {
      appendLine("تحلیل کسب‌وکار، فاکتورها و انبار:")
      appendLine("• فروش خالص (با کسر مرجوعی): ${JalaliCalendar.formatAmount(netSales, true, c)}")
      appendLine("• خرید خالص: ${JalaliCalendar.formatAmount(netPurchases, true, c)}")
      appendLine("• سود ناخالص فاکتورها: ${JalaliCalendar.formatAmount(grossProfit, true, c)}")
      if (totalDiscounts > 0L || totalTax > 0L) {
        appendLine("• جمع تخفیف: ${JalaliCalendar.formatAmount(totalDiscounts, true, c)} | جمع مالیات: ${JalaliCalendar.formatAmount(totalTax, true, c)}")
      }
      appendLine("")
      appendLine("وضعیت انبار (${JalaliCalendar.toPersianDigits(s.inventory.size)} کالا):")
      appendLine("• ارزش خرید موجودی انبار: ${JalaliCalendar.formatAmount(stockBuyValue, true, c)}")
      appendLine("• ارزش فروش موجودی انبار: ${JalaliCalendar.formatAmount(stockSellValue, true, c)}")
      appendLine("• سود بالقوه انبار: ${JalaliCalendar.formatAmount(potentialProfit, true, c)}")
      if (outOfStock.isNotEmpty()) {
        appendLine("• کالای تمام‌شده (${JalaliCalendar.toPersianDigits(outOfStock.size)} مورد): ${outOfStock.take(4).joinToString("، ") { it.name }}")
      }
      if (lowStock.isNotEmpty()) {
        appendLine("• کمبود موجودی (${JalaliCalendar.toPersianDigits(lowStock.size)} مورد): ${lowStock.take(4).joinToString("، ") { "${it.name} (${JalaliCalendar.toPersianDigits(it.quantity)})" }}")
      }
      if (topSold.isNotEmpty()) {
        appendLine("• پرفروش‌ترین‌ها: ${topSold.joinToString("، ") { "${it.name} (${JalaliCalendar.toPersianDigits(it.soldCount)} فروش)" }}")
      }
    }
    return OfflineAnalysisReport("گزارش فروش و انبار", body)
  }

  fun buildLiquidityAndNetWorthReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    val cashSum = s.accounts.filter { it.type == "CASH" }.sumOf { it.balance }
    val bankSum = s.accounts.filter { it.type == "BANK" }.sumOf { it.balance }
    val walletSum = s.accounts.filter { it.type == "WALLET" }.sumOf { it.balance }
    val accountsTotal = cashSum + bankSum + walletSum
    val fxValue = s.currencies.sumOf { (it.balance * it.rateToBase).roundToLong() }
    val stockValue = s.inventory.sumOf { it.buyPrice * it.quantity }
    val credits = s.debts.filter { !it.isSettled && it.kind == "CREDIT" }
      .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
    val debts = s.debts.filter { !it.isSettled && it.kind == "DEBT" }
      .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
    val netWorth = accountsTotal + fxValue + stockValue + credits - debts

    val body = buildString {
      appendLine("تحلیل نقدینگی، حساب‌ها و خالص دارایی:")
      appendLine("• موجودی نقد: ${JalaliCalendar.formatAmount(cashSum, true, c)}")
      appendLine("• موجودی بانک‌ها: ${JalaliCalendar.formatAmount(bankSum, true, c)}")
      appendLine("• کیف پول‌های دیجیتال: ${JalaliCalendar.formatAmount(walletSum, true, c)}")
      appendLine("• جمع حساب‌ها: ${JalaliCalendar.formatAmount(accountsTotal, true, c)}")
      if (fxValue > 0L) {
        appendLine("• معادل کیف پول‌های ارزی/طلا: ${JalaliCalendar.formatAmount(fxValue, true, c)}")
      }
      if (stockValue > 0L) {
        appendLine("• ارزش موجودی انبار: ${JalaliCalendar.formatAmount(stockValue, true, c)}")
      }
      appendLine("• طلب‌های باز: +${JalaliCalendar.formatAmount(credits, true, c)}")
      appendLine("• بدهی‌های باز: −${JalaliCalendar.formatAmount(debts, true, c)}")
      appendLine("")
      append("برآورد خالص دارایی (Net Worth): ${JalaliCalendar.formatAmount(netWorth, true, c)}")
    }
    return OfflineAnalysisReport("گزارش نقدینگی و خالص دارایی", body)
  }

  fun buildTrendComparisonReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    val points = s.stats.sixMonthComparison
    if (points.size < 2) {
      return OfflineAnalysisReport("مقایسه و روند ماهانه", "برای مقایسه روند، اطلاعات بیشتری در ماه‌های مختلف لازم است.")
    }
    val curr = points.last()
    val prev = points[points.size - 2]
    val expChange = if (prev.expense > 0L) (((curr.expense - prev.expense) * 100f) / prev.expense).roundToInt() else null
    val incChange = if (prev.income > 0L) (((curr.income - prev.income) * 100f) / prev.income).roundToInt() else null

    val body = buildString {
      appendLine("مقایسه روند مالی ۶ ماه اخیر:")
      if (expChange != null) {
        val dir = if (expChange >= 0) "افزایش" else "کاهش"
        appendLine("• هزینه نسبت به ${prev.label}: ${JalaliCalendar.toPersianDigits(abs(expChange))}٪ $dir")
      }
      if (incChange != null) {
        val dir = if (incChange >= 0) "افزایش" else "کاهش"
        appendLine("• درآمد نسبت به ${prev.label}: ${JalaliCalendar.toPersianDigits(abs(incChange))}٪ $dir")
      }
      appendLine("")
      points.forEach { p ->
        appendLine("• ${p.label}: درآمد ${JalaliCalendar.formatAmount(p.income, true, c)} | هزینه ${JalaliCalendar.formatAmount(p.expense, true, c)}")
      }
    }
    return OfflineAnalysisReport("مقایسه روند ماهانه", body)
  }

  fun buildVehicleReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    if (s.vehicleLogs.isEmpty()) {
      return OfflineAnalysisReport("گزارش خودرو", "هنوز گزارشی در ماژول خودرو و رانندگان ثبت نشده است.")
    }
    val income = s.vehicleLogs.filter { it.logType == "INCOME" }.sumOf { it.amount }
    val expense = s.vehicleLogs.filter { it.logType != "INCOME" }.sumOf { it.amount }
    val maxKm = s.vehicleLogs.maxOfOrNull { it.odometerKm } ?: 0
    val dueService = s.vehicleLogs.filter { it.nextServiceKm > 0 && it.nextServiceKm <= maxKm + 500 }

    val body = buildString {
      appendLine("گزارش سود و زیان خودرو / رانندگان:")
      appendLine("• درآمد ثبت‌شده: ${JalaliCalendar.formatAmount(income, true, c)}")
      appendLine("• هزینه سوخت و نگهداری: ${JalaliCalendar.formatAmount(expense, true, c)}")
      appendLine("• سود خالص خودرو: ${JalaliCalendar.formatAmount(income - expense, true, c)}")
      if (dueService.isNotEmpty()) {
        appendLine("هشدار: موعد سرویس دوره‌ای خودرو نزدیک یا گذشته است (کیلومتر فعلی: ${JalaliCalendar.toPersianDigits(maxKm)}).")
      }
    }
    return OfflineAnalysisReport("تحلیل خودرو و رانندگان", body)
  }

  fun buildPayrollReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    if (s.employees.isEmpty()) {
      return OfflineAnalysisReport("گزارش حقوق و دستمزد", "هنوز کارمندی در بخش حقوق و کارمندان ثبت نشده است.")
    }
    val totalPayroll = s.employees.sumOf {
      (it.baseSalary + it.overtimePay + it.bonus - it.deductions - it.advance).coerceAtLeast(0L)
    }
    val body = buildString {
      appendLine("خلاصه حقوق و دستمزد (${JalaliCalendar.toPersianDigits(s.employees.size)} نفر):")
      appendLine("• جمع خالص پرداختی ماهانه: ${JalaliCalendar.formatAmount(totalPayroll, true, c)}")
      s.employees.take(5).forEach { e ->
        val net = (e.baseSalary + e.overtimePay + e.bonus - e.deductions - e.advance).coerceAtLeast(0L)
        appendLine("• ${e.fullName} (${e.role}): ${JalaliCalendar.formatAmount(net, true, c)}")
      }
    }
    return OfflineAnalysisReport("گزارش حقوق و دستمزد", body)
  }

  fun buildFamilyReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    if (s.familyMembers.isEmpty()) {
      return OfflineAnalysisReport("گزارش خانوادگی", "هنوز عضوی در بخش حسابداری خانوادگی ثبت نشده است.")
    }
    val totalInc = s.familyMembers.sumOf { it.monthlyIncome }
    val totalExp = s.familyMembers.sumOf { it.monthlyExpense }
    val body = buildString {
      appendLine("تحلیل حسابداری خانوادگی:")
      appendLine("• جمع درآمد خانواده: ${JalaliCalendar.formatAmount(totalInc, true, c)}")
      appendLine("• جمع هزینه خانواده: ${JalaliCalendar.formatAmount(totalExp, true, c)}")
      appendLine("• مانده مشترک: ${JalaliCalendar.formatAmount(totalInc - totalExp, true, c)}")
      s.familyMembers.forEach { m ->
        val shareAmount = (totalExp * (m.sharePercent / 100.0)).roundToLong()
        appendLine("• ${m.name} (${JalaliCalendar.toPersianDigits(m.sharePercent)}٪): سهم هزینه ${JalaliCalendar.formatAmount(shareAmount, true, c)}")
      }
    }
    return OfflineAnalysisReport("تحلیل حسابداری خانوادگی", body)
  }

  fun buildJournalTrialBalanceReport(s: OfflineFinancialSnapshot): OfflineAnalysisReport {
    val c = s.currency
    val active = s.journalEntries.filter { !it.isReversed }
    val reversedCount = s.journalEntries.count { it.isReversed }
    val totalAmount = active.sumOf { it.amount }
    val byDebit = active.groupBy { it.debitAccount }.mapValues { (_, list) -> list.sumOf { it.amount } }
    val byCredit = active.groupBy { it.creditAccount }.mapValues { (_, list) -> list.sumOf { it.amount } }

    val body = buildString {
      appendLine("تراز آزمایشی اسناد دوبل:")
      appendLine("• تعداد اسناد فعال: ${JalaliCalendar.toPersianDigits(active.size)} (ابطالی: ${JalaliCalendar.toPersianDigits(reversedCount)})")
      appendLine("• گردش کل بدهکار و بستانکار: ${JalaliCalendar.formatAmount(totalAmount, true, c)} (متوازن ✓)")
      if (byDebit.isNotEmpty()) {
        appendLine("• بیشترین سرفصل بدهکار: ${byDebit.maxByOrNull { it.value }?.let { "${it.key} (${JalaliCalendar.formatAmount(it.value, true, c)})" }}")
      }
      if (byCredit.isNotEmpty()) {
        appendLine("• بیشترین سرفصل بستانکار: ${byCredit.maxByOrNull { it.value }?.let { "${it.key} (${JalaliCalendar.formatAmount(it.value, true, c)})" }}")
      }
    }
    return OfflineAnalysisReport("تراز آزمایشی و دفتر کل", body)
  }

  fun buildHelpReport(): OfflineAnalysisReport = OfflineAnalysisReport(
    title = "راهنمای دستیار حسابدار آفلاین",
    body = buildString {
      appendLine("من ۱۰۰٪ آفلاین و بدون نیاز به اینترنت روی داده‌های واقعی شما کار می‌کنم:")
      appendLine("• تحلیل جامع: «وضعیت مالی من چطوره؟»")
      appendLine("• صرفه‌جویی: «کجا می‌تونم صرفه‌جویی کنم؟»")
      appendLine("• پیش‌بینی و بودجه: «خرج ماه بعد را پیش‌بینی کن»")
      appendLine("• پس‌انداز و اهداف: «برنامه ۵۰/۳۰/۲۰ بده»")
      appendLine("• بدهی/طلب و چک: «گزارش بدهی و چک‌ها»")
      appendLine("• فروشگاه و انبار: «گزارش انبار و فروش»")
      appendLine("• خودرو، حقوق، خانواده، تراز آزمایشی اسناد دوبل")
      appendLine("• ثبت مستقیم تراکنش: «۳۵۰ هزار خرید سوپرمارکت»")
      append("• محاسبه‌گر: «وام ۵۰ میلیون ۲۴ ماه ۲۳ درصد» یا «تخفیف ۱۵ درصد ۲ میلیون» یا «250000*4»")
    },
  )

  private fun anyOf(text: String, vararg keywords: String): Boolean =
    keywords.any { it in text }
}
