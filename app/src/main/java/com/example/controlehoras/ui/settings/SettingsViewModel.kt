package com.example.controlehoras.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.controlehoras.data.local.dao.DailySummaryDao
import com.example.controlehoras.data.local.dao.SettingsDao
import com.example.controlehoras.data.local.dao.TimeRecordDao
import com.example.controlehoras.data.local.entity.RecordType
import com.example.controlehoras.data.local.entity.Settings
import com.example.controlehoras.data.local.entity.TimeRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class SettingsViewModel(
    private val settingsDao: SettingsDao,
    private val timeRecordDao: TimeRecordDao,
    private val dailySummaryDao: DailySummaryDao
) : ViewModel() {

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    init {
        viewModelScope.launch {
            settingsDao.getSettings().collect { savedSettings ->
                savedSettings?.let { _settings.value = it }
            }
        }
    }

    fun updateSettings(workDayMinutes: Int, toleranceMinutes: Int) {
        viewModelScope.launch {
            val newSettings = Settings(id = 1, standardWorkDayMinutes = workDayMinutes, toleranceMinutes = toleranceMinutes)
            settingsDao.insert(newSettings)
        }
    }

    fun exportMonthCsv(context: Context, selectedDate: LocalDate) {
        viewModelScope.launch {
            val yearMonth = YearMonth.from(selectedDate)
            val startDateStr = yearMonth.atDay(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
            val endDateStr = yearMonth.atEndOfMonth().format(DateTimeFormatter.ISO_LOCAL_DATE)
            
            val records = timeRecordDao.getTimeRecordsByDateRange(startDateStr, endDateStr).first()
            val summaries = dailySummaryDao.getSummariesInRange(startDateStr, endDateStr).first()
            
            val recordsByDate = records.groupBy { it.date }
            val summariesByDate = summaries.associateBy { it.date }
            
            val csvContent = StringBuilder("Data,Marcações,Comentários,Total do Dia,Saldo\n")
            val currentSettings = _settings.value
            val standardDayMinutes = currentSettings.standardWorkDayMinutes
            val tolerance = currentSettings.toleranceMinutes

            var currentDate = yearMonth.atDay(1)
            val lastDate = yearMonth.atEndOfMonth()
            
            while (!currentDate.isAfter(lastDate)) {
                val dateKey = currentDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val dayRecords = recordsByDate[dateKey] ?: emptyList()
                val daySummary = summariesByDate[dateKey]
                
                val formattedDate = currentDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                val comment = daySummary?.description?.let { if (it.contains(",")) "\"$it\"" else it } ?: "-"
                
                if (dayRecords.any { it.type == RecordType.ABSENCE }) {
                    val negBalance = "-${formatMinutes(standardDayMinutes)}"
                    csvContent.append("$formattedDate,DÉBITO DE HORAS,$comment,00:00,$negBalance\n")
                } else if (dayRecords.isNotEmpty()) {
                    val times = dayRecords.joinToString(" - ") { it.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")) }
                    val workedMinutes = calculateTotalMinutes(dayRecords)
                    val diff = workedMinutes - standardDayMinutes
                    val balance = if (kotlin.math.abs(diff) <= tolerance) 0 else diff
                    
                    csvContent.append("$formattedDate,$times,$comment,${formatMinutes(workedMinutes)},${formatMinutes(balance)}\n")
                }
                currentDate = currentDate.plusDays(1)
            }

            shareCsv(context, csvContent.toString(), "Relatorio_${yearMonth.monthValue}_${yearMonth.year}.csv")
        }
    }

    private fun calculateTotalMinutes(records: List<TimeRecord>): Int {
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

    private fun formatMinutes(minutes: Int): String {
        val absMinutes = kotlin.math.abs(minutes)
        val h = absMinutes / 60
        val m = absMinutes % 60
        val sign = if (minutes < 0) "-" else ""
        return String.format(Locale.getDefault(), "%s%02d:%02d", sign, h, m)
    }

    private fun shareCsv(context: Context, content: String, fileName: String) {
        val file = File(context.cacheDir, fileName)
        file.writeText(content, Charsets.ISO_8859_1) // Formato comum para Excel/Brasil
        
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Exportar CSV"))
    }
}
