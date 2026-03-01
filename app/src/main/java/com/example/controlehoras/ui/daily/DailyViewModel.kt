package com.example.controlehoras.ui.daily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.controlehoras.data.local.dao.DailySummaryDao
import com.example.controlehoras.data.local.dao.SettingsDao
import com.example.controlehoras.data.local.dao.TimeRecordDao
import com.example.controlehoras.data.local.entity.*
import com.example.controlehoras.domain.usecase.TimeCalculatorUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class CalendarViewMode {
    MONTHLY, WEEKLY
}

data class PeriodSummary(
    val totalWorkedMinutes: Int = 0,
    val positiveMinutes: Int = 0,
    val negativeMinutes: Int = 0,
    val balanceMinutes: Int = 0,
    val workedFormatted: String = "00:00",
    val positiveFormatted: String = "00:00",
    val negativeFormatted: String = "00:00",
    val balanceFormatted: String = "00:00"
)

data class DailySummaryStats(
    val workedMinutes: Int = 0,
    val balanceMinutes: Int = 0,
    val positiveMinutes: Int = 0,
    val negativeMinutes: Int = 0,
    val workedFormatted: String = "00:00",
    val balanceFormatted: String = "00:00",
    val positiveFormatted: String = "00:00",
    val negativeFormatted: String = "00:00"
)

data class DailyUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val calendarViewMode: CalendarViewMode = CalendarViewMode.WEEKLY,
    val records: List<TimeRecord> = emptyList(),
    val datesWithRecords: Set<LocalDate> = emptySet(),
    val totalMinutesWorked: Int = 0,
    val remainingMinutes: Int = 480,
    val dailyBalance: Int = 0,
    val observation: String = "",
    val standardDayMinutes: Int = 480,
    val toleranceMinutes: Int = 10,
    val periodSummary: PeriodSummary = PeriodSummary(),
    val dailySummaryStats: DailySummaryStats = DailySummaryStats()
)

