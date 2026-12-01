package org.hisp.dhis.lib.expression.function

import org.hisp.dhis.lib.expression.spi.InvalidArgumentException
import org.hisp.dhis.lib.expression.Expression
import org.hisp.dhis.lib.expression.ExpressionMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Test of the `d2:zScoreHFA` function.
 *
 * @author Jan Bernitt
 */
internal class ZScoreHFATest {

    @Test
    fun testZScoreHFA_Null() {
        val ex = assertFailsWith(InvalidArgumentException::class) {evaluate("d2:zScoreHFA(30, 88.5, null)")}
        assertEquals("d2:zScoreHFA: gender must not be null", ex.message)
        val ex2 = assertFailsWith(InvalidArgumentException::class) {evaluate("d2:zScoreHFA(30, null, \"m\")")}
        assertEquals("d2:zScoreHFA: height must not be null", ex2.message)
        val ex3 = assertFailsWith(InvalidArgumentException::class) {evaluate("d2:zScoreHFA(null, 88.5, \"m\")")}
        assertEquals("d2:zScoreHFA: ageInMonths must not be null", ex3.message)
    }

    @Test
    fun testZScoreHFA_Male() {
        assertEquals(-1.01, evaluate("d2:zScoreHFA(30, 88.5, \"m\")"))
        assertEquals(1.0, evaluate("d2:zScoreHFA(20, 87, \"male\")"))
    }

    @Test
    fun testZScoreHFA_Female() {
        assertEquals(-2.02, evaluate("d2:zScoreHFA(10, 66.5, \"f\")"))
        assertEquals(-3.0, evaluate("d2:zScoreHFA(30.0, 80.1, \"female\")"))
    }

    @Test
    fun testZScoreHFA_LengthToHeightSwitchAt24Months() {
        // below 24 months the WHO length-for-age table applies, from 24 months the height-for-age table
        assertEquals(0.15, evaluate("d2:zScoreHFA(23, 86.0, \"f\")"))
        assertEquals(0.09, evaluate("d2:zScoreHFA(24, 86.0, \"f\")"))
        assertEquals(-0.31, evaluate("d2:zScoreHFA(23, 86.0, \"m\")"))
        assertEquals(-0.37, evaluate("d2:zScoreHFA(24, 86.0, \"m\")"))
    }

    @Test
    fun testZScoreHFA_TableBounds() {
        assertEquals(0.01, evaluate("d2:zScoreHFA(0, 49.9, \"m\")"))
        assertEquals(0.0, evaluate("d2:zScoreHFA(60, 109.4, \"f\")"))
    }

    @Test
    fun testZScoreHFA_BeyondThreeSD() {
        assertEquals(-4.52, evaluate("d2:zScoreHFA(12, 65.0, \"m\")"))
        assertEquals(4.27, evaluate("d2:zScoreHFA(12, 85.0, \"f\")"))
    }

    @Test
    fun testZScoreHFA_FiveToNineteenYears() {
        // WHO growth reference 2007
        assertEquals(0.01, evaluate("d2:zScoreHFA(61, 110.3, \"m\")"))
        assertEquals(0.0, evaluate("d2:zScoreHFA(61, 109.6, \"f\")"))
        assertEquals(-1.03, evaluate("d2:zScoreHFA(150, 145.0, \"m\")"))
        assertEquals(-2.03, evaluate("d2:zScoreHFA(150, 140.0, \"f\")"))
        assertEquals(-0.01, evaluate("d2:zScoreHFA(228, 176.5, \"m\")"))
        assertEquals(-2.01, evaluate("d2:zScoreHFA(228, 150.0, \"f\")"))
        assertEquals(-3.71, evaluate("d2:zScoreHFA(180, 140.0, \"m\")"))
        assertEquals(3.39, evaluate("d2:zScoreHFA(180, 185.0, \"f\")"))
    }

    @Test
    fun testZScoreHFA_UnknownAge() {
        for (age in listOf("-1", "6.5", "229")) {
            val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreHFA($age, 120, \"m\")") }
            assertEquals("d2:zScoreHFA: ageInMonths $age is not a whole month in 0-228", ex.message)
            assertEquals("ageInMonths", ex.parameter)
        }
    }

    @Test
    fun testZScoreHFA_GenderCodes() {
        val boy = evaluate("d2:zScoreHFA(12, 75, \"m\")")
        val girl = evaluate("d2:zScoreHFA(12, 75, \"f\")")
        for (code in listOf("male", "MALE", "Male", "ma", "m", "M", "0", "false"))
            assertEquals(boy, evaluate("d2:zScoreHFA(12, 75, \"$code\")"), code)
        for (code in listOf("female", "FEMALE", "Female", "fe", "f", "F", "1", "true"))
            assertEquals(girl, evaluate("d2:zScoreHFA(12, 75, \"$code\")"), code)
    }

    @Test
    fun testZScoreHFA_UnknownGender() {
        for (code in listOf("x", "fem", "mALE", "2", " m")) {
            val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreHFA(12, 75, \"$code\")") }
            assertEquals("d2:zScoreHFA: gender $code is not a known gender code", ex.message)
            assertEquals("gender", ex.parameter)
        }
    }

    @Test
    fun testZScoreHFA_InvalidMeasurement() {
        for (measurement in listOf("0", "-5", "1/0", "-1/0")) {
            val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreHFA(12, $measurement, \"m\")") }
            assertEquals("height", ex.parameter)
        }
        val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreHFA(12, -5, \"m\")") }
        assertEquals("d2:zScoreHFA: height -5 must be a number greater than 0", ex.message)
    }

    private fun evaluate(expression: String): Any? {
        return Expression(expression, ExpressionMode.RULE_ENGINE_ACTION).evaluate()
    }
}