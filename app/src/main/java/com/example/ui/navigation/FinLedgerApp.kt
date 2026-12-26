package com.example.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.StackedBarChart
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.StackedBarChart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ExpenseEntry
import com.example.data.ExpenseKind
import com.example.data.ExpenseSubItem
import com.example.data.FinanceRepository
import com.example.data.IncomeEntry
import com.example.data.LocalBackupManager
import com.example.data.MonthBudget
import com.example.data.ParsedBackup
import com.example.data.UiState
import com.example.data.WaterMeterComputedRow
import com.example.data.WaterMetersRepository
import com.example.data.local.FinLedgerDatabase
import com.example.ui.dialogs.AddMeterMonthDialog
import com.example.ui.dialogs.AmountEntryDialog
import com.example.ui.dialogs.ConfirmDeleteDialog
import com.example.ui.dialogs.ConfirmRestoreBackupDialog
import com.example.ui.dialogs.CreateMonthDialog
import com.example.ui.dialogs.ExpenseEditorDialog
import com.example.ui.dialogs.GroupTitleDialog
import com.example.ui.dialogs.IncomeEditorDialog
import com.example.ui.dialogs.LocalBackupDialog
import com.example.ui.dialogs.MergeExpensesDialog
import com.example.ui.dialogs.MeterSettingsDialog
import com.example.ui.dialogs.SubItemEditorDialog
import com.example.ui.dialogs.WeeklyConfigDialog
import com.example.ui.dialogs.WeeklyPurchaseDialog
import com.example.ui.screens.AmountsListGroupScreen
import com.example.ui.screens.ItemizedGroupScreen
import com.example.ui.screens.MonthDashboardScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.screens.WaterMetersScreen
import com.example.ui.screens.WeeklyGroupScreen
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.WaterMetersViewModel
import kotlinx.coroutines.launch

private enum class MainTab { MONTH, SUMMARY, METERS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinLedgerApp() {
    val viewModel: FinanceViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FinLedgerDatabase.getInstance(app)
                FinanceViewModel(FinanceRepository(db))
            }
        }
    )

    val metersViewModel: WaterMetersViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FinLedgerDatabase.getInstance(app)
                WaterMetersViewModel(WaterMetersRepository(db))
            }
        }
    )

    val monthsState by viewModel.monthsState.collectAsStateWithLifecycle()
    val activeMonth by viewModel.activeMonth.collectAsStateWithLifecycle()
    val incomesState by viewModel.incomesState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val activeExpense by viewModel.activeExpense.collectAsStateWithLifecycle()
    val subItemsState by viewModel.subItemsState.collectAsStateWithLifecycle()
    val monthSubItemsByExpense by viewModel.monthSubItemsByExpense.collectAsStateWithLifecycle()

    val meterReadingsState by metersViewModel.readingsState.collectAsStateWithLifecycle()
    val activeMeterRow by metersViewModel.activeRow.collectAsStateWithLifecycle()
    val meterConfig by metersViewModel.config.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(metersViewModel) {
        metersViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.MONTH) }

    // Dialog states
    var showCreateMonthDialog by remember { mutableStateOf(false) }
    var pendingDeleteMonth by remember { mutableStateOf<MonthBudget?>(null) }

    var showIncomeDialog by remember { mutableStateOf(false) }
    var editingIncome by remember { mutableStateOf<IncomeEntry?>(null) }

    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingSimpleExpense by remember { mutableStateOf<ExpenseEntry?>(null) }

    var showSubItemDialog by remember { mutableStateOf(false) }
    var editingSubItem by remember { mutableStateOf<ExpenseSubItem?>(null) }
    var showGroupTitleDialog by remember { mutableStateOf(false) }

    var showWeeklyPurchaseDialog by remember { mutableStateOf(false) }
    var editingWeeklyItem by remember { mutableStateOf<ExpenseSubItem?>(null) }
    var defaultWeeklyNumber by remember { mutableIntStateOf(1) }
    var showWeeklyConfigDialog by remember { mutableStateOf(false) }

    var showAmountEntryDialog by remember { mutableStateOf(false) }
    var editingAmountItem by remember { mutableStateOf<ExpenseSubItem?>(null) }

    var pendingMergeExpenseIds by remember { mutableStateOf<List<String>?>(null) }
    var inlineTargetExpense by remember { mutableStateOf<ExpenseEntry?>(null) }

    var showAddMeterMonthDialog by remember { mutableStateOf(false) }
    var showMeterSettingsDialog by remember { mutableStateOf(false) }
    var pendingDeleteMeterRow by remember { mutableStateOf<WaterMeterComputedRow?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val backupManager = remember(context) {
        val appContext = context.applicationContext
        LocalBackupManager(appContext, FinLedgerDatabase.getInstance(appContext))
    }
    var showBackupDialog by remember { mutableStateOf(false) }
    var isBackupBusy by remember { mutableStateOf(false) }
    var pendingRestoreBackup by remember { mutableStateOf<ParsedBackup?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            isBackupBusy = true
            coroutineScope.launch {
                val res = backupManager.exportToUri(uri)
                isBackupBusy = false
                res.onSuccess {
                    showBackupDialog = false
                    snackbarHostState.showSnackbar("Резервная копия сохранена")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Не удалось сохранить копию")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isBackupBusy = true
            coroutineScope.launch {
                val res = backupManager.readAndValidateBackup(uri)
                isBackupBusy = false
                res.onSuccess { parsed ->
                    showBackupDialog = false
                    pendingRestoreBackup = parsed
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Не удалось прочитать файл копии")
                }
            }
        }
    }

    val existingMonths = (monthsState as? UiState.Success)?.data.orEmpty()
    val existingMeterRows = (meterReadingsState as? UiState.Success)?.data.orEmpty()
    val currentIncomes = (incomesState as? UiState.Success)?.data.orEmpty()
    val currentExpenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val currentSubItems = (subItemsState as? UiState.Success)?.data.orEmpty()

    val openExpense = activeExpense
    val month = activeMonth

    if (openExpense != null && month != null) {
        when (openExpense.expenseKind) {
            ExpenseKind.ITEMIZED -> {
                ItemizedGroupScreen(
                    monthTitle = month.title,
                    expense = openExpense,
                    subItemsState = subItemsState,
                    onBack = { viewModel.closeExpenseDetail() },
                    onEditGroupClick = { showGroupTitleDialog = true },
                    onAddItemClick = {
                        editingSubItem = null
                        showSubItemDialog = true
                    },
                    onEditItemClick = { item ->
                        editingSubItem = item
                        showSubItemDialog = true
                    },
                    onTogglePaid = { item ->
                        viewModel.toggleItemizedPaid(month.id, openExpense.id, item)
                    }
                )
            }

            ExpenseKind.WEEKLY -> {
                WeeklyGroupScreen(
                    monthTitle = month.title,
                    expense = openExpense,
                    subItemsState = subItemsState,
                    onBack = { viewModel.closeExpenseDetail() },
                    onEditConfigClick = { showWeeklyConfigDialog = true },
                    onAddPurchaseClick = { wk ->
                        defaultWeeklyNumber = wk
                        editingWeeklyItem = null
                        showWeeklyPurchaseDialog = true
                    },
                    onEditPurchaseClick = { item ->
                        defaultWeeklyNumber = item.weekNumber.toInt().coerceAtLeast(1)
                        editingWeeklyItem = item
                        showWeeklyPurchaseDialog = true
                    }
                )
            }

            ExpenseKind.AMOUNTS -> {
                AmountsListGroupScreen(
                    monthTitle = month.title,
                    expense = openExpense,
                    subItemsState = subItemsState,
                    onBack = { viewModel.closeExpenseDetail() },
                    onEditGroupClick = { showGroupTitleDialog = true },
                    onQuickAddAmount = { amount ->
                        val nextOrder = (currentSubItems.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                        viewModel.addAmountEntry(month.id, openExpense.id, amount, nextOrder)
                    },
                    onAddDialogClick = {
                        editingAmountItem = null
                        showAmountEntryDialog = true
                    },
                    onEditAmountClick = { item ->
                        editingAmountItem = item
                        showAmountEntryDialog = true
                    },
                    onDeleteAmountClick = { item ->
                        viewModel.deleteAmountEntry(month.id, openExpense.id, item.id)
                    }
                )
            }

            ExpenseKind.SIMPLE -> {
                viewModel.closeExpenseDetail()
            }
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (currentTab) {
                                    MainTab.MONTH -> month?.title ?: stringResource(R.string.app_name)
                                    MainTab.SUMMARY -> "Общий свод"
                                    MainTab.METERS -> stringResource(R.string.meters_title)
                                },
                                style = MaterialTheme.typography.headlineSmall
                            )
                        },
                        actions = {
                            if (currentTab == MainTab.METERS) {
                                IconButton(
                                    onClick = { showMeterSettingsDialog = true },
                                    modifier = Modifier.testTag("meter_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Настройки счётчиков"
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showBackupDialog = true },
                                modifier = Modifier.testTag("open_backup_dialog_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SettingsBackupRestore,
                                    contentDescription = "Резервная копия"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            NavigationBarItem(
                                selected = currentTab == MainTab.MONTH,
                                onClick = { currentTab = MainTab.MONTH },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == MainTab.MONTH) Icons.Rounded.CalendarMonth
                                        else Icons.Outlined.CalendarMonth,
                                        contentDescription = stringResource(R.string.nav_month)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_month)) },
                                modifier = Modifier.testTag("nav_tab_month")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.SUMMARY,
                                onClick = { currentTab = MainTab.SUMMARY },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == MainTab.SUMMARY) Icons.Rounded.StackedBarChart
                                        else Icons.Outlined.StackedBarChart,
                                        contentDescription = stringResource(R.string.nav_summary)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_summary)) },
                                modifier = Modifier.testTag("nav_tab_summary")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.METERS,
                                onClick = { currentTab = MainTab.METERS },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == MainTab.METERS) Icons.Rounded.WaterDrop
                                        else Icons.Outlined.WaterDrop,
                                        contentDescription = stringResource(R.string.nav_meters)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_meters)) },
                                modifier = Modifier.testTag("nav_tab_meters")
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (currentTab == MainTab.MONTH && month != null) {
                        FloatingActionButton(
                            onClick = {
                                editingSimpleExpense = null
                                showExpenseDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_expense_fab")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Добавить расход")
                        }
                    } else if (currentTab == MainTab.SUMMARY) {
                        FloatingActionButton(
                            onClick = { showCreateMonthDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("summary_add_month_fab")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Новый месяц")
                        }
                    } else if (currentTab == MainTab.METERS) {
                        FloatingActionButton(
                            onClick = { showAddMeterMonthDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_meter_month_fab")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Добавить показания")
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail {
                            NavigationRailItem(
                                selected = currentTab == MainTab.MONTH,
                                onClick = { currentTab = MainTab.MONTH },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == MainTab.MONTH) Icons.Rounded.CalendarMonth
                                        else Icons.Outlined.CalendarMonth,
                                        contentDescription = stringResource(R.string.nav_month)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_month)) }
                            )
                            NavigationRailItem(
                                selected = currentTab == MainTab.SUMMARY,
                                onClick = { currentTab = MainTab.SUMMARY },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == MainTab.SUMMARY) Icons.Rounded.StackedBarChart
                                        else Icons.Outlined.StackedBarChart,
                                        contentDescription = stringResource(R.string.nav_summary)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_summary)) }
                            )
                            NavigationRailItem(
                                selected = currentTab == MainTab.METERS,
                                onClick = { currentTab = MainTab.METERS },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == MainTab.METERS) Icons.Rounded.WaterDrop
                                        else Icons.Outlined.WaterDrop,
                                        contentDescription = stringResource(R.string.nav_meters)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_meters)) },
                                modifier = Modifier.testTag("nav_rail_meters")
                            )
                        }
                    }

                    when (currentTab) {
                        MainTab.MONTH -> {
                            MonthDashboardScreen(
                                monthsState = monthsState,
                                activeMonth = month,
                                incomesState = incomesState,
                                expensesState = expensesState,
                                monthSubItemsByExpense = monthSubItemsByExpense,
                                onSelectMonth = { viewModel.selectMonth(it) },
                                onCreateMonthClick = { showCreateMonthDialog = true },
                                onDeleteMonthClick = { pendingDeleteMonth = it },
                                onAddIncomeClick = {
                                    editingIncome = null
                                    showIncomeDialog = true
                                },
                                onEditIncomeClick = { inc ->
                                    editingIncome = inc
                                    showIncomeDialog = true
                                },
                                onAddExpenseClick = {
                                    editingSimpleExpense = null
                                    showExpenseDialog = true
                                },
                                onExpenseClick = { exp ->
                                    if (exp.expenseKind == ExpenseKind.SIMPLE) {
                                        editingSimpleExpense = exp
                                        showExpenseDialog = true
                                    } else {
                                        viewModel.openExpenseDetail(exp.id)
                                    }
                                },
                                onOpenGroupDetail = { exp ->
                                    viewModel.openExpenseDetail(exp.id)
                                },
                                onAddInlineSubItem = { exp ->
                                    inlineTargetExpense = exp
                                    when (exp.expenseKind) {
                                        ExpenseKind.ITEMIZED -> {
                                            editingSubItem = null
                                            showSubItemDialog = true
                                        }
                                        ExpenseKind.WEEKLY -> {
                                            defaultWeeklyNumber = 1
                                            editingWeeklyItem = null
                                            showWeeklyPurchaseDialog = true
                                        }
                                        ExpenseKind.AMOUNTS -> {
                                            editingAmountItem = null
                                            showAmountEntryDialog = true
                                        }
                                        ExpenseKind.SIMPLE -> Unit
                                    }
                                },
                                onEditInlineSubItem = { exp, item ->
                                    inlineTargetExpense = exp
                                    when (exp.expenseKind) {
                                        ExpenseKind.ITEMIZED -> {
                                            editingSubItem = item
                                            showSubItemDialog = true
                                        }
                                        ExpenseKind.WEEKLY -> {
                                            defaultWeeklyNumber = item.weekNumber.toInt().coerceAtLeast(1)
                                            editingWeeklyItem = item
                                            showWeeklyPurchaseDialog = true
                                        }
                                        ExpenseKind.AMOUNTS -> {
                                            editingAmountItem = item
                                            showAmountEntryDialog = true
                                        }
                                        ExpenseKind.SIMPLE -> Unit
                                    }
                                },
                                onReorderExpenses = { orderedIds ->
                                    viewModel.reorderExpenses(orderedIds)
                                },
                                onMergeExpensesRequest = { selectedIds ->
                                    pendingMergeExpenseIds = selectedIds
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        MainTab.SUMMARY -> {
                            SummaryScreen(
                                monthsState = monthsState,
                                onOpenMonth = { id ->
                                    viewModel.selectMonth(id)
                                    currentTab = MainTab.MONTH
                                },
                                onCreateMonthClick = { showCreateMonthDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        MainTab.METERS -> {
                            WaterMetersScreen(
                                readingsState = meterReadingsState,
                                activeRow = activeMeterRow,
                                config = meterConfig,
                                onSelectMonth = { metersViewModel.selectMonth(it) },
                                onSaveCurrentReading = { year, monthNum, cold, hot ->
                                    metersViewModel.saveCurrentReading(year, monthNum, cold, hot)
                                },
                                onAddMonthClick = { showAddMeterMonthDialog = true },
                                onDeleteReadingClick = { pendingDeleteMeterRow = it },
                                onCopiedValue = { label, valueText ->
                                    metersViewModel.notifyCopied(label, valueText)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    // ---- Dialogs ----
    if (showCreateMonthDialog) {
        CreateMonthDialog(
            existingMonths = existingMonths,
            sourceMonth = month ?: existingMonths.firstOrNull(),
            onDismiss = { showCreateMonthDialog = false },
            onCreate = { year, mNum, copyFromId ->
                showCreateMonthDialog = false
                viewModel.createMonth(year, mNum, copyFromId)
                currentTab = MainTab.MONTH
            }
        )
    }

    pendingDeleteMonth?.let { target ->
        ConfirmDeleteDialog(
            title = "Удалить «${target.title}»?",
            message = "Все доходы, расходы и вложенные списки этого месяца будут удалены без возможности восстановления.",
            onDismiss = { pendingDeleteMonth = null },
            onConfirm = {
                pendingDeleteMonth = null
                viewModel.deleteMonth(target.id)
            }
        )
    }

    if (showIncomeDialog && month != null) {
        val inc = editingIncome
        IncomeEditorDialog(
            existing = inc,
            onDismiss = { showIncomeDialog = false; editingIncome = null },
            onSave = { title, amount ->
                showIncomeDialog = false
                editingIncome = null
                if (inc == null) {
                    val nextOrder = (currentIncomes.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                    viewModel.addIncome(month.id, title, amount, nextOrder)
                } else {
                    viewModel.updateIncome(month.id, inc.id, title, amount)
                }
            },
            onDelete = if (inc != null) {
                {
                    showIncomeDialog = false
                    editingIncome = null
                    viewModel.deleteIncome(month.id, inc.id)
                }
            } else null
        )
    }

    if (showExpenseDialog && month != null) {
        val exp = editingSimpleExpense
        ExpenseEditorDialog(
            existing = exp,
            onDismiss = { showExpenseDialog = false; editingSimpleExpense = null },
            onCreate = { title, kind, planned, paid, weekCount, weeklyBudget ->
                showExpenseDialog = false
                editingSimpleExpense = null
                val nextOrder = (currentExpenses.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                viewModel.addExpense(
                    monthId = month.id,
                    title = title,
                    kind = kind,
                    plannedAmount = planned,
                    paidAmount = paid,
                    weekCount = weekCount,
                    weeklyBudget = weeklyBudget,
                    nextOrder = nextOrder,
                    openAfterCreate = kind != ExpenseKind.SIMPLE
                )
            },
            onUpdateSimple = { title, planned, paid ->
                showExpenseDialog = false
                editingSimpleExpense = null
                if (exp != null) {
                    viewModel.updateSimpleExpense(month.id, exp.id, title, planned, paid)
                }
            },
            onDelete = if (exp != null) {
                {
                    showExpenseDialog = false
                    editingSimpleExpense = null
                    viewModel.deleteExpense(month.id, exp.id)
                }
            } else null
        )
    }

    val subItemDialogExpense = openExpense ?: inlineTargetExpense
    val subItemDialogItems = if (openExpense != null) {
        currentSubItems
    } else {
        monthSubItemsByExpense[inlineTargetExpense?.id].orEmpty()
    }

    if (showSubItemDialog && month != null && subItemDialogExpense != null) {
        val item = editingSubItem
        SubItemEditorDialog(
            existing = item,
            onDismiss = { showSubItemDialog = false; editingSubItem = null; inlineTargetExpense = null },
            onSave = { title, planned, paid ->
                showSubItemDialog = false
                editingSubItem = null
                inlineTargetExpense = null
                if (item == null) {
                    val nextOrder = (subItemDialogItems.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                    viewModel.addSubItem(month.id, subItemDialogExpense.id, ExpenseKind.ITEMIZED, title, planned, paid, 0, nextOrder)
                } else {
                    viewModel.updateSubItem(month.id, subItemDialogExpense.id, item.id, ExpenseKind.ITEMIZED, title, planned, paid, 0)
                }
            },
            onExtractFromGroup = if (item != null) {
                {
                    showSubItemDialog = false
                    editingSubItem = null
                    inlineTargetExpense = null
                    viewModel.extractSubItemToExpense(month.id, subItemDialogExpense.id, item.id)
                }
            } else null,
            onDelete = if (item != null) {
                {
                    showSubItemDialog = false
                    editingSubItem = null
                    inlineTargetExpense = null
                    viewModel.deleteSubItem(month.id, subItemDialogExpense.id, item.id)
                }
            } else null
        )
    }

    if (showGroupTitleDialog && month != null && openExpense != null) {
        GroupTitleDialog(
            expense = openExpense,
            onDismiss = { showGroupTitleDialog = false },
            onSave = { newTitle ->
                showGroupTitleDialog = false
                viewModel.updateGroupTitle(openExpense.id, newTitle)
            },
            onDelete = {
                showGroupTitleDialog = false
                viewModel.deleteExpense(month.id, openExpense.id)
            }
        )
    }

    if (showWeeklyPurchaseDialog && month != null && subItemDialogExpense != null) {
        val item = editingWeeklyItem
        WeeklyPurchaseDialog(
            existing = item,
            weekCount = subItemDialogExpense.weekCount.toInt().coerceIn(1, 12),
            defaultWeek = defaultWeeklyNumber,
            onDismiss = { showWeeklyPurchaseDialog = false; editingWeeklyItem = null; inlineTargetExpense = null },
            onSave = { title, amount, wk ->
                showWeeklyPurchaseDialog = false
                editingWeeklyItem = null
                inlineTargetExpense = null
                if (item == null) {
                    val nextOrder = (subItemDialogItems.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                    viewModel.addSubItem(month.id, subItemDialogExpense.id, ExpenseKind.WEEKLY, title, amount, amount, wk, nextOrder)
                } else {
                    viewModel.updateSubItem(month.id, subItemDialogExpense.id, item.id, ExpenseKind.WEEKLY, title, amount, amount, wk)
                }
            },
            onExtractFromGroup = if (item != null) {
                {
                    showWeeklyPurchaseDialog = false
                    editingWeeklyItem = null
                    inlineTargetExpense = null
                    viewModel.extractSubItemToExpense(month.id, subItemDialogExpense.id, item.id)
                }
            } else null,
            onDelete = if (item != null) {
                {
                    showWeeklyPurchaseDialog = false
                    editingWeeklyItem = null
                    inlineTargetExpense = null
                    viewModel.deleteSubItem(month.id, subItemDialogExpense.id, item.id)
                }
            } else null
        )
    }

    if (showWeeklyConfigDialog && month != null && openExpense != null) {
        WeeklyConfigDialog(
            expense = openExpense,
            onDismiss = { showWeeklyConfigDialog = false },
            onSave = { title, wc, wb ->
                showWeeklyConfigDialog = false
                viewModel.updateWeeklyConfig(month.id, openExpense.id, title, wc, wb)
            },
            onDelete = {
                showWeeklyConfigDialog = false
                viewModel.deleteExpense(month.id, openExpense.id)
            }
        )
    }

    if (showAmountEntryDialog && month != null && subItemDialogExpense != null) {
        val item = editingAmountItem
        AmountEntryDialog(
            existing = item,
            onDismiss = { showAmountEntryDialog = false; editingAmountItem = null; inlineTargetExpense = null },
            onSave = { amount ->
                showAmountEntryDialog = false
                editingAmountItem = null
                inlineTargetExpense = null
                if (item == null) {
                    val nextOrder = (subItemDialogItems.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                    viewModel.addAmountEntry(month.id, subItemDialogExpense.id, amount, nextOrder)
                } else {
                    viewModel.updateAmountEntry(month.id, subItemDialogExpense.id, item.id, amount)
                }
            },
            onExtractFromGroup = if (item != null) {
                {
                    showAmountEntryDialog = false
                    editingAmountItem = null
                    inlineTargetExpense = null
                    viewModel.extractSubItemToExpense(month.id, subItemDialogExpense.id, item.id)
                }
            } else null,
            onDelete = if (item != null) {
                {
                    showAmountEntryDialog = false
                    editingAmountItem = null
                    inlineTargetExpense = null
                    viewModel.deleteAmountEntry(month.id, subItemDialogExpense.id, item.id)
                }
            } else null
        )
    }

    pendingMergeExpenseIds?.let { selectedIds ->
        if (month != null) {
            val selectedExpenses = currentExpenses.filter { it.id in selectedIds }
            val existingTargets = currentExpenses.filter {
                it.expenseKind == ExpenseKind.ITEMIZED && it.id !in selectedIds
            }
            MergeExpensesDialog(
                selectedExpenses = selectedExpenses,
                existingTargetGroups = existingTargets,
                onDismiss = { pendingMergeExpenseIds = null },
                onConfirm = { newTitle, targetGroupId ->
                    pendingMergeExpenseIds = null
                    viewModel.mergeExpensesIntoGroup(
                        monthId = month.id,
                        expenseIds = selectedIds,
                        newGroupTitle = newTitle,
                        targetGroupId = targetGroupId
                    )
                }
            )
        }
    }

    if (showAddMeterMonthDialog) {
        AddMeterMonthDialog(
            existingRows = existingMeterRows,
            config = meterConfig,
            onDismiss = { showAddMeterMonthDialog = false },
            onSave = { year, monthNum, cold, hot ->
                showAddMeterMonthDialog = false
                metersViewModel.addMonthReading(year, monthNum, cold, hot)
            }
        )
    }

    if (showMeterSettingsDialog) {
        MeterSettingsDialog(
            config = meterConfig,
            onDismiss = { showMeterSettingsDialog = false },
            onSave = { updated ->
                showMeterSettingsDialog = false
                metersViewModel.updateConfig(updated)
            }
        )
    }

    pendingDeleteMeterRow?.let { target ->
        ConfirmDeleteDialog(
            title = "Удалить показания за «${target.reading.title}»?",
            message = "Запись ХВС, ГВС и рассчитанный расход за этот месяц будут удалены.",
            onDismiss = { pendingDeleteMeterRow = null },
            onConfirm = {
                pendingDeleteMeterRow = null
                metersViewModel.deleteReading(target.reading.id)
            }
        )
    }

    if (showBackupDialog) {
        LocalBackupDialog(
            monthsCount = existingMonths.size,
            meterReadingsCount = existingMeterRows.size,
            isBusy = isBackupBusy,
            onExportClick = {
                exportBackupLauncher.launch(backupManager.suggestedFileName())
            },
            onImportClick = {
                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { showBackupDialog = false }
        )
    }

    pendingRestoreBackup?.let { backup ->
        ConfirmRestoreBackupDialog(
            summary = backup.summary,
            onDismiss = { pendingRestoreBackup = null },
            onConfirm = {
                pendingRestoreBackup = null
                coroutineScope.launch {
                    val res = backupManager.restoreBackup(backup)
                    res.onSuccess {
                        viewModel.resetSelection()
                        metersViewModel.reloadConfigAndResetSelection()
                        snackbarHostState.showSnackbar("Данные успешно восстановлены")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Не удалось восстановить данные")
                    }
                }
            }
        )
    }
}
