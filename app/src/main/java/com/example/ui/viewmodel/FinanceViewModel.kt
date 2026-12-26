package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExpenseEntry
import com.example.data.ExpenseKind
import com.example.data.ExpenseSubItem
import com.example.data.FinanceRepository
import com.example.data.IncomeEntry
import com.example.data.MonthBudget
import com.example.data.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val _selectedMonthId = MutableStateFlow<String?>(null)
    val selectedMonthId: StateFlow<String?> = _selectedMonthId.asStateFlow()

    private val _activeExpenseId = MutableStateFlow<String?>(null)
    val activeExpenseId: StateFlow<String?> = _activeExpenseId.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialSampleSeeded()
                .onSuccess { seededMonthId ->
                    if (seededMonthId != null && _selectedMonthId.value == null) {
                        _selectedMonthId.value = seededMonthId
                    }
                }
                .onFailure { e ->
                    Log.w(TAG, "Initial sample seed check failed", e)
                }
        }
    }

    val monthsState: StateFlow<UiState<List<MonthBudget>>> =
        repository.observeMonths()
            .toUiStateFlow("Не удалось загрузить список месяцев")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val activeMonth: StateFlow<MonthBudget?> =
        combine(monthsState, _selectedMonthId) { state, selectedId ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            if (list.isEmpty()) null
            else list.firstOrNull { it.id == selectedId } ?: list.first()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    val incomesState: StateFlow<UiState<List<IncomeEntry>>> =
        activeMonth
            .flatMapLatest { month ->
                if (month == null) flowOf(UiState.Success(emptyList()))
                else repository.observeIncomes(month.id)
                    .toUiStateFlow("Не удалось загрузить доходы")
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val expensesState: StateFlow<UiState<List<ExpenseEntry>>> =
        activeMonth
            .flatMapLatest { month ->
                if (month == null) flowOf(UiState.Success(emptyList()))
                else repository.observeExpenses(month.id)
                    .toUiStateFlow("Не удалось загрузить расходы")
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val activeExpense: StateFlow<ExpenseEntry?> =
        combine(expensesState, _activeExpenseId) { state, expId ->
            if (expId == null) null
            else (state as? UiState.Success)?.data?.firstOrNull { it.id == expId }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    val subItemsState: StateFlow<UiState<List<ExpenseSubItem>>> =
        _activeExpenseId.flatMapLatest { expId ->
            if (expId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeSubItems(expId)
                    .toUiStateFlow("Не удалось загрузить пункты группы")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val monthSubItemsByExpense: StateFlow<Map<String, List<ExpenseSubItem>>> =
        activeMonth
            .flatMapLatest { month ->
                if (month == null) {
                    flowOf(emptyMap())
                } else {
                    repository.observeMonthSubItems(month.id)
                        .map { list -> list.groupBy { it.expenseId } }
                        .catch { error ->
                            if (error is CancellationException) throw error
                            Log.w(TAG, "Stream error: month sub-items", error)
                            emit(emptyMap())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyMap()
            )

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Stream error: $fallbackMessage", error)
                emit(UiState.Error(error.localizedMessage ?: fallbackMessage))
            }

    fun selectMonth(monthId: String) {
        _activeExpenseId.value = null
        _selectedMonthId.value = monthId
    }

    fun openExpenseDetail(expenseId: String) {
        _activeExpenseId.value = expenseId
    }

    fun closeExpenseDetail() {
        _activeExpenseId.value = null
    }

    fun resetSelection() {
        _activeExpenseId.value = null
        _selectedMonthId.value = null
    }

    fun createMonth(year: Int, monthNumber: Int, copyFromMonthId: String?) {
        runMutation {
            repository.createMonth(year, monthNumber, copyFromMonthId)
                .onSuccess { newId ->
                    _selectedMonthId.value = newId
                    _activeExpenseId.value = null
                    _messages.tryEmit("Месяц создан")
                }
        }
    }

    fun deleteMonth(monthId: String) {
        runMutation {
            repository.deleteMonth(monthId)
                .onSuccess {
                    if (_selectedMonthId.value == monthId) {
                        _selectedMonthId.value = null
                    }
                    _activeExpenseId.value = null
                    _messages.tryEmit("Месяц удалён")
                }
        }
    }

    fun addIncome(monthId: String, title: String, amount: Double, nextOrder: Long) {
        runMutation {
            repository.addIncome(monthId, title, amount, nextOrder)
                .onSuccess { _messages.tryEmit("Доход добавлен") }
        }
    }

    fun updateIncome(monthId: String, incomeId: String, title: String, amount: Double) {
        runMutation {
            repository.updateIncome(monthId, incomeId, title, amount)
                .onSuccess { _messages.tryEmit("Доход обновлён") }
        }
    }

    fun deleteIncome(monthId: String, incomeId: String) {
        runMutation {
            repository.deleteIncome(monthId, incomeId)
                .onSuccess { _messages.tryEmit("Доход удалён") }
        }
    }

    fun addExpense(
        monthId: String,
        title: String,
        kind: ExpenseKind,
        plannedAmount: Double,
        paidAmount: Double,
        weekCount: Int,
        weeklyBudget: Double,
        nextOrder: Long,
        openAfterCreate: Boolean = false
    ) {
        runMutation {
            repository.addExpense(
                monthId = monthId,
                title = title,
                kind = kind,
                plannedAmount = plannedAmount,
                paidAmount = paidAmount,
                weekCount = weekCount,
                weeklyBudget = weeklyBudget,
                nextOrderIndex = nextOrder
            ).onSuccess { newId ->
                if (openAfterCreate && kind != ExpenseKind.SIMPLE) {
                    _activeExpenseId.value = newId
                }
                _messages.tryEmit("Статья расхода добавлена")
            }
        }
    }

    fun updateSimpleExpense(
        monthId: String,
        expenseId: String,
        title: String,
        plannedAmount: Double,
        paidAmount: Double
    ) {
        runMutation {
            repository.updateSimpleExpense(monthId, expenseId, title, plannedAmount, paidAmount)
                .onSuccess { _messages.tryEmit("Расход обновлён") }
        }
    }

    fun updateGroupTitle(expenseId: String, title: String) {
        runMutation {
            repository.updateGroupTitle(expenseId, title)
                .onSuccess { _messages.tryEmit("Название обновлено") }
        }
    }

    fun updateWeeklyConfig(
        monthId: String,
        expenseId: String,
        title: String,
        weekCount: Int,
        weeklyBudget: Double
    ) {
        runMutation {
            repository.updateWeeklyConfig(monthId, expenseId, title, weekCount, weeklyBudget)
                .onSuccess { _messages.tryEmit("Бюджет недель обновлён") }
        }
    }

    fun deleteExpense(monthId: String, expenseId: String) {
        runMutation {
            repository.deleteExpense(monthId, expenseId)
                .onSuccess {
                    if (_activeExpenseId.value == expenseId) {
                        _activeExpenseId.value = null
                    }
                    _messages.tryEmit("Статья удалена")
                }
        }
    }

    fun reorderExpenses(orderedIds: List<String>) {
        runMutation {
            repository.reorderExpenses(orderedIds)
        }
    }

    fun mergeExpensesIntoGroup(
        monthId: String,
        expenseIds: List<String>,
        newGroupTitle: String?,
        targetGroupId: String?,
        onSuccess: (() -> Unit)? = null
    ) {
        runMutation {
            repository.mergeExpensesIntoGroup(
                monthId = monthId,
                expenseIds = expenseIds,
                newGroupTitle = newGroupTitle,
                targetGroupId = targetGroupId
            ).onSuccess {
                onSuccess?.invoke()
                val msg = if (!targetGroupId.isNullOrBlank()) {
                    "Статьи добавлены в группу"
                } else {
                    "Создана группа «${newGroupTitle?.trim().orEmpty()}»"
                }
                _messages.tryEmit(msg)
            }
        }
    }

    fun addSubItem(
        monthId: String,
        expenseId: String,
        kind: ExpenseKind,
        title: String,
        plannedAmount: Double,
        paidAmount: Double,
        weekNumber: Int,
        nextOrder: Long
    ) {
        runMutation {
            repository.addSubItem(
                monthId, expenseId, kind, title, plannedAmount, paidAmount, weekNumber, nextOrder
            ).onSuccess { _messages.tryEmit("Пункт добавлен") }
        }
    }

    fun updateSubItem(
        monthId: String,
        expenseId: String,
        itemId: String,
        kind: ExpenseKind,
        title: String,
        plannedAmount: Double,
        paidAmount: Double,
        weekNumber: Int
    ) {
        runMutation {
            repository.updateSubItem(
                monthId, expenseId, itemId, kind, title, plannedAmount, paidAmount, weekNumber
            ).onSuccess { _messages.tryEmit("Пункт обновлён") }
        }
    }

    fun toggleItemizedPaid(monthId: String, expenseId: String, item: ExpenseSubItem) {
        val fullyPaid = item.paidAmount >= item.plannedAmount && item.plannedAmount > 0.0
        val newPaid = if (fullyPaid) 0.0 else item.plannedAmount
        updateSubItem(
            monthId = monthId,
            expenseId = expenseId,
            itemId = item.id,
            kind = ExpenseKind.ITEMIZED,
            title = item.title,
            plannedAmount = item.plannedAmount,
            paidAmount = newPaid,
            weekNumber = 0
        )
    }

    fun deleteSubItem(monthId: String, expenseId: String, itemId: String) {
        runMutation {
            repository.deleteSubItem(monthId, expenseId, itemId)
                .onSuccess { _messages.tryEmit("Пункт удалён") }
        }
    }

    fun extractSubItemToExpense(monthId: String, expenseId: String, itemId: String) {
        runMutation {
            repository.extractSubItemToExpense(monthId, expenseId, itemId)
                .onSuccess { _messages.tryEmit("Пункт вынесен в общий список") }
        }
    }

    fun addAmountEntry(monthId: String, expenseId: String, amount: Double, nextOrder: Long) {
        runMutation {
            repository.addSubItem(
                monthId = monthId,
                expenseId = expenseId,
                kind = ExpenseKind.AMOUNTS,
                title = "",
                plannedAmount = amount,
                paidAmount = amount,
                weekNumber = 0,
                nextOrderIndex = nextOrder
            ).onSuccess { _messages.tryEmit("Сумма добавлена") }
        }
    }

    fun updateAmountEntry(monthId: String, expenseId: String, itemId: String, amount: Double) {
        runMutation {
            repository.updateSubItem(
                monthId = monthId,
                expenseId = expenseId,
                itemId = itemId,
                kind = ExpenseKind.AMOUNTS,
                title = "",
                plannedAmount = amount,
                paidAmount = amount,
                weekNumber = 0
            ).onSuccess { _messages.tryEmit("Сумма обновлена") }
        }
    }

    fun deleteAmountEntry(monthId: String, expenseId: String, itemId: String) {
        runMutation {
            repository.deleteSubItem(monthId, expenseId, itemId)
                .onSuccess { _messages.tryEmit("Сумма удалена") }
        }
    }

    private fun runMutation(block: suspend () -> Result<*>) {
        viewModelScope.launch {
            val res = block()
            res.exceptionOrNull()?.let { err ->
                _messages.tryEmit(err.localizedMessage ?: "Ошибка сохранения")
            }
        }
    }

    private companion object {
        const val TAG = "FinanceVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