@OptIn(ExperimentalCoroutinesApi::class)
class DailyViewModel(
    private val timeRecordDao: TimeRecordDao,
    private val dailySummaryDao: DailySummaryDao,
    private val settingsDao: SettingsDao,
    private val timeCalculatorUseCase: TimeCalculatorUseCase = TimeCalculatorUseCase()
) : ViewModel() {

    // 1. DATA BASE ESTÁTICA PARA ÍNDICES DO PAGER
    val BASE_DATE: LocalDate = LocalDate.of(2000, 1, 1)

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _calendarViewMode = MutableStateFlow(CalendarViewMode.WEEKLY)
    val calendarViewMode: StateFlow<CalendarViewMode> = _calendarViewMode.asStateFlow()
    
    private val _uiState = MutableStateFlow(DailyUiState())
    val uiState: StateFlow<DailyUiState> = _uiState.asStateFlow()

    private val _observationTexto = MutableStateFlow("")
    val observationTexto: StateFlow<String> = _observationTexto.asStateFlow()

    private val STANDARD_DAY_MINUTES = 480 // 8 hours

    init {
        loadSettings()
        observeData()
        observeDateChangesForDescription()
    }

    // 2. FUNÇÕES DE CONVERSÃO DATA <-> PÁGINA
    fun dateToPage(date: LocalDate): Int {
        return when (_calendarViewMode.value) {
            CalendarViewMode.WEEKLY -> {
                val startOfBaseWeek = BASE_DATE.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                val startOfCurrentWeek = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                ChronoUnit.WEEKS.between(startOfBaseWeek, startOfCurrentWeek).toInt()
            }
            CalendarViewMode.MONTHLY -> {
                ChronoUnit.MONTHS.between(BASE_DATE.withDayOfMonth(1), date.withDayOfMonth(1)).toInt()
            }
        }
    }

    fun pageToDate(page: Int): LocalDate {
        val currentDayOfWeek = _selectedDate.value.dayOfWeek
        val currentDayOfMonth = _selectedDate.value.dayOfMonth

        return when (_calendarViewMode.value) {
            CalendarViewMode.WEEKLY -> {
                val targetWeekStart = BASE_DATE.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)).plusWeeks(page.toLong())
                targetWeekStart.with(TemporalAdjusters.nextOrSame(currentDayOfWeek))
            }
            CalendarViewMode.MONTHLY -> {
                val targetMonth = BASE_DATE.withDayOfMonth(1).plusMonths(page.toLong())
                val lastDay = targetMonth.with(TemporalAdjusters.lastDayOfMonth()).dayOfMonth
                targetMonth.withDayOfMonth(currentDayOfMonth.coerceAtMost(lastDay))
            }
        }
    }

    // 3. ATUALIZAÇÃO COM PROTEÇÃO CONTRA LOOP
    fun updateDate(newDate: LocalDate) {
        if (newDate == _selectedDate.value) return
        _selectedDate.value = newDate
    }

    private fun loadSettings() {
        viewModelScope.launch {
            settingsDao.getSettings().collect { settings ->
                settings?.let {
                    _uiState.update { state ->
                        state.copy(
                            standardDayMinutes = it.standardWorkDayMinutes,
                            toleranceMinutes = it.toleranceMinutes
                        )
                    }
                }
            }
        }
    }

    private fun observeDateChangesForDescription() {
        _selectedDate
            .onEach { date ->
                val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val summary = dailySummaryDao.getDailySummaryByDateSync(dateStr)
                _observationTexto.value = summary?.description ?: ""
            }
            .launchIn(viewModelScope)
    }

    private fun observeData() {
        val datesWithRecordsFlow = timeRecordDao.getDatesWithRecords().map { dates ->
            dates.map { LocalDate.parse(it) }.toSet()
        }

        combine(
            _selectedDate,
            _calendarViewMode,
            datesWithRecordsFlow
        ) { date, mode, datesWithRecords ->
            Triple(date, mode, datesWithRecords)
        }.flatMapLatest { (date, mode, datesWithRecords) ->
            val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            
            val periodRange = getPeriodRange(date, mode)
            val periodRecordsFlow = timeRecordDao.getTimeRecordsByDateRange(
                periodRange.first.format(DateTimeFormatter.ISO_LOCAL_DATE),
                periodRange.second.format(DateTimeFormatter.ISO_LOCAL_DATE)
            )

            combine(
                timeRecordDao.getTimeRecordsByDate(dateStr),
                dailySummaryDao.getDailySummaryByDate(dateStr),
                periodRecordsFlow
            ) { records, summary, periodRecords ->
                val totalWorked = calculateTotalMinutes(records)
                val periodSummary = calculatePeriodSummary(periodRecords)
                val dailyStats = calculateDailyStats(records)
                val balance = timeCalculatorUseCase.calculateDailyBalance(
                    totalWorked,
                    _uiState.value.standardDayMinutes,
                    _uiState.value.toleranceMinutes
                )
                
                _uiState.update { state ->
                    state.copy(
                        selectedDate = date,
                        calendarViewMode = mode,
                        datesWithRecords = datesWithRecords,
                        records = records,
                        totalMinutesWorked = totalWorked,
                        remainingMinutes = (state.standardDayMinutes - totalWorked).coerceAtLeast(0),
                        dailyBalance = balance,
                        observation = summary?.description ?: "",
                        periodSummary = periodSummary,
                        dailySummaryStats = dailyStats
                    )
                }
                
                updateCalculatedFields(dateStr, totalWorked, balance)
            }
        }.launchIn(viewModelScope)
    }

    private fun getPeriodRange(date: LocalDate, mode: CalendarViewMode): Pair<LocalDate, LocalDate> {
        return when (mode) {
            CalendarViewMode.WEEKLY -> {
                val start = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                val end = start.plusDays(6)
                Pair(start, end)
            }
            CalendarViewMode.MONTHLY -> {
                val yearMonth = YearMonth.from(date)
                Pair(yearMonth.atDay(1), yearMonth.atEndOfMonth())
            }
        }
    }

    private fun calculateTotalMinutes(records: List<TimeRecord>): Int {
        if (records.any { it.type == RecordType.ABSENCE }) return 0
        
        var totalMinutes = 0L
        val sortedRecords = records.sortedBy { it.timestamp }
        
        for (i in 0 until sortedRecords.size - 1 step 2) {
            val entry = sortedRecords[i]
            val exit = sortedRecords[i + 1]
            if (entry.type == RecordType.ENTRY && exit.type == RecordType.EXIT) {
                totalMinutes += Duration.between(entry.timestamp, exit.timestamp).toMinutes()
            }
        }
        return totalMinutes.toInt()
    }

    private fun calculateDailyStats(records: List<TimeRecord>): DailySummaryStats {
        if (records.isEmpty()) return DailySummaryStats()
        
        if (records.any { it.type == RecordType.ABSENCE }) {
            return DailySummaryStats(
                workedMinutes = 0,
                balanceMinutes = -STANDARD_DAY_MINUTES,
                negativeMinutes = STANDARD_DAY_MINUTES,
                workedFormatted = "00:00",
                balanceFormatted = formatMinutesHHmm(-STANDARD_DAY_MINUTES),
                negativeFormatted = formatMinutesHHmm(STANDARD_DAY_MINUTES)
            )
        }

        val worked = calculateTotalMinutes(records)
        val diff = worked - STANDARD_DAY_MINUTES
        var balance = 0
        var positive = 0
        var negative = 0

        if (kotlin.math.abs(diff) > _uiState.value.toleranceMinutes) {
            balance = diff
            if (diff > 0) positive = diff else negative = kotlin.math.abs(diff)
        }

        return DailySummaryStats(
            workedMinutes = worked,
            balanceMinutes = balance,
            positiveMinutes = positive,
            negativeMinutes = negative,
            workedFormatted = formatMinutesHHmm(worked),
            balanceFormatted = formatMinutesHHmm(balance),
            positiveFormatted = formatMinutesHHmm(positive),
            negativeFormatted = formatMinutesHHmm(negative)
        )
    }

    private fun calculatePeriodSummary(allRecords: List<TimeRecord>): PeriodSummary {
        val recordsByDate = allRecords.groupBy { it.date }
        var totalWorkedMinutes = 0
        var totalPositive = 0
        var totalNegative = 0
        
        recordsByDate.forEach { (_, dayRecords) ->
            if (dayRecords.any { it.type == RecordType.ABSENCE }) {
                totalNegative += STANDARD_DAY_MINUTES
            } else if (dayRecords.isNotEmpty()) {
                val worked = calculateTotalMinutes(dayRecords)
                totalWorkedMinutes += worked
                
                val diff = worked - STANDARD_DAY_MINUTES
                if (kotlin.math.abs(diff) > _uiState.value.toleranceMinutes) {
                    if (diff > 0) {
                        totalPositive += diff
                    } else {
                        totalNegative += kotlin.math.abs(diff)
                    }
                }
            }
        }
        
        val balance = totalPositive - totalNegative
        
        return PeriodSummary(
            totalWorkedMinutes = totalWorkedMinutes,
            positiveMinutes = totalPositive,
            negativeMinutes = totalNegative,
            balanceMinutes = balance,
            workedFormatted = formatMinutesHHmm(totalWorkedMinutes),
            positiveFormatted = formatMinutesHHmm(totalPositive),
            negativeFormatted = formatMinutesHHmm(totalNegative),
            balanceFormatted = formatMinutesHHmm(balance)
        )
    }

    private fun formatMinutesHHmm(minutes: Int): String {
        val absMinutes = kotlin.math.abs(minutes)
        val h = absMinutes / 60
        val m = absMinutes % 60
        val sign = if (minutes < 0) "-" else ""
        return String.format(Locale.getDefault(), "%s%02d:%02d", sign, h, m)
    }

    fun selectDate(date: LocalDate) {
        updateDate(date)
    }

    fun setCalendarViewMode(mode: CalendarViewMode) {
        _calendarViewMode.value = mode
    }

    fun navigatePrevious() {
        val current = _selectedDate.value
        val next = when (_calendarViewMode.value) {
            CalendarViewMode.WEEKLY -> current.minusWeeks(1)
            CalendarViewMode.MONTHLY -> current.minusMonths(1)
        }
        updateDate(next)
    }

    fun navigateNext() {
        val current = _selectedDate.value
        val next = when (_calendarViewMode.value) {
            CalendarViewMode.WEEKLY -> current.plusWeeks(1)
            CalendarViewMode.MONTHLY -> current.plusMonths(1)
        }
        updateDate(next)
    }

    fun updateYear(year: Int) {
        updateDate(_selectedDate.value.withYear(year))
    }

    fun updateMonth(month: Int) {
        updateDate(_selectedDate.value.withMonth(month))
    }

    fun addRecord() {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val now = if (_selectedDate.value == LocalDate.now()) {
                LocalDateTime.now()
            } else {
                _selectedDate.value.atTime(LocalTime.now())
            }
            
            val records = timeRecordDao.getTimeRecordsByDateSync(dateStr)
            if (records.any { it.type == RecordType.ABSENCE }) return@launch
            
            val nextType = if (records.size % 2 == 0) RecordType.ENTRY else RecordType.EXIT
            
            timeRecordDao.insert(
                TimeRecord(
                    date = dateStr,
                    timestamp = now,
                    type = nextType
                )
            )
        }
    }

    fun registerAbsence() {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val records = timeRecordDao.getTimeRecordsByDateSync(dateStr)
            records.forEach { timeRecordDao.delete(it) }
            
            timeRecordDao.insert(
                TimeRecord(
                    date = dateStr,
                    timestamp = _selectedDate.value.atStartOfDay(),
                    type = RecordType.ABSENCE
                )
            )
        }
    }

    fun removerFalta() {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.format(DateTimeFormatter.ISO_LOCAL_DATE)
            timeRecordDao.deleteAbsenceByDate(dateStr)
        }
    }

    fun updateRecord(record: TimeRecord, newTime: LocalTime) {
        viewModelScope.launch {
            val updatedRecord = record.copy(
                timestamp = record.timestamp.with(newTime)
            )
            timeRecordDao.update(updatedRecord)
        }
    }

    private fun updateCalculatedFields(dateStr: String, totalWorked: Int, balance: Int) {
        viewModelScope.launch {
            val currentSummary = dailySummaryDao.getDailySummaryByDateSync(dateStr)
            dailySummaryDao.insert(
                DailySummary(
                    date = dateStr,
                    description = currentSummary?.description ?: "",
                    totalMinutesWorked = totalWorked,
                    balanceMinutes = balance
                )
            )
        }
    }

    fun updateObservation(text: String) {
        _observationTexto.value = text
    }

    fun saveObservation() {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val currentSummary = dailySummaryDao.getDailySummaryByDateSync(dateStr)
            dailySummaryDao.insert(
                DailySummary(
                    date = dateStr,
                    description = _observationTexto.value,
                    totalMinutesWorked = _uiState.value.totalMinutesWorked,
                    balanceMinutes = _uiState.value.dailyBalance
                )
            )
        }
    }
}