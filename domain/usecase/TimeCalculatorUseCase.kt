package com.example.controlehoras.domain.usecase

import java.time.Duration
import kotlin.math.abs

class TimeCalculatorUseCase {
    
    /**
     * Calcula o saldo do dia com base na jornada padrão e tolerância.
     * @param totalMinutesWorked Total de minutos trabalhados no dia.
     * @param standardDayMinutes Jornada diária padrão em minutos (ex: 480 para 8h).
     * @param toleranceMinutes Tolerância permitida em minutos (ex: 10).
     * @return O saldo de minutos do dia. Retorna 0 se estiver dentro da tolerância.
     *         Se exceder a tolerância, retorna a diferença INTEGRAL.
     */
    fun calculateDailyBalance(
        totalMinutesWorked: Int,
        standardDayMinutes: Int,
        toleranceMinutes: Int
    ): Int {
        val difference = totalMinutesWorked - standardDayMinutes
        
        // Regra de Threshold (Tolerância)
        // Se a diferença for de até 10 minutos (positiva ou negativa), o saldo é ZERO.
        return if (abs(difference) <= toleranceMinutes) {
            0
        } else {
            // Se exceder a tolerância, o saldo é a diferença integral (ex: 8:11 = +11min)
            difference
        }
    }

    /**
     * Formata minutos em string HH:mm respeitando o sinal.
     */
    fun formatMinutes(minutes: Int): String {
        val absMinutes = abs(minutes)
        val h = absMinutes / 60
        val m = absMinutes % 60
        val sign = if (minutes < 0) "-" else if (minutes > 0) "+" else ""
        return "$sign${String.format("%02d:%02d", h, m)}"
    }
}