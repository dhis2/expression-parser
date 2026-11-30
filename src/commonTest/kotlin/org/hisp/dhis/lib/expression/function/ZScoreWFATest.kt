package org.hisp.dhis.lib.expression.function

import org.hisp.dhis.lib.expression.spi.InvalidArgumentException
import org.hisp.dhis.lib.expression.Expression
import org.hisp.dhis.lib.expression.ExpressionMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Test of the `d2:zScoreWFA` function.
 *
 * @author Jan Bernitt
 */
internal class ZScoreWFATest {

    @Test
    fun testZScoreHFA_Null() {
        val ex = assertFailsWith(InvalidArgumentException::class) {evaluate("d2:zScoreWFA(30, 88.5, null)")}
        assertEquals("d2:zScoreWFA: gender must not be null", ex.message)
        val ex2 = assertFailsWith(InvalidArgumentException::class) {evaluate("d2:zScoreWFA(30, null, \"m\")")}
        assertEquals("d2:zScoreWFA: weight must not be null", ex2.message)
        val ex3 = assertFailsWith(InvalidArgumentException::class) {evaluate("d2:zScoreWFA(null, 88.5, \"m\")")}
        assertEquals("d2:zScoreWFA: ageInMonths must not be null", ex3.message)
    }

    @Test
    fun testZScoreHFA_Male() {
        assertEquals(-2.97, evaluate("d2:zScoreWFA(30, 9.4, \"m\")"))
        assertEquals(1.01, evaluate("d2:zScoreWFA(20, 12.7, \"male\")"))
    }

    @Test
    fun testZScoreHFA_Female() {
        assertEquals(-1.97, evaluate("d2:zScoreWFA(10, 6.7, \"f\")"))
        assertEquals(3.01, evaluate("d2:zScoreWFA(30.0, 19.0, \"female\")"))
    }

    @Test
    fun testZScoreWFA_Month28Male() {
        assertEquals(-0.02, evaluate("d2:zScoreWFA(28, 12.9, \"m\")"))
        assertEquals(-2.21, evaluate("d2:zScoreWFA(28, 10.0, \"m\")"))
    }

    @Test
    fun testZScoreWFA_TableBounds() {
        assertEquals(-0.1, evaluate("d2:zScoreWFA(0, 3.3, \"m\")"))
        assertEquals(-0.01, evaluate("d2:zScoreWFA(60, 18.2, \"f\")"))
    }

    @Test
    fun testZScoreWFA_BeyondThreeSD() {
        // WHO restricted application: beyond +/-3 SD the z-score continues linearly
        assertEquals(-5.37, evaluate("d2:zScoreWFA(12, 5.0, \"m\")"))
        assertEquals(4.79, evaluate("d2:zScoreWFA(12, 16.0, \"f\")"))
    }

    @Test
    fun testZScoreWFA_FiveToTenYears() {
        // WHO growth reference 2007
        assertEquals(0.0, evaluate("d2:zScoreWFA(61, 18.5, \"m\")"))
        assertEquals(0.02, evaluate("d2:zScoreWFA(61, 18.3, \"f\")"))
        assertEquals(0.25, evaluate("d2:zScoreWFA(90, 25.0, \"m\")"))
        assertEquals(-1.1, evaluate("d2:zScoreWFA(90, 20.0, \"f\")"))
        assertEquals(0.01, evaluate("d2:zScoreWFA(120, 31.2, \"m\")"))
        assertEquals(1.23, evaluate("d2:zScoreWFA(120, 40.0, \"f\")"))
        assertEquals(-4.22, evaluate("d2:zScoreWFA(100, 15.0, \"m\")"))
        assertEquals(3.41, evaluate("d2:zScoreWFA(100, 50.0, \"f\")"))
    }

    @Test
    fun testZScoreWFA_UnknownAge() {
        for (age in listOf("-1", "6.5", "121")) {
            val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreWFA($age, 8, \"m\")") }
            assertEquals("d2:zScoreWFA: ageInMonths $age is not a whole month in 0-120", ex.message)
        }
    }

    @Test
    fun testZScoreWFA_UnknownAgeInNestedFunction() {
        // a nested failure must keep its type and message and not be reported as a coercion failure
        val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:round(d2:zScoreWFA(12.5, 8, \"m\"), 1)") }
        assertEquals("d2:zScoreWFA: ageInMonths 12.5 is not a whole month in 0-120", ex.message)
        assertEquals("d2:zScoreWFA", ex.function)
        assertEquals(12.5, ex.value)
    }

    @Test
    fun testZScoreWFA_GenderCodes() {
        val boy = evaluate("d2:zScoreWFA(12, 9, \"m\")")
        val girl = evaluate("d2:zScoreWFA(12, 9, \"f\")")
        for (code in listOf("male", "MALE", "Male", "ma", "m", "M", "0", "false"))
            assertEquals(boy, evaluate("d2:zScoreWFA(12, 9, \"$code\")"), code)
        for (code in listOf("female", "FEMALE", "Female", "fe", "f", "F", "1", "true"))
            assertEquals(girl, evaluate("d2:zScoreWFA(12, 9, \"$code\")"), code)
    }

    @Test
    fun testZScoreWFA_UnknownGender() {
        for (code in listOf("x", "fem", "mALE", "2", " m")) {
            val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreWFA(12, 9, \"$code\")") }
            assertEquals("d2:zScoreWFA: gender $code is not a known gender code", ex.message)
            assertEquals("gender", ex.parameter)
        }
    }

    @Test
    fun testZScoreWFA_InvalidMeasurement() {
        for (measurement in listOf("0", "-5", "1/0", "-1/0")) {
            val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreWFA(12, $measurement, \"m\")") }
            assertEquals("weight", ex.parameter)
        }
        val ex = assertFailsWith(InvalidArgumentException::class) { evaluate("d2:zScoreWFA(12, -5, \"m\")") }
        assertEquals("d2:zScoreWFA: weight -5 must be a number greater than 0", ex.message)
    }

    private fun evaluate(expression: String): Any? {
        return Expression(expression, ExpressionMode.RULE_ENGINE_ACTION).evaluate()
    }
}