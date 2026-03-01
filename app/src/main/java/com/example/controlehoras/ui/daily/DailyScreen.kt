package com.example.controlehoras.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.controlehoras.data.local.entity.RecordType
import com.example.controlehoras.data.local.entity.TimeRecord
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyScreen(viewModel: DailyViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val observationTexto by viewModel.observationTexto.collectAsState()
    var recordToEdit by remember { mutableStateOf<TimeRecord?>(null) }
    var showDeleteAbsenceDialog by remember { mutableStateOf(false) }

    val hasAbsence = uiState.records.any { it.type == RecordType.ABSENCE }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Controle de Horas") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (hasAbsence) {
                    SmallFloatingActionButton(
                        onClick = { showDeleteAbsenceDialog = true },
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Remover Falta")
                    }
                } else {
                    SmallFloatingActionButton(
                        onClick = { viewModel.registerAbsence() },
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(Icons.Default.Block, contentDescription = "Registrar Falta")
                    }
                }
                
                ExtendedFloatingActionButton(
                    onClick = { viewModel.addRecord() },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Bater Ponto") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .fillMaxSize()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                NavigationHeader(
                    selectedDate = uiState.selectedDate,
                    onPrevious = { viewModel.navigatePrevious() },
                    onNext = { viewModel.navigateNext() },
                    onYearSelected = { viewModel.updateYear(it) },
                    onMonthSelected = { viewModel.updateMonth(it) },
                    onDateSelected = { viewModel.selectDate(it) }
                )
            }

            item {
                CalendarHeader(
                    viewMode = uiState.calendarViewMode,
                    onViewModeChange = { viewModel.setCalendarViewMode(it) }
                )
            }

            item {
                SummaryDashboard(summary = uiState.periodSummary)
            }

            item {
                if (uiState.calendarViewMode == CalendarViewMode.WEEKLY) {
                    WeeklyCalendar(
                        selectedDate = uiState.selectedDate,
                        datesWithRecords = uiState.datesWithRecords,
                        viewModel = viewModel,
                        onDateSelected = { viewModel.selectDate(it) }
                    )
                } else {
                    MonthlyCalendar(
                        selectedDate = uiState.selectedDate,
                        datesWithRecords = uiState.datesWithRecords,
                        viewModel = viewModel,
                        onDateSelected = { viewModel.selectDate(it) }
                    )
                }
            }

            item {
                ObservationSection(
                    observation = observationTexto,
                    onObservationChange = { viewModel.updateObservation(it) },
                    onSave = { viewModel.saveObservation() }
                )
            }

            item {
                Text(
                    text = "Registros de ${uiState.selectedDate.format(DateTimeFormatter.ofPattern("dd/MM"))}",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(uiState.records) { record ->
                RecordItem(
                    record = record,
                    onRecordClick = { recordToEdit = it }
                )
            }

            item {
                DailySummaryFooter(stats = uiState.dailySummaryStats)
            }
        }
    }

    if (showDeleteAbsenceDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAbsenceDialog = false },
            title = { Text("Remover Falta") },
            text = { Text("Deseja realmente remover a falta registrada para este dia?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removerFalta()
                        showDeleteAbsenceDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remover")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAbsenceDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    recordToEdit?.let { record ->
        TimePickerDialog(
            initialTime = record.timestamp.toLocalTime(),
            onDismiss = { recordToEdit = null },
            onConfirm = { newTime ->
                viewModel.updateRecord(record, newTime)
                recordToEdit = null
            }
        )
    }
}

@Composable
fun DailySummaryFooter(stats: DailySummaryStats) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Resumo do Dia",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryItem(
                    label = "Trabalhado",
                    value = stats.workedFormatted,
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    label = "Saldo Dia",
                    value = stats.balanceFormatted,
                    valueColor = if (stats.balanceMinutes >= 0) Color(0xFF4CAF50) else Color(0xFFF44336),
                    modifier = Modifier.weight(1f)
                )
            }
            
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryItem(
                    label = "Extras (+)",
                    value = stats.positiveFormatted,
                    valueColor = if (stats.positiveMinutes > 0) Color(0xFF4CAF50) else Color.Unspecified,
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    label = "Débito (-)",
                    value = stats.negativeFormatted,
                    valueColor = if (stats.negativeMinutes > 0) Color(0xFFF44336) else Color.Unspecified,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun SummaryDashboard(summary: PeriodSummary) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryItem(
                    label = "Total Trabalhado",
                    value = summary.workedFormatted,
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    label = "Saldo Banco",
                    value = summary.balanceFormatted,
                    valueColor = if (summary.balanceMinutes >= 0) Color(0xFF4CAF50) else Color(0xFFF44336),
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryItem(
                    label = "Total Positivas",
                    value = summary.positiveFormatted,
                    valueColor = Color(0xFF4CAF50),
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    label = "Total Negativas",
                    value = summary.negativeFormatted,
                    valueColor = Color(0xFFF44336),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun SummaryItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
fun RecordItem(
    record: TimeRecord,
    onRecordClick: (TimeRecord) -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (record.type != RecordType.ABSENCE) onRecordClick(record) },
        colors = CardDefaults.cardColors(
            containerColor = when (record.type) {
                RecordType.ENTRY -> MaterialTheme.colorScheme.surfaceVariant
                RecordType.EXIT -> MaterialTheme.colorScheme.tertiaryContainer
                RecordType.ABSENCE -> MaterialTheme.colorScheme.errorContainer
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (record.type) {
                    RecordType.ENTRY -> "ENTRADA"
                    RecordType.EXIT -> "SAÍDA"
                    RecordType.ABSENCE -> "FALTA"
                },
                fontWeight = FontWeight.Bold,
                color = if (record.type == RecordType.ABSENCE) MaterialTheme.colorScheme.onErrorContainer else Color.Unspecified
            )
            if (record.type != RecordType.ABSENCE) {
                Text(
                    text = record.timestamp.format(formatter),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

@Composable
fun NavigationHeader(
    selectedDate: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onYearSelected: (Int) -> Unit,
    onMonthSelected: (Int) -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = "Anterior")
            }
            
            Text(
                text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("pt", "BR"))).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = "Próximo")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            YearDropdown(
                selectedYear = selectedDate.year,
                onYearSelected = onYearSelected,
                modifier = Modifier.weight(1f)
            )
            MonthDropdown(
                selectedMonth = selectedDate.monthValue,
                onMonthSelected = onMonthSelected,
                modifier = Modifier.weight(1f)
            )
            DayDropdown(
                selectedDate = selectedDate,
                onDaySelected = { onDateSelected(selectedDate.withDayOfMonth(it)) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearDropdown(
    selectedYear: Int,
    onYearSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val years = (2020..2030).toList()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedYear.toString(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Ano") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(),
            textStyle = MaterialTheme.typography.bodySmall
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            years.forEach { year ->
                DropdownMenuItem(
                    text = { Text(year.toString()) },
                    onClick = {
                        onYearSelected(year)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthDropdown(
    selectedMonth: Int,
    onMonthSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val months = Month.values()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = Month.of(selectedMonth).getDisplayName(TextStyle.SHORT, Locale("pt", "BR")).replaceFirstChar { it.uppercase() },
            onValueChange = {},
            readOnly = true,
            label = { Text("Mês") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(),
            textStyle = MaterialTheme.typography.bodySmall
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            months.forEach { month ->
                DropdownMenuItem(
                    text = { Text(month.getDisplayName(TextStyle.FULL, Locale("pt", "BR")).replaceFirstChar { it.uppercase() }) },
                    onClick = {
                        onMonthSelected(month.value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDropdown(
    selectedDate: LocalDate,
    onDaySelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val daysInMonth = selectedDate.lengthOfMonth()
    val days = (1..daysInMonth).toList()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedDate.dayOfMonth.toString(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Dia") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(),
            textStyle = MaterialTheme.typography.bodySmall
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            days.forEach { day ->
                DropdownMenuItem(
                    text = { Text(day.toString()) },
                    onClick = {
                        onDaySelected(day)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarHeader(
    viewMode: CalendarViewMode,
    onViewModeChange: (CalendarViewMode) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = viewMode == CalendarViewMode.WEEKLY,
            onClick = { onViewModeChange(CalendarViewMode.WEEKLY) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Text("Semanal")
        }
        SegmentedButton(
            selected = viewMode == CalendarViewMode.MONTHLY,
            onClick = { onViewModeChange(CalendarViewMode.MONTHLY) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Text("Mensal")
        }
    }
}

@Composable
fun ObservationSection(
    observation: String,
    onObservationChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = observation,
            onValueChange = onObservationChange,
            label = { Text("Observações do Dia") },
            modifier = Modifier.weight(1f),
            maxLines = 3
        )
        IconButton(
            onClick = onSave,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(Icons.Default.Save, contentDescription = "Salvar Descrição")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialTime: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { 
                onConfirm(LocalTime.of(timeState.hour, timeState.minute)) 
            }) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        text = {
            TimePicker(state = timeState)
        }
    )
}
