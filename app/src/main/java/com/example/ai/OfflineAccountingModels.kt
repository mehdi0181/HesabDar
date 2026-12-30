package com.example.ai

import com.example.data.local.AccountEntity
import com.example.data.local.CheckEntity
import com.example.data.local.CurrencyWalletEntity
import com.example.data.local.DebtEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.VehicleLogEntity
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionType
import com.example.ui.MonthlyDashboardStats

data class ParsedTransactionDraft(
  val type: TransactionType,
  val amount: Long,
  val title: String,
  val category: TransactionCategory,
  val note: String,
)

data class OfflineFinancialSnapshot(
  val stats: MonthlyDashboardStats,
  val allTransactions: List<TransactionRecord>,
  val currency: String,
  val monthlyBudget: Long,
  val accounts: List<AccountEntity>,
  val debts: List<DebtEntity>,
  val checks: List<CheckEntity>,
  val installments: List<InstallmentEntity>,
  val savingsGoals: List<SavingsGoalEntity>,
  val inventory: List<InventoryItemEntity>,
  val invoices: List<InvoiceEntity>,
  val vehicleLogs: List<VehicleLogEntity>,
  val employees: List<EmployeeEntity>,
  val journalEntries: List<JournalEntryEntity>,
  val familyMembers: List<FamilyMemberEntity>,
  val currencies: List<CurrencyWalletEntity>,
  val reminders: List<ReminderEntity>,
)

data class OfflineAnalysisReport(
  val title: String,
  val body: String,
  val healthScore: Int? = null,
  val extractedDraft: ParsedTransactionDraft? = null,
)
