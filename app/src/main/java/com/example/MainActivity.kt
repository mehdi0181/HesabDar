package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.OfflineFinancialSnapshot
import com.example.ai.configureAppCheck
import com.example.auth.signOut
import com.example.data.AccountingRepository
import com.example.data.AppModuleId
import com.example.data.AppPreferences
import com.example.data.AppPreferencesState
import com.example.data.BackupExportManager
import com.example.data.CalendarDisplayMode
import com.example.data.ThemeConfig
import com.example.data.ThemePreferences
import com.example.data.local.HesabdarDatabase
import com.example.data.local.LocalAccountingRepository
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.ui.DashboardTab
import com.example.ui.HesabdarViewModel
import com.example.ui.ModulesViewModel
import com.example.ui.components.GlassAtmosphereBackground
import com.example.ui.components.GlassBottomActionBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTabBar
import com.example.ui.components.MonthSwitcherPill
import com.example.ui.screens.BudgetSettingsSheet
import com.example.ui.screens.DailyLogScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.ThemeStudioSheet
import com.example.ui.screens.TransactionEditorSheet
import com.example.ui.screens.modules.AccountingProScreen
import com.example.ui.screens.modules.AccountsScreen
import com.example.ui.screens.modules.AiAssistantScreen
import com.example.ui.screens.modules.BusinessAndInventoryScreen
import com.example.ui.screens.modules.DebtsAndChecksScreen
import com.example.ui.screens.modules.ExportAndSecurityScreen
import com.example.ui.screens.modules.FamilyAndCurrenciesScreen
import com.example.ui.screens.modules.ModuleHubScreen
import com.example.ui.screens.modules.PinLockOverlay
import com.example.ui.screens.modules.SavingsAndGoalsScreen
import com.example.ui.screens.modules.VehicleAndPayrollScreen
import com.example.ui.theme.AppBrightnessMode
import androidx.fragment.app.FragmentActivity
import com.example.ui.theme.HesabdarTheme
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar
import com.example.util.PrintReportHelper
import com.example.util.ReminderNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // REQUIRED: Configure Firebase App Check with launch intent before setContent / ViewModels / any Firebase call.
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      HesabdarRoot()
    }
  }
}

@Composable
fun HesabdarRoot() {
  val context = LocalContext.current
  val themePrefs = remember(context) { ThemePreferences(context) }
  val appPrefs = remember(context) { AppPreferences(context) }
  val themeConfig by themePrefs.themeConfig.collectAsStateWithLifecycle(initialValue = ThemeConfig())
  val appPrefsState by appPrefs.state.collectAsStateWithLifecycle(initialValue = AppPreferencesState())
  val scope = rememberCoroutineScope()

  var showThemeStudio by remember { mutableStateOf(false) }
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var isUnlocked by rememberSaveable { mutableStateOf(false) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val baseDensity = LocalDensity.current
  val scaledDensity = remember(baseDensity, appPrefsState.fontScale) {
    Density(density = baseDensity.density, fontScale = baseDensity.fontScale * appPrefsState.fontScale)
  }

  HesabdarTheme(
    colorTheme = themeConfig.colorTheme,
    brightnessMode = themeConfig.brightnessMode,
    frostLevel = themeConfig.frostLevel,
  ) {
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
      if ((appPrefsState.hasPinLock || appPrefsState.biometricEnabled) && !isUnlocked) {
        PinLockOverlay(
          storedHash = appPrefsState.pinHash,
          biometricEnabled = appPrefsState.biometricEnabled,
          onUnlocked = { isUnlocked = true },
        )
        return@CompositionLocalProvider
      }

      val uid = currentUser?.uid
      val sessionKey = uid ?: "local_guest"

      val modulesVm: ModulesViewModel = viewModel(
        key = "modules_vm",
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val database = HesabdarDatabase.getInstance(app)
            val backupManager = BackupExportManager(app, database.accountingDao(), database.moduleDao())
            ModulesViewModel(database.moduleDao(), backupManager)
          }
        },
      )

      key(sessionKey) {
        val viewModel: HesabdarViewModel = viewModel(
          key = sessionKey,
          factory = viewModelFactory {
            initializer {
              val app = checkNotNull(this[APPLICATION_KEY])
              val database = HesabdarDatabase.getInstance(app)
              val localRepo = LocalAccountingRepository(database.accountingDao())
              val databaseId = app.getString(R.string.firestore_database_id)
              val db = FirebaseFirestore.getInstance(databaseId)
              val cloudRepo = AccountingRepository(db)
              HesabdarViewModel(
                localRepository = localRepo,
                cloudRepository = cloudRepo,
                currentUserId = uid,
              )
            }
          },
        )

        MainAccountingApp(
          viewModel = viewModel,
          modulesVm = modulesVm,
          appPrefs = appPrefs,
          appPrefsState = appPrefsState,
          userEmail = currentUser?.email,
          userDisplayName = currentUser?.displayName,
          themeConfig = themeConfig,
          onQuickToggleBrightness = {
            scope.launch {
              val next = if (themeConfig.brightnessMode == AppBrightnessMode.DARK) {
                AppBrightnessMode.LIGHT
              } else {
                AppBrightnessMode.DARK
              }
              themePrefs.setBrightnessMode(next)
            }
          },
          onOpenThemeStudio = { showThemeStudio = true },
          onAuthStateChanged = { currentUser = Firebase.auth.currentUser },
          onPinUpdated = { isUnlocked = true },
        )
      }

      if (showThemeStudio) {
        ThemeStudioSheet(
          currentConfig = themeConfig,
          onSelectColorTheme = { scope.launch { themePrefs.setColorTheme(it) } },
          onSelectBrightness = { scope.launch { themePrefs.setBrightnessMode(it) } },
          onSelectFrost = { scope.launch { themePrefs.setFrostLevel(it) } },
          onDismiss = { showThemeStudio = false },
        )
      }
    }
  }
}

@Composable
private fun MainAccountingApp(
  viewModel: HesabdarViewModel,
  modulesVm: ModulesViewModel,
  appPrefs: AppPreferences,
  appPrefsState: AppPreferencesState,
  userEmail: String?,
  userDisplayName: String?,
  themeConfig: ThemeConfig,
  onQuickToggleBrightness: () -> Unit,
  onOpenThemeStudio: () -> Unit,
  onAuthStateChanged: () -> Unit,
  onPinUpdated: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
  val settings by viewModel.settingsState.collectAsStateWithLifecycle()
  val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val dailyTypeFilter by viewModel.dailyTypeFilter.collectAsStateWithLifecycle()
  val dailyCategoryFilter by viewModel.dailyCategoryFilter.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
  val localPendingCount by viewModel.localPendingCount.collectAsStateWithLifecycle()
  val stats by viewModel.monthlyStats.collectAsStateWithLifecycle()

  // Module Flows
  val accounts by modulesVm.accounts.collectAsStateWithLifecycle()
  val debts by modulesVm.debts.collectAsStateWithLifecycle()
  val checks by modulesVm.checks.collectAsStateWithLifecycle()
  val installments by modulesVm.installments.collectAsStateWithLifecycle()
  val goals by modulesVm.savingsGoals.collectAsStateWithLifecycle()
  val inventory by modulesVm.inventory.collectAsStateWithLifecycle()
  val invoices by modulesVm.invoices.collectAsStateWithLifecycle()
  val vehicleLogs by modulesVm.vehicleLogs.collectAsStateWithLifecycle()
  val employees by modulesVm.employees.collectAsStateWithLifecycle()
  val journalEntries by modulesVm.journalEntries.collectAsStateWithLifecycle()
  val familyMembers by modulesVm.familyMembers.collectAsStateWithLifecycle()
  val currencies by modulesVm.currencies.collectAsStateWithLifecycle()
  val reminders by modulesVm.reminders.collectAsStateWithLifecycle()
  val customCategories by modulesVm.customCategories.collectAsStateWithLifecycle()

  // Offline Smart Assistant Flows
  val aiMessages by modulesVm.chatMessages.collectAsStateWithLifecycle()
  val aiBusy by modulesVm.aiBusy.collectAsStateWithLifecycle()
  val aiError by modulesVm.aiError.collectAsStateWithLifecycle()
  val aiDraft by modulesVm.parsedDraft.collectAsStateWithLifecycle()

  var activeModule by remember { mutableStateOf<AppModuleId?>(null) }
  var editorType by remember { mutableStateOf<TransactionType?>(null) }
  var editingRecord by remember { mutableStateOf<TransactionRecord?>(null) }
  var showBudgetSheet by remember { mutableStateOf(false) }
  var showSettingsSheet by remember { mutableStateOf(false) }
  var pendingDeleteTx by remember { mutableStateOf<TransactionRecord?>(null) }
  var showSignOutConfirm by remember { mutableStateOf(false) }

  BackHandler(enabled = activeModule == null && activeTab != DashboardTab.DASHBOARD) {
    viewModel.setTab(DashboardTab.DASHBOARD)
  }

  LaunchedEffect(viewModel) {
    viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
  }
  LaunchedEffect(modulesVm) {
    modulesVm.events.collect { snackbarHostState.showSnackbar(it) }
  }

  val useGregorian = appPrefsState.calendarMode == CalendarDisplayMode.GREGORIAN
  val hideAmounts = appPrefsState.hideAmounts

  val badges = remember(accounts, debts, checks, installments, goals, invoices, inventory, vehicleLogs, employees, familyMembers, currencies, journalEntries, reminders) {
    mapOf(
      AppModuleId.ACCOUNTS to accounts.size,
      AppModuleId.DEBTS to debts.count { !it.isSettled },
      AppModuleId.CHECKS to (checks.count { it.status == "PENDING" } + installments.count { it.paidCount < it.totalCount }),
      AppModuleId.GOALS to goals.size,
      AppModuleId.BUSINESS to invoices.size,
      AppModuleId.INVENTORY to inventory.count { it.quantity <= it.minAlertQty },
      AppModuleId.VEHICLE to vehicleLogs.size,
      AppModuleId.PAYROLL to employees.size,
      AppModuleId.FAMILY to familyMembers.size,
      AppModuleId.CURRENCIES to currencies.size,
      AppModuleId.ACCOUNTING_PRO to journalEntries.size,
      AppModuleId.REMINDERS to reminders.count { !it.isDone },
    )
  }

  val allTxForAi = remember(transactionsState) {
    (transactionsState as? UiState.Success)?.data ?: emptyList()
  }

  val offlineSnapshot = remember(
    stats, allTxForAi, settings, accounts, debts, checks, installments, goals,
    inventory, invoices, vehicleLogs, employees, journalEntries, familyMembers, currencies, reminders,
  ) {
    OfflineFinancialSnapshot(
      stats = stats,
      allTransactions = allTxForAi,
      currency = settings.currency,
      monthlyBudget = settings.monthlyBudget,
      accounts = accounts,
      debts = debts,
      checks = checks,
      installments = installments,
      savingsGoals = goals,
      inventory = inventory,
      invoices = invoices,
      vehicleLogs = vehicleLogs,
      employees = employees,
      journalEntries = journalEntries,
      familyMembers = familyMembers,
      currencies = currencies,
      reminders = reminders,
    )
  }

  GlassAtmosphereBackground {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 640.dp)
          .align(Alignment.TopCenter)
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        val currentMod = activeModule
        if (currentMod != null) {
          when (currentMod) {
            AppModuleId.AI_ASSISTANT -> AiAssistantScreen(
              messages = aiMessages,
              isBusy = aiBusy,
              errorMessage = aiError,
              parsedDraft = aiDraft,
              snapshot = offlineSnapshot,
              onAskAi = modulesVm::askAi,
              onParseText = modulesVm::parseNaturalTransaction,
              onEvaluateCalculator = modulesVm::evaluateCalculator,
              onParseInvoiceBitmap = modulesVm::parseInvoiceBitmap,
              onConfirmSaveDraft = { draft ->
                viewModel.saveTransaction(
                  editingId = null,
                  type = draft.type,
                  amount = draft.amount,
                  title = draft.title,
                  category = draft.category,
                  jalaliDate = JalaliCalendar.today(),
                  note = draft.note,
                  onSuccess = { modulesVm.clearParsedDraft() },
                )
              },
              onDismissDraft = modulesVm::clearParsedDraft,
              onDismissError = modulesVm::clearAiError,
              onClearChat = modulesVm::clearChat,
              onShareReport = { text -> modulesVm.shareText("گزارش دستیار حسابدار آفلاین", text) },
              onBack = { activeModule = null },
            )

            AppModuleId.ACCOUNTS -> AccountsScreen(
              accounts = accounts,
              currency = settings.currency,
              hideAmounts = hideAmounts,
              onSaveAccount = modulesVm::saveAccount,
              onAdjustBalance = modulesVm::adjustAccountBalance,
              onTransfer = modulesVm::transferBetweenAccounts,
              onDeleteAccount = modulesVm::deleteAccount,
              onBack = { activeModule = null },
            )

            AppModuleId.DEBTS, AppModuleId.CHECKS -> DebtsAndChecksScreen(
              startInChecksTab = currentMod == AppModuleId.CHECKS,
              debts = debts,
              checks = checks,
              installments = installments,
              currency = settings.currency,
              hideAmounts = hideAmounts,
              useGregorian = useGregorian,
              onSaveDebt = modulesVm::saveDebt,
              onPayDebt = modulesVm::addDebtPayment,
              onSettleDebt = modulesVm::settleDebt,
              onDeleteDebt = modulesVm::deleteDebt,
              onSaveCheck = modulesVm::saveCheck,
              onUpdateCheckStatus = modulesVm::updateCheckStatus,
              onDeleteCheck = modulesVm::deleteCheck,
              onSaveInstallment = modulesVm::saveInstallment,
              onPayInstallment = modulesVm::payInstallment,
              onDeleteInstallment = modulesVm::deleteInstallment,
              onShareReminder = modulesVm::shareText,
              onBack = { activeModule = null },
            )

            AppModuleId.GOALS -> SavingsAndGoalsScreen(
              goals = goals,
              monthlyBudget = settings.monthlyBudget,
              currentMonthExpense = stats.totalExpense,
              averageDailyExpense = stats.averageDailyExpense,
              currency = settings.currency,
              hideAmounts = hideAmounts,
              onSaveGoal = modulesVm::saveGoal,
              onUpdateGoal = modulesVm::updateGoalAmount,
              onDeleteGoal = modulesVm::deleteGoal,
              onOpenBudgetSheet = { showBudgetSheet = true },
              onBack = { activeModule = null },
            )

            AppModuleId.BUSINESS, AppModuleId.INVENTORY -> BusinessAndInventoryScreen(
              startInInventory = currentMod == AppModuleId.INVENTORY,
              invoices = invoices,
              inventory = inventory,
              currency = settings.currency,
              hideAmounts = hideAmounts,
              useGregorian = useGregorian,
              onSaveInvoice = modulesVm::saveInvoice,
              onDeleteInvoice = modulesVm::deleteInvoice,
              onSaveItem = modulesVm::saveInventoryItem,
              onAdjustStock = modulesVm::adjustStock,
              onDeleteItem = modulesVm::deleteInventoryItem,
              onShareText = modulesVm::shareText,
              onBack = { activeModule = null },
            )

            AppModuleId.VEHICLE, AppModuleId.PAYROLL -> VehicleAndPayrollScreen(
              startInPayroll = currentMod == AppModuleId.PAYROLL,
              vehicleLogs = vehicleLogs,
              employees = employees,
              currency = settings.currency,
              hideAmounts = hideAmounts,
              useGregorian = useGregorian,
              onSaveVehicleLog = modulesVm::saveVehicleLog,
              onDeleteVehicleLog = modulesVm::deleteVehicleLog,
              onSaveEmployee = modulesVm::saveEmployee,
              onMarkPaid = modulesVm::markEmployeePaid,
              onDeleteEmployee = modulesVm::deleteEmployee,
              onShareText = modulesVm::shareText,
              onBack = { activeModule = null },
            )

            AppModuleId.FAMILY, AppModuleId.CURRENCIES -> FamilyAndCurrenciesScreen(
              startInCurrencies = currentMod == AppModuleId.CURRENCIES,
              familyMembers = familyMembers,
              currencies = currencies,
              baseCurrency = settings.currency,
              hideAmounts = hideAmounts,
              onSaveFamily = modulesVm::saveFamilyMember,
              onDeleteFamily = modulesVm::deleteFamilyMember,
              onSaveCurrency = modulesVm::saveCurrency,
              onDeleteCurrency = modulesVm::deleteCurrency,
              onBack = { activeModule = null },
            )

            AppModuleId.ACCOUNTING_PRO, AppModuleId.REMINDERS -> {
              val totalAssets = accounts.sumOf { it.balance } +
                debts.filter { it.kind == "CREDIT" && !it.isSettled }.sumOf { it.totalAmount - it.paidAmount } +
                inventory.sumOf { it.buyPrice * it.quantity }
              val totalLiabilities = debts.filter { it.kind == "DEBT" && !it.isSettled }.sumOf { it.totalAmount - it.paidAmount }
              AccountingProScreen(
                startInReminders = currentMod == AppModuleId.REMINDERS,
                journalEntries = journalEntries,
                reminders = reminders,
                totalAssets = totalAssets,
                totalLiabilities = totalLiabilities,
                currency = settings.currency,
                hideAmounts = hideAmounts,
                useGregorian = useGregorian,
                onSaveJournal = modulesVm::saveJournalEntry,
                onToggleReverse = modulesVm::toggleReverseJournal,
                onDeleteJournal = modulesVm::deleteJournalEntry,
                onSaveReminder = modulesVm::saveReminder,
                onToggleReminderDone = modulesVm::toggleReminderDone,
                onDeleteReminder = modulesVm::deleteReminder,
                onBack = { activeModule = null },
              )
            }

            AppModuleId.EXPORT_SECURITY -> ExportAndSecurityScreen(
              prefs = appPrefsState,
              customCategories = customCategories,
              onToggleHideAmounts = { hide -> scope.launch { appPrefs.setHideAmounts(hide) } },
              onToggleBiometric = { enabled ->
                scope.launch {
                  appPrefs.setBiometricEnabled(enabled)
                  onPinUpdated()
                }
              },
              onChangeFontScale = { scale -> scope.launch { appPrefs.setFontScale(scale) } },
              onChangeCalendar = { mode -> scope.launch { appPrefs.setCalendarMode(mode) } },
              onSetPin = { pin ->
                scope.launch {
                  appPrefs.setPin(pin)
                  onPinUpdated()
                }
              },
              onAddCustomCategory = { name, txType ->
                modulesVm.saveCustomCategory(name, txType, 0xFF06B6D4L)
              },
              onDeleteCustomCategory = modulesVm::deleteCustomCategory,
              onExportCsv = {
                val all = (transactionsState as? UiState.Success)?.data.orEmpty()
                modulesVm.shareCsvExport(all, settings.currency)
              },
              onExportPdf = {
                val lines = buildList {
                  add("درآمد ماه: ${JalaliCalendar.formatAmount(stats.totalIncome, true, settings.currency)}")
                  add("هزینه ماه: ${JalaliCalendar.formatAmount(stats.totalExpense, true, settings.currency)}")
                  add("مانده خالص: ${JalaliCalendar.formatAmount(stats.netBalance, true, settings.currency)}")
                  add("مجموع موجودی حساب‌ها: ${JalaliCalendar.formatAmount(accounts.sumOf { it.balance }, true, settings.currency)}")
                  add("--------------------------------")
                  stats.monthTransactions.take(40).forEach { tx ->
                    add("${tx.jalaliDate.formatShort()} | ${tx.parsedType.labelFa} | ${tx.title} | ${JalaliCalendar.formatAmount(tx.amount, true, settings.currency)}")
                  }
                }
                modulesVm.sharePdfReport("گزارش مالی حسابدار - ${selectedMonth.formatMonthYear()}", lines)
              },
              onPrintReport = {
                PrintReportHelper.printTransactionsReport(
                  context = context,
                  title = "گزارش مالی ${selectedMonth.formatMonthYear()}",
                  totalIncome = stats.totalIncome,
                  totalExpense = stats.totalExpense,
                  netBalance = stats.netBalance,
                  currency = settings.currency,
                  transactions = stats.monthTransactions,
                )
              },
              onShareJsonBackup = modulesVm::shareBackupFile,
              onRestoreJson = modulesVm::restoreFromJson,
              onBack = { activeModule = null },
            )
          }
        } else {
          // Glass Header
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "حسابدار",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.onGlassPrimary,
              )
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .clickable { showSettingsSheet = true }
                  .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (viewModel.isCloudMode) Icons.Rounded.CloudDone else Icons.Rounded.PhoneAndroid,
                  contentDescription = null,
                  tint = if (viewModel.isCloudMode) tokens.incomeColor else tokens.onGlassSecondary,
                  modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (viewModel.isCloudMode) {
                    userEmail ?: "همگام‌سازی ابری فعال"
                  } else {
                    "ذخیره محلی • ورود ابری از تنظیمات"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (viewModel.isCloudMode) tokens.incomeColor else tokens.onGlassSecondary,
                  maxLines = 1,
                )
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              IconButton(
                onClick = { scope.launch { appPrefs.setHideAmounts(!hideAmounts) } },
                modifier = Modifier
                  .clip(CircleShape)
                  .background(tokens.glassFillTop)
                  .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.6f), CircleShape)
                  .testTag("toggle_hide_amounts_button"),
              ) {
                Icon(
                  imageVector = if (hideAmounts) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = "مخفی یا نمایش مبالغ",
                  tint = if (hideAmounts) tokens.expenseColor else tokens.onGlassPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }

              IconButton(
                onClick = onQuickToggleBrightness,
                modifier = Modifier
                  .clip(CircleShape)
                  .background(tokens.glassFillTop)
                  .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.6f), CircleShape)
                  .testTag("toggle_brightness_button"),
              ) {
                Icon(
                  imageVector = if (tokens.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                  contentDescription = "تغییر حالت تاریک و روشن",
                  tint = tokens.onGlassPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }

              IconButton(
                onClick = onOpenThemeStudio,
                modifier = Modifier
                  .clip(CircleShape)
                  .background(tokens.glassFillTop)
                  .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.6f), CircleShape)
                  .testTag("theme_studio_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Palette,
                  contentDescription = "تم‌های شیشه‌ای",
                  tint = tokens.primaryAccent,
                  modifier = Modifier.size(20.dp),
                )
              }

              IconButton(
                onClick = { showSettingsSheet = true },
                modifier = Modifier
                  .clip(CircleShape)
                  .background(tokens.glassFillTop)
                  .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.6f), CircleShape)
                  .testTag("settings_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Settings,
                  contentDescription = "تنظیمات و ورود به فضای ابری",
                  tint = tokens.onGlassPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          if (activeTab != DashboardTab.MODULES) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
              contentAlignment = Alignment.Center,
            ) {
              MonthSwitcherPill(
                selectedMonth = selectedMonth,
                onPrevMonth = { viewModel.shiftMonth(-1) },
                onNextMonth = { viewModel.shiftMonth(1) },
                onTapMonth = { viewModel.resetToCurrentMonth() },
                modifier = Modifier.fillMaxWidth(),
              )
            }
            Spacer(Modifier.height(10.dp))
          }

          GlassTabBar(
            activeTab = activeTab,
            onSelectTab = viewModel::setTab,
            modifier = Modifier.padding(horizontal = 16.dp),
          )

          Spacer(Modifier.height(6.dp))

          if (activeTab == DashboardTab.MODULES) {
            ModuleHubScreen(
              prefs = appPrefsState,
              badges = badges,
              onOpenModule = { activeModule = it },
              onToggleModule = { mod, enabled ->
                scope.launch { appPrefs.setModuleEnabled(mod, enabled) }
              },
              onSelectOccupation = { profile ->
                scope.launch { appPrefs.applyOccupationProfile(profile) }
              },
              onEnableAllModules = {
                scope.launch { appPrefs.enableAllModules() }
              },
            )
          } else {
            when (val state = transactionsState) {
              is UiState.Loading -> {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = tokens.primaryAccent)
                    Spacer(Modifier.height(10.dp))
                    Text("در حال بارگذاری اطلاعات مالی...", style = MaterialTheme.typography.bodyMedium, color = tokens.onGlassSecondary)
                  }
                }
              }

              is UiState.Error -> {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  GlassCard(modifier = Modifier.fillMaxWidth(), tintColor = tokens.expenseColor) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                      Text("خطا در بارگذاری اطلاعات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.expenseColor)
                      Spacer(Modifier.height(8.dp))
                      Text(state.message, style = MaterialTheme.typography.bodySmall, color = tokens.onGlassPrimary, textAlign = TextAlign.Center)
                    }
                  }
                }
              }

              is UiState.Success -> {
                AnimatedContent(
                  targetState = activeTab,
                  transitionSpec = {
                    fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
                  },
                  label = "tabContent",
                  modifier = Modifier.weight(1f),
                ) { tab ->
                  when (tab) {
                    DashboardTab.DASHBOARD -> DashboardScreen(
                      stats = stats,
                      settings = settings,
                      hideAmounts = hideAmounts,
                      onEditTransaction = { tx ->
                        editingRecord = tx
                        editorType = tx.parsedType
                      },
                      onDeleteTransaction = { pendingDeleteTx = it },
                      onSeeAllDaily = { viewModel.setTab(DashboardTab.DAILY) },
                      onOpenBudgetSettings = { showBudgetSheet = true },
                    )

                    DashboardTab.DAILY -> DailyLogScreen(
                      stats = stats,
                      settings = settings,
                      searchQuery = searchQuery,
                      typeFilter = dailyTypeFilter,
                      categoryFilter = dailyCategoryFilter,
                      hideAmounts = hideAmounts,
                      onSearchChange = viewModel::setSearchQuery,
                      onTypeFilterChange = viewModel::setDailyTypeFilter,
                      onCategoryFilterChange = viewModel::setDailyCategoryFilter,
                      onEditTransaction = { tx ->
                        editingRecord = tx
                        editorType = tx.parsedType
                      },
                      onDeleteTransaction = { pendingDeleteTx = it },
                    )

                    DashboardTab.REPORTS -> ReportsScreen(
                      stats = stats,
                      settings = settings,
                      hideAmounts = hideAmounts,
                      onSelectCategoryForDaily = { cat ->
                        viewModel.setDailyTypeFilter(cat.txType)
                        viewModel.setDailyCategoryFilter(cat)
                        viewModel.setTab(DashboardTab.DAILY)
                      },
                      onOpenBudgetSettings = { showBudgetSheet = true },
                    )

                    DashboardTab.MODULES -> Unit
                  }
                }
              }
            }
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
      )

      if (activeModule == null) {
        GlassBottomActionBar(
          onIncomeClick = {
            editingRecord = null
            editorType = TransactionType.INCOME
          },
          onExpenseClick = {
            editingRecord = null
            editorType = TransactionType.EXPENSE
          },
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .widthIn(max = 640.dp),
        )
      }
    }
  }

  if (showSettingsSheet) {
    SettingsSheet(
      userEmail = userEmail,
      userDisplayName = userDisplayName,
      localPendingCount = localPendingCount,
      isSyncing = isSyncing,
      themeConfig = themeConfig,
      userSettings = settings,
      onCurrencyChange = { unit -> viewModel.updateCurrency(unit) },
      onSignInSuccess = {
        showSettingsSheet = false
        onAuthStateChanged()
      },
      onSyncNow = { viewModel.syncLocalDataToCloud() },
      onSignOutClick = {
        showSettingsSheet = false
        showSignOutConfirm = true
      },
      onOpenThemeStudio = onOpenThemeStudio,
      onOpenBudgetSettings = { showBudgetSheet = true },
      onDismiss = { showSettingsSheet = false },
    )
  }

  val currentEditorType = editorType
  if (currentEditorType != null) {
    TransactionEditorSheet(
      initialType = currentEditorType,
      editingRecord = editingRecord,
      currency = settings.currency,
      isSaving = isSaving,
      onDismiss = {
        editorType = null
        editingRecord = null
      },
      onSave = { id, type, amount, title, category, date, note ->
        viewModel.saveTransaction(
          editingId = id,
          type = type,
          amount = amount,
          title = title,
          category = category,
          jalaliDate = date,
          note = note,
          onSuccess = {
            editorType = null
            editingRecord = null
          },
        )
      },
      onDelete = editingRecord?.let { rec ->
        { _ ->
          editorType = null
          editingRecord = null
          pendingDeleteTx = rec
        }
      },
      customCategories = customCategories,
      onCreateRecurringReminder = { recTitle, recAmount ->
        val nextDue = System.currentTimeMillis() + 30L * 86_400_000L
        modulesVm.saveReminder(recTitle, recAmount, nextDue, "تکرارشونده ماهانه")
        ReminderNotificationHelper.scheduleReminder(
          context = context,
          requestCode = (nextDue % 100000L).toInt(),
          triggerAtMillis = nextDue,
          title = "یادآور تراکنش ماهانه: $recTitle",
          body = "مبلغ: ${JalaliCalendar.formatAmount(recAmount, true, settings.currency)}",
        )
      },
    )
  }

  if (showBudgetSheet) {
    BudgetSettingsSheet(
      settings = settings,
      isSaving = isSaving,
      onSave = { budget, currency ->
        viewModel.saveSettings(budget, currency) { showBudgetSheet = false }
      },
      onDismiss = { showBudgetSheet = false },
    )
  }

  val toDelete = pendingDeleteTx
  if (toDelete != null) {
    AlertDialog(
      onDismissRequest = { pendingDeleteTx = null },
      containerColor = tokens.glassStrongFill,
      titleContentColor = tokens.onGlassPrimary,
      textContentColor = tokens.onGlassSecondary,
      title = { Text("حذف تراکنش", fontWeight = FontWeight.Bold) },
      text = { Text("آیا از حذف «${toDelete.title}» مطمئن هستید؟") },
      confirmButton = {
        TextButton(
          onClick = {
            pendingDeleteTx = null
            viewModel.deleteTransaction(toDelete.id)
          },
          modifier = Modifier.testTag("confirm_delete_button"),
        ) {
          Text("حذف", color = tokens.expenseColor, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteTx = null }) {
          Text("انصراف", color = tokens.onGlassPrimary)
        }
      },
    )
  }

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showSignOutConfirm = false },
      containerColor = tokens.glassStrongFill,
      titleContentColor = tokens.onGlassPrimary,
      textContentColor = tokens.onGlassSecondary,
      title = { Text("خروج از حساب ایمیل", fontWeight = FontWeight.Bold) },
      text = {
        Text("با خروج از حساب گوگل، برنامه به حالت ذخیره محلی برمی‌گردد. اطلاعات ابری شما در ایمیلتان محفوظ می‌ماند.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            showSignOutConfirm = false
            signOut(credentialManager, scope, onSignOutComplete = onAuthStateChanged)
          },
          modifier = Modifier.testTag("confirm_sign_out_button"),
        ) {
          Text("خروج", color = tokens.expenseColor, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutConfirm = false }) {
          Text("انصراف", color = tokens.onGlassPrimary)
        }
      },
    )
  }
}
