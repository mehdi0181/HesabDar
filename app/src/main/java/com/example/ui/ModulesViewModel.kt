package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FinancialAiService
import com.example.ai.OfflineAnalysisReport
import com.example.ai.OfflineFinancialSnapshot
import com.example.ai.ParsedTransactionDraft
import com.example.data.BackupExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.local.AccountEntity
import com.example.data.local.CheckEntity
import com.example.data.local.CurrencyWalletEntity
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.ModuleDao
import com.example.data.local.ReminderEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.VehicleLogEntity
import com.example.data.model.TransactionRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class AiChatMessage(
  val id: String = UUID.randomUUID().toString(),
  val isUser: Boolean,
  val text: String,
)

class ModulesViewModel(
  private val dao: ModuleDao,
  private val backupManager: BackupExportManager,
  private val aiService: FinancialAiService = FinancialAiService(),
) : ViewModel() {

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val events: SharedFlow<String> = _events.asSharedFlow()

  val accounts: StateFlow<List<AccountEntity>> = dao.observeAccounts()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val debts: StateFlow<List<DebtEntity>> = dao.observeDebts()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val checks: StateFlow<List<CheckEntity>> = dao.observeChecks()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val installments: StateFlow<List<InstallmentEntity>> = dao.observeInstallments()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val savingsGoals: StateFlow<List<SavingsGoalEntity>> = dao.observeSavingsGoals()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val inventory: StateFlow<List<InventoryItemEntity>> = dao.observeInventory()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val invoices: StateFlow<List<InvoiceEntity>> = dao.observeInvoices()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val vehicleLogs: StateFlow<List<VehicleLogEntity>> = dao.observeVehicleLogs()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val employees: StateFlow<List<EmployeeEntity>> = dao.observeEmployees()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val journalEntries: StateFlow<List<JournalEntryEntity>> = dao.observeJournalEntries()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val familyMembers: StateFlow<List<FamilyMemberEntity>> = dao.observeFamilyMembers()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val currencies: StateFlow<List<CurrencyWalletEntity>> = dao.observeCurrencies()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val reminders: StateFlow<List<ReminderEntity>> = dao.observeReminders()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  val customCategories: StateFlow<List<CustomCategoryEntity>> = dao.observeCustomCategories()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

  // AI Assistant State
  private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
  val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

  private val _aiStreamingText = MutableStateFlow<String?>(null)
  val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

  private val _aiBusy = MutableStateFlow(false)
  val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

  private val _aiError = MutableStateFlow<String?>(null)
  val aiError: StateFlow<String?> = _aiError.asStateFlow()

  private val _parsedDraft = MutableStateFlow<ParsedTransactionDraft?>(null)
  val parsedDraft: StateFlow<ParsedTransactionDraft?> = _parsedDraft.asStateFlow()

  // --- Accounts ---
  fun saveAccount(name: String, type: String, bankName: String, cardLast4: String, balance: Long, currency: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      dao.upsertAccount(
        AccountEntity(
          id = UUID.randomUUID().toString(),
          name = name.trim(),
          type = type,
          bankName = bankName.trim(),
          cardLast4 = cardLast4.trim().take(4),
          balance = balance,
          currency = currency,
          updatedAtMillis = System.currentTimeMillis(),
        ),
      )
      _events.tryEmit("حساب «${name.trim()}» ثبت شد")
    }
  }

  fun adjustAccountBalance(account: AccountEntity, delta: Long) {
    viewModelScope.launch {
      dao.upsertAccount(
        account.copy(balance = account.balance + delta, updatedAtMillis = System.currentTimeMillis()),
      )
      _events.tryEmit("موجودی «${account.name}» به‌روز شد")
    }
  }

  fun transferBetweenAccounts(from: AccountEntity, to: AccountEntity, amount: Long) {
    if (from.id == to.id || amount <= 0L) return
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      dao.upsertAccount(from.copy(balance = from.balance - amount, updatedAtMillis = now))
      dao.upsertAccount(to.copy(balance = to.balance + amount, updatedAtMillis = now))
      _events.tryEmit("انتقال وجه انجام شد")
    }
  }

  fun deleteAccount(id: String) { viewModelScope.launch { dao.deleteAccount(id) } }

  // --- Debts & Credits ---
  fun saveDebt(
    partyName: String,
    phone: String,
    kind: String,
    totalAmount: Long,
    dueDateMillis: Long,
    guarantee: String,
    note: String,
  ) {
    if (partyName.isBlank() || totalAmount <= 0L) return
    viewModelScope.launch {
      dao.upsertDebt(
        DebtEntity(
          id = UUID.randomUUID().toString(),
          partyName = partyName.trim(),
          phone = phone.trim(),
          kind = kind,
          totalAmount = totalAmount,
          dueDateMillis = dueDateMillis,
          guarantee = guarantee.trim(),
          note = note.trim(),
        ),
      )
      _events.tryEmit("بدهی/طلب برای «${partyName.trim()}» ثبت شد")
    }
  }

  fun addDebtPayment(debt: DebtEntity, amount: Long) {
    if (amount <= 0L) return
    viewModelScope.launch {
      val newPaid = (debt.paidAmount + amount).coerceAtMost(debt.totalAmount)
      val settled = newPaid >= debt.totalAmount
      dao.upsertDebt(debt.copy(paidAmount = newPaid, isSettled = settled))
      _events.tryEmit(if (settled) "تسویه کامل انجام شد" else "پرداخت مرحله‌ای ثبت شد")
    }
  }

  fun settleDebt(debt: DebtEntity) {
    viewModelScope.launch {
      dao.upsertDebt(debt.copy(paidAmount = debt.totalAmount, isSettled = true))
      _events.tryEmit("تسویه کامل «${debt.partyName}» انجام شد")
    }
  }

  fun deleteDebt(id: String) { viewModelScope.launch { dao.deleteDebt(id) } }

  // --- Checks & Installments ---
  fun saveCheck(
    direction: String,
    partyName: String,
    bankName: String,
    checkNumber: String,
    amount: Long,
    dueDateMillis: Long,
    note: String,
  ) {
    if (partyName.isBlank() || amount <= 0L) return
    viewModelScope.launch {
      dao.upsertCheck(
        CheckEntity(
          id = UUID.randomUUID().toString(),
          direction = direction,
          partyName = partyName.trim(),
          bankName = bankName.trim(),
          checkNumber = checkNumber.trim(),
          amount = amount,
          dueDateMillis = dueDateMillis,
          status = "PENDING",
          note = note.trim(),
        ),
      )
      _events.tryEmit("چک ثبت شد")
    }
  }

  fun updateCheckStatus(check: CheckEntity, status: String) {
    viewModelScope.launch {
      dao.upsertCheck(check.copy(status = status))
      _events.tryEmit("وضعیت چک به‌روز شد")
    }
  }

  fun deleteCheck(id: String) { viewModelScope.launch { dao.deleteCheck(id) } }

  fun saveInstallment(
    title: String,
    partyName: String,
    direction: String,
    installmentAmount: Long,
    totalCount: Int,
    nextDueDateMillis: Long,
    note: String,
  ) {
    if (title.isBlank() || installmentAmount <= 0L || totalCount <= 0) return
    viewModelScope.launch {
      dao.upsertInstallment(
        InstallmentEntity(
          id = UUID.randomUUID().toString(),
          title = title.trim(),
          partyName = partyName.trim(),
          direction = direction,
          installmentAmount = installmentAmount,
          totalCount = totalCount,
          nextDueDateMillis = nextDueDateMillis,
          note = note.trim(),
        ),
      )
      _events.tryEmit("اقساط «${title.trim()}» ثبت شد")
    }
  }

  fun payInstallment(item: InstallmentEntity) {
    if (item.paidCount >= item.totalCount) return
    viewModelScope.launch {
      val nextDue = item.nextDueDateMillis + 30L * 24 * 60 * 60 * 1000
      dao.upsertInstallment(item.copy(paidCount = item.paidCount + 1, nextDueDateMillis = nextDue))
      _events.tryEmit("یک قسط پرداخت شد")
    }
  }

  fun deleteInstallment(id: String) { viewModelScope.launch { dao.deleteInstallment(id) } }

  // --- Savings Goals ---
  fun saveGoal(title: String, targetAmount: Long, currentAmount: Long, colorHex: Long, note: String) {
    if (title.isBlank() || targetAmount <= 0L) return
    viewModelScope.launch {
      dao.upsertSavingsGoal(
        SavingsGoalEntity(
          id = UUID.randomUUID().toString(),
          title = title.trim(),
          targetAmount = targetAmount,
          currentAmount = currentAmount.coerceAtLeast(0L),
          colorHex = colorHex,
          note = note.trim(),
        ),
      )
      _events.tryEmit("صندوق پس‌انداز «${title.trim()}» ایجاد شد")
    }
  }

  fun updateGoalAmount(goal: SavingsGoalEntity, delta: Long) {
    viewModelScope.launch {
      val next = (goal.currentAmount + delta).coerceAtLeast(0L)
      dao.upsertSavingsGoal(goal.copy(currentAmount = next))
      _events.tryEmit(if (delta >= 0) "واریز به صندوق انجام شد" else "برداشت از صندوق انجام شد")
    }
  }

  fun deleteGoal(id: String) { viewModelScope.launch { dao.deleteGoalSafe(id) } }

  // --- Inventory ---
  fun saveInventoryItem(
    name: String,
    sku: String,
    barcode: String,
    category: String,
    warehouse: String,
    buyPrice: Long,
    sellPrice: Long,
    quantity: Int,
    minAlertQty: Int,
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      dao.upsertInventoryItem(
        InventoryItemEntity(
          id = UUID.randomUUID().toString(),
          name = name.trim(),
          sku = sku.trim(),
          barcode = barcode.trim(),
          category = category.trim().ifBlank { "عمومی" },
          warehouse = warehouse.trim().ifBlank { "انبار اصلی" },
          buyPrice = buyPrice.coerceAtLeast(0L),
          sellPrice = sellPrice.coerceAtLeast(0L),
          quantity = quantity.coerceAtLeast(0),
          minAlertQty = minAlertQty.coerceAtLeast(0),
          updatedAtMillis = System.currentTimeMillis(),
        ),
      )
      _events.tryEmit("کالا «${name.trim()}» در انبار ثبت شد")
    }
  }

  fun adjustStock(item: InventoryItemEntity, delta: Int, isSale: Boolean = false) {
    viewModelScope.launch {
      val nextQty = (item.quantity + delta).coerceAtLeast(0)
      val nextSold = if (isSale && delta < 0) item.soldCount + (-delta) else item.soldCount
      dao.upsertInventoryItem(
        item.copy(
          quantity = nextQty,
          soldCount = nextSold,
          updatedAtMillis = System.currentTimeMillis(),
        ),
      )
    }
  }

  fun deleteInventoryItem(id: String) { viewModelScope.launch { dao.deleteInventoryItem(id) } }

  // --- Business Invoices ---
  fun saveInvoice(
    invoiceType: String,
    partyName: String,
    storeName: String,
    subtotal: Long,
    discount: Long,
    taxPercent: Double,
    isCredit: Boolean,
    isOfficial: Boolean,
    itemsSummary: String,
  ) {
    if (partyName.isBlank() || subtotal <= 0L) return
    val net = (subtotal - discount).coerceAtLeast(0L)
    val tax = (net * (taxPercent / 100.0)).toLong().coerceAtLeast(0L)
    val total = net + tax
    val number = "F-${(System.currentTimeMillis() % 1000000L).toString().padStart(6, '0')}"
    val partyType = if (invoiceType.contains("PURCHASE")) "SUPPLIER" else "CUSTOMER"
    viewModelScope.launch {
      dao.upsertInvoice(
        InvoiceEntity(
          id = UUID.randomUUID().toString(),
          invoiceNumber = number,
          invoiceType = invoiceType,
          partyName = partyName.trim(),
          partyType = partyType,
          storeName = storeName.trim().ifBlank { "فروشگاه اصلی" },
          subtotal = subtotal,
          discount = discount.coerceAtLeast(0L),
          tax = tax,
          total = total,
          isCredit = isCredit,
          isOfficial = isOfficial,
          itemsSummary = itemsSummary.trim(),
          dateMillis = System.currentTimeMillis(),
        ),
      )
      _events.tryEmit("فاکتور $number ثبت شد")
    }
  }

  fun deleteInvoice(id: String) { viewModelScope.launch { dao.deleteInvoice(id) } }

  // --- Vehicle ---
  fun saveVehicleLog(
    vehicleName: String,
    logType: String,
    amount: Long,
    odometerKm: Int,
    nextServiceKm: Int,
    note: String,
  ) {
    if (amount <= 0L && odometerKm <= 0) return
    viewModelScope.launch {
      dao.upsertVehicleLog(
        VehicleLogEntity(
          id = UUID.randomUUID().toString(),
          vehicleName = vehicleName.trim().ifBlank { "خودرو اصلی" },
          logType = logType,
          amount = amount.coerceAtLeast(0L),
          odometerKm = odometerKm.coerceAtLeast(0),
          nextServiceKm = nextServiceKm.coerceAtLeast(0),
          dateMillis = System.currentTimeMillis(),
          note = note.trim(),
        ),
      )
      _events.tryEmit("گزارش خودرو ثبت شد")
    }
  }

  fun deleteVehicleLog(id: String) { viewModelScope.launch { dao.deleteVehicleLog(id) } }

  // --- Payroll ---
  fun saveEmployee(
    fullName: String,
    role: String,
    baseSalary: Long,
    overtimePay: Long,
    bonus: Long,
    deductions: Long,
    advance: Long,
    leavesCount: Int,
  ) {
    if (fullName.isBlank()) return
    viewModelScope.launch {
      dao.upsertEmployee(
        EmployeeEntity(
          id = UUID.randomUUID().toString(),
          fullName = fullName.trim(),
          role = role.trim().ifBlank { "کارمند" },
          baseSalary = baseSalary.coerceAtLeast(0L),
          overtimePay = overtimePay.coerceAtLeast(0L),
          bonus = bonus.coerceAtLeast(0L),
          deductions = deductions.coerceAtLeast(0L),
          advance = advance.coerceAtLeast(0L),
          leavesCount = leavesCount.coerceAtLeast(0),
        ),
      )
      _events.tryEmit("اطلاعات «${fullName.trim()}» ثبت شد")
    }
  }

  fun markEmployeePaid(emp: EmployeeEntity, monthLabel: String) {
    viewModelScope.launch {
      dao.upsertEmployee(emp.copy(lastPaidMonth = monthLabel))
      _events.tryEmit("پرداخت حقوق «${emp.fullName}» ثبت شد")
    }
  }

  fun deleteEmployee(id: String) { viewModelScope.launch { dao.deleteEmployee(id) } }

  // --- Double-entry Journal ---
  fun saveJournalEntry(
    description: String,
    debitAccount: String,
    creditAccount: String,
    amount: Long,
    costCenter: String,
  ) {
    if (description.isBlank() || debitAccount.isBlank() || creditAccount.isBlank() || amount <= 0L) return
    viewModelScope.launch {
      dao.upsertJournalEntry(
        JournalEntryEntity(
          id = UUID.randomUUID().toString(),
          dateMillis = System.currentTimeMillis(),
          description = description.trim(),
          debitAccount = debitAccount.trim(),
          creditAccount = creditAccount.trim(),
          amount = amount,
          costCenter = costCenter.trim().ifBlank { "عمومی" },
        ),
      )
      _events.tryEmit("سند حسابداری ثبت شد")
    }
  }

  fun toggleReverseJournal(entry: JournalEntryEntity) {
    viewModelScope.launch {
      dao.upsertJournalEntry(entry.copy(isReversed = !entry.isReversed))
      _events.tryEmit("وضعیت اصلاحی سند تغییر کرد")
    }
  }

  fun deleteJournalEntry(id: String) { viewModelScope.launch { dao.deleteJournalEntry(id) } }

  // --- Family ---
  fun saveFamilyMember(name: String, role: String, income: Long, expense: Long, sharePercent: Int) {
    if (name.isBlank()) return
    viewModelScope.launch {
      dao.upsertFamilyMember(
        FamilyMemberEntity(
          id = UUID.randomUUID().toString(),
          name = name.trim(),
          role = role.trim().ifBlank { "عضو خانواده" },
          monthlyIncome = income.coerceAtLeast(0L),
          monthlyExpense = expense.coerceAtLeast(0L),
          sharePercent = sharePercent.coerceIn(0, 100),
        ),
      )
      _events.tryEmit("عضو خانواده اضافه شد")
    }
  }

  fun deleteFamilyMember(id: String) { viewModelScope.launch { dao.deleteFamilyMember(id) } }

  // --- Currencies ---
  fun saveCurrency(code: String, titleFa: String, symbol: String, rateToBase: Double, balance: Double) {
    if (code.isBlank() || rateToBase <= 0.0) return
    viewModelScope.launch {
      dao.upsertCurrency(
        CurrencyWalletEntity(
          id = UUID.randomUUID().toString(),
          code = code.trim().uppercase(),
          titleFa = titleFa.trim().ifBlank { code.uppercase() },
          symbol = symbol.trim().ifBlank { code.uppercase() },
          rateToBase = rateToBase,
          balance = balance.coerceAtLeast(0.0),
        ),
      )
      _events.tryEmit("کیف پول ارزی ثبت شد")
    }
  }

  fun deleteCurrency(id: String) { viewModelScope.launch { dao.deleteCurrency(id) } }

  // --- Reminders ---
  fun saveReminder(title: String, amount: Long, dueDateMillis: Long, category: String) {
    if (title.isBlank()) return
    viewModelScope.launch {
      dao.upsertReminder(
        ReminderEntity(
          id = UUID.randomUUID().toString(),
          title = title.trim(),
          amount = amount.coerceAtLeast(0L),
          dueDateMillis = dueDateMillis,
          category = category.trim().ifBlank { "یادآوری" },
        ),
      )
      _events.tryEmit("یادآور ثبت شد")
    }
  }

  fun toggleReminderDone(reminder: ReminderEntity) {
    viewModelScope.launch { dao.upsertReminder(reminder.copy(isDone = !reminder.isDone)) }
  }

  fun deleteReminder(id: String) { viewModelScope.launch { dao.deleteReminder(id) } }

  // --- Custom Categories ---
  fun saveCustomCategory(name: String, txType: String, colorHex: Long) {
    if (name.isBlank()) return
    viewModelScope.launch {
      dao.upsertCustomCategory(
        CustomCategoryEntity(
          id = UUID.randomUUID().toString(),
          name = name.trim(),
          txType = txType,
          colorHex = colorHex,
        ),
      )
      _events.tryEmit("دسته‌بندی سفارشی ثبت شد")
    }
  }

  fun deleteCustomCategory(id: String) { viewModelScope.launch { dao.deleteCustomCategory(id) } }

  // --- Backup / Export / Share ---
  fun shareText(subject: String, body: String) {
    backupManager.shareText(subject, body)
  }

  fun exportFullBackupJson(onResult: (String) -> Unit) {
    viewModelScope.launch {
      try {
        val json = backupManager.buildFullBackupJson()
        onResult(json)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Backup export failed", e)
        _events.tryEmit("خطا در تهیه نسخه پشتیبان")
      }
    }
  }

  fun shareBackupFile() {
    viewModelScope.launch {
      try {
        val json = backupManager.buildFullBackupJson()
        val file = backupManager.writeCacheExportFile("hesabdar_backup.json", json)
        backupManager.shareFile(file, "application/json", "اشتراک‌گذاری نسخه پشتیبان")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Backup share failed", e)
        _events.tryEmit("خطا در اشتراک‌گذاری فایل پشتیبان")
      }
    }
  }

  fun restoreFromJson(jsonText: String) {
    viewModelScope.launch {
      try {
        val restored = backupManager.restoreFromBackupJson(jsonText)
        _events.tryEmit("بازیابی با موفقیت انجام شد ($restored رکورد)")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Restore failed", e)
        _events.tryEmit("فایل پشتیبان نامعتبر است")
      }
    }
  }

  fun shareCsvExport(transactions: List<TransactionRecord>, currency: String) {
    viewModelScope.launch {
      try {
        val csv = backupManager.buildTransactionsCsv(transactions, currency)
        val file = backupManager.writeCacheExportFile("hesabdar_transactions.csv", csv)
        backupManager.shareFile(file, "text/csv", "خروجی اکسل (CSV)")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "CSV export failed", e)
        _events.tryEmit("خطا در ساخت فایل CSV")
      }
    }
  }

  fun sharePdfReport(title: String, lines: List<String>) {
    viewModelScope.launch {
      try {
        val file = backupManager.createPdfReport(title, lines)
        backupManager.shareFile(file, "application/pdf", "اشتراک‌گذاری گزارش PDF")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "PDF export failed", e)
        _events.tryEmit("خطا در ساخت گزارش PDF")
      }
    }
  }

  // --- 100% Offline Smart Accounting & Analytics Assistant ---
  fun askAi(prompt: String, snapshot: OfflineFinancialSnapshot) {
    val clean = prompt.trim()
    if (clean.isEmpty() || _aiBusy.value) return
    _aiError.value = null
    _chatMessages.value = _chatMessages.value + AiChatMessage(isUser = true, text = clean)
    _aiBusy.value = true

    viewModelScope.launch {
      try {
        val report: OfflineAnalysisReport = withContext(Dispatchers.Default) {
          aiService.analyzeOffline(clean, snapshot)
        }
        _chatMessages.value = _chatMessages.value + AiChatMessage(isUser = false, text = report.body)
        if (report.extractedDraft != null) {
          _parsedDraft.value = report.extractedDraft
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Offline analysis failed", e)
        _aiError.value = "خطا در تحلیل آفلاین اطلاعات"
      } finally {
        _aiBusy.value = false
      }
    }
  }

  fun parseNaturalTransaction(text: String, currency: String) {
    val clean = text.trim()
    if (clean.isEmpty() || _aiBusy.value) return
    _aiError.value = null
    _parsedDraft.value = null
    _aiBusy.value = true

    viewModelScope.launch {
      try {
        val draft = withContext(Dispatchers.Default) {
          aiService.parseTransactionFromText(clean, currency)
        }
        _parsedDraft.value = draft
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _aiError.value = e.localizedMessage ?: "مبلغ معتبری در متن پیدا نشد."
      } finally {
        _aiBusy.value = false
      }
    }
  }

  fun evaluateCalculator(text: String, currency: String) {
    val clean = text.trim()
    if (clean.isEmpty() || _aiBusy.value) return
    _aiError.value = null
    _chatMessages.value = _chatMessages.value + AiChatMessage(isUser = true, text = clean)
    val result = aiService.evaluateCalculator(clean, currency)
    if (result != null) {
      _chatMessages.value = _chatMessages.value + AiChatMessage(isUser = false, text = result.body)
    } else {
      _chatMessages.value = _chatMessages.value + AiChatMessage(
        isUser = false,
        text = "فرمول قابل محاسبه تشخیص داده نشد. مثال:\n• وام ۵۰ میلیون ۲۴ ماه ۲۳ درصد\n• تخفیف ۱۵ درصد ۲ میلیون\n• مالیات ۱۰ درصد ۴ میلیون\n• 250000 * 4 + 50000",
      )
    }
  }

  fun parseInvoiceBitmap(bitmap: Bitmap, currency: String) {
    if (_aiBusy.value) return
    _aiError.value = null
    _parsedDraft.value = null
    _aiBusy.value = true

    viewModelScope.launch {
      try {
        val code = aiService.scanInvoiceBarcodeOffline(bitmap)
        if (code.isNullOrBlank()) {
          _aiError.value = "بارکد یا QR معتبری در تصویر پیدا نشد. در حالت کاملاً آفلاین می‌توانید مبلغ و عنوان فاکتور را مستقیم در کادر بالا بنویسید تا فوراً ثبت شود."
        } else {
          val maybeDraft = runCatching { aiService.parseTransactionFromText(code, currency) }.getOrNull()
          if (maybeDraft != null) {
            _parsedDraft.value = maybeDraft
          } else {
            _chatMessages.value = _chatMessages.value + AiChatMessage(
              isUser = false,
              text = "کد بارکد/QR فاکتور به‌صورت آفلاین خوانده شد:\n$code\nبرای ثبت مبلغ این فاکتور، آن را در بخش «ثبت و محاسبه» وارد کنید.",
            )
            _events.tryEmit("کد فاکتور خوانده شد: $code")
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Offline barcode scan failed", e)
        _aiError.value = "خطا در اسکن آفلاین بارکد فاکتور"
      } finally {
        _aiBusy.value = false
      }
    }
  }

  fun clearChat() {
    _chatMessages.value = emptyList()
    _aiStreamingText.value = null
    _aiError.value = null
  }

  fun clearParsedDraft() {
    _parsedDraft.value = null
  }

  fun clearAiError() {
    _aiError.value = null
  }

  private suspend fun ModuleDao.deleteGoalSafe(id: String) = deleteSavingsGoal(id)

  private companion object {
    const val TAG = "ModulesVM"
    const val STOP_MS = 5000L
  }
}
