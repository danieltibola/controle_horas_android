package com.example.controlehoras.domain.usecase

import kotlin.math.abs

class TimeCalculatorUseCase {
    /**
     * Calcula o saldo do dia com base na jornada padrão e tolerância.
     * @param totalMinutesWorked Total de minutos trabalhados no dia.
     * @param standardDayMinutes Jornada diária padrão em minutos (ex: 480 para 8h).
     * @param toleranceMinutes Tolerância permitida em minutos (ex: 10).
     * @return O saldo de minutos do dia. Retorna 0 se estiver dentro da tolerância.
     */
    fun calculateDailyBalance(
        totalMinutesWorked: Int,
        standardDayMinutes: Int,
        toleranceMinutes: Int
    ): Int {
        val difference = totalMinutesWorked - standardDayMinutes
        
        return if (abs(difference) <= toleranceMinutes) {
            0
        } else {
            difference
        }
    }
}