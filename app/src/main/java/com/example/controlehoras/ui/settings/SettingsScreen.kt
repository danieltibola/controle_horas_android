package com.example.controlehoras.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    selectedDate: LocalDate
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var workDayInput by remember(settings.standardWorkDayMinutes) { 
        mutableStateOf((settings.standardWorkDayMinutes / 60).toString()) 
    }
    var toleranceInput by remember(settings.toleranceMinutes) { 
        mutableStateOf(settings.toleranceMinutes.toString()) 
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Configurações de Jornada", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = workDayInput,
            onValueChange = { workDayInput = it },
            label = { Text("Carga Horária Diária (Horas)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = toleranceInput,
            onValueChange = { toleranceInput = it },
            label = { Text("Tolerância (Minutos)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val hours = workDayInput.toIntOrNull() ?: 8
                val tolerance = toleranceInput.toIntOrNull() ?: 10
                viewModel.updateSettings(hours * 60, tolerance)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salvar Configurações")
        }

        Divider(modifier = Modifier.padding(vertical = 8.dp))

        Text("Exportação de Dados", style = MaterialTheme.typography.titleLarge)

        Button(
            onClick = { viewModel.exportMonthCsv(context, selectedDate) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Text("Exportar Dados Mês Selecionado")
        }
    }
}
