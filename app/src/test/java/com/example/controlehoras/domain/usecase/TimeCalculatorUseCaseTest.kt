package com.example.controlehoras.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeCalculatorUseCaseTest {

    private val useCase = TimeCalculatorUseCase()
    private val standardDay = 480 // 8 hours
    private val tolerance = 10

    @Test
    fun `when work is within positive tolerance, balance should be zero`() {
        val worked = 490 // +10 min
        val result = useCase.calculateDailyBalance(worked, standardDay, tolerance)
        assertEquals(0, result)
    }

    @Test
    fun `when work is within negative tolerance, balance should be zero`() {
        val worked = 470 // -10 min
        val result = useCase.calculateDailyBalance(worked, standardDay, tolerance)
        assertEquals(0, result)
    }

    @Test
    fun `when work exceeds positive tolerance, balance should be the full difference`() {
        val worked = 491 // +11 min
        val result = useCase.calculateDailyBalance(worked, standardDay, tolerance)
        assertEquals(11, result)
    }

    @Test
    fun `when work exceeds negative tolerance, balance should be the full difference`() {
        val worked = 469 // -11 min
        val result = useCase.calculateDailyBalance(worked, standardDay, tolerance)
        assertEquals(-11, result)
    }

    @Test
    fun `when work is exactly the standard, balance should be zero`() {
        val worked = 480
        val result = useCase.calculateDailyBalance(worked, standardDay, tolerance)
        assertEquals(0, result)
    }
}