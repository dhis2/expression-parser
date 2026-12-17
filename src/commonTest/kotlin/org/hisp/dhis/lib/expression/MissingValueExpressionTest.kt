package org.hisp.dhis.lib.expression

import org.hisp.dhis.lib.expression.spi.ExpressionData
import org.hisp.dhis.lib.expression.spi.InvalidArgumentException
import org.hisp.dhis.lib.expression.spi.ValueType
import org.hisp.dhis.lib.expression.spi.VariableValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/**
 * Tests that a NUMBER program rule variable without a value is treated as missing (`null`) and not replaced by `0`,
 * while BOOLEAN and STRING variables keep their defaults (`false` and `''`).
 */
internal class MissingValueExpressionTest {

    @Test
    fun shouldRejectZScoreWhenWeightIsMissing() {
        val ex = assertFailsWith(InvalidArgumentException::class) {
            evaluate("d2:zScoreWFA(#{age}, #{weight}, #{sex})", "weight")
        }
        assertEquals("d2:zScoreWFA: weight must not be null", ex.message)
    }

    @Test
    fun shouldRejectZScoreWhenAgeIsMissing() {
        val ex = assertFailsWith(InvalidArgumentException::class) {
            evaluate("d2:zScoreHFA(#{age}, #{height}, #{sex})", "age")
        }
        assertEquals("d2:zScoreHFA: ageInMonths must not be null", ex.message)
    }

    @Test
    fun shouldRejectZScoreWhenHeightIsMissing() {
        val ex = assertFailsWith(InvalidArgumentException::class) {
            evaluate("d2:zScoreWFH(#{height}, #{weight}, #{sex})", "height")
        }
        assertEquals("d2:zScoreWFH: height must not be null", ex.message)
    }

    @Test
    fun shouldRejectZScoreWhenSexIsMissing() {
        // a missing STRING keeps its default '', which is not a gender code (so it is never taken as female)
        val ex = assertFailsWith(InvalidArgumentException::class) {
            evaluate("d2:zScoreWFA(#{age}, #{weight}, #{sex})", "sex")
        }
        assertEquals("d2:zScoreWFA: gender  is not a known gender code", ex.message)
    }

    @Test
    fun shouldComputeZScoreWhenAllInputsArePresent() {
        assertEquals(0.05, evaluate("d2:zScoreWFA(#{age}, #{weight}, #{sex})"))
    }

    @Test
    fun shouldEvaluateToNullWhenNumberVariableIsMissing() {
        assertNull(evaluate("#{weight}", "weight"))
    }

    @Test
    fun shouldEvaluateToDefaultWhenBooleanOrStringVariableIsMissing() {
        assertEquals("", evaluate("#{sex}", "sex"))
        assertEquals(false, evaluate("#{flag}", "flag"))
    }

    @Test
    fun shouldEvaluateToNullWhenArithmeticOperandIsMissing() {
        assertNull(evaluate("#{weight} + 1", "weight"))
        assertNull(evaluate("1 - #{weight}", "weight"))
        assertNull(evaluate("#{weight} * #{age}", "weight"))
        assertNull(evaluate("#{weight} / 2", "weight"))
        assertNull(evaluate("#{weight} % 2", "weight"))
        assertNull(evaluate("#{weight} ^ 2", "weight"))
        assertNull(evaluate("-#{weight}", "weight"))
        assertNull(evaluate("d2:modulus(#{weight}, 2)", "weight"))
    }

    @Test
    fun shouldEvaluateNumberFunctionToNullWhenArgumentIsMissing() {
        assertNull(evaluate("d2:floor(#{weight})", "weight"))
        assertNull(evaluate("d2:ceil(#{weight})", "weight"))
        assertNull(evaluate("d2:round(#{weight}, 1)", "weight"))
        assertNull(evaluate("d2:exponent(#{weight}, 2)", "weight"))
        assertNull(evaluate("d2:exponent(2, #{weight})", "weight"))
    }

    @Test
    fun shouldEvaluateComparisonToNullWhenOperandIsMissing() {
        // DHIS2-19802: #{weight} < 3000 must not be true when weight is missing
        assertNull(evaluate("#{weight} < 3000", "weight"))
        assertNull(evaluate("#{weight} <= 3000", "weight"))
        assertNull(evaluate("#{weight} > 0", "weight"))
        assertNull(evaluate("#{weight} >= 0", "weight"))
    }

    @Test
    fun shouldTakeElseBranchWhenOrderingWithMissingNumberIsUnknown() {
        assertEquals("else", evaluate("d2:condition('#{weight} < 5', 'then', 'else')", "weight"))
        assertEquals("else", evaluate("d2:condition('#{weight} > 5', 'then', 'else')", "weight"))
        assertEquals("else", evaluate("d2:condition('#{weight} <= 5', 'then', 'else')", "weight"))
        assertEquals("else", evaluate("d2:condition('#{weight} >= 5', 'then', 'else')", "weight"))
    }

    @Test
    fun shouldEvaluateNegatedOrderingToNullWhenNumberOperandIsMissing() {
        assertNull(evaluate("!(#{weight} < 5)", "weight"))
        assertNull(evaluate("!(#{weight} > 5)", "weight"))
        assertEquals("else", evaluate("d2:condition('!(#{weight} < 5)', 'then', 'else')", "weight"))
    }

    @Test
    fun shouldNotSatisfyComplementaryOrderingsWhenNumberOperandIsMissing() {
        // neither half of a split range is satisfied by a missing value
        assertNull(evaluate("#{weight} < 5 || #{weight} >= 5", "weight"))
        assertEquals("else", evaluate("d2:condition('#{weight} < 5 || #{weight} >= 5', 'then', 'else')", "weight"))
    }

    @Test
    fun shouldEvaluateOrderingWhenNumberIsPresent() {
        assertEquals(false, evaluate("#{weight} < 5"))
        assertEquals(true, evaluate("#{weight} > 5"))
        assertEquals("then", evaluate("d2:condition('#{weight} > 5', 'then', 'else')"))
        assertEquals(true, evaluate("!(#{weight} < 5)"))
    }

    @Test
    fun shouldEvaluateEqualityToNullWhenNumberOperandIsMissing() {
        assertNull(evaluate("#{weight} == 0", "weight"))
        assertNull(evaluate("#{weight} != 0", "weight"))
        assertNull(evaluate("#{weight} != 5", "weight"))
        assertNull(evaluate("0 == #{weight}", "weight"))
        assertNull(evaluate("!(#{weight} == 0)", "weight"))
    }

    @Test
    fun shouldReturnUnknownWhenBothNumberOperandsAreMissing() {
        assertNull(evaluate("#{weight} == #{age}", "weight", "age"))
        assertNull(evaluate("#{weight} != #{age}", "weight", "age"))
        assertNull(evaluate("#{weight} <= #{age}", "weight", "age"))
        assertNull(evaluate("#{weight} >= #{age}", "weight", "age"))
        assertNull(evaluate("#{weight} < #{age}", "weight", "age"))
        assertNull(evaluate("#{weight} > #{age}", "weight", "age"))
        assertEquals("else", evaluate("d2:condition('#{weight} == #{age}', 'then', 'else')", "weight", "age"))
        assertEquals("else", evaluate("d2:condition('#{weight} <= #{age}', 'then', 'else')", "weight", "age"))
        assertEquals("else", evaluate("d2:condition('#{weight} < #{age}', 'then', 'else')", "weight", "age"))
    }

    @Test
    fun shouldEvaluateOrderingToNullWhenOnlyOneNumberOperandIsMissing() {
        assertNull(evaluate("#{weight} <= #{age}", "weight"))
        assertNull(evaluate("#{weight} >= #{age}", "age"))
        assertNull(evaluate("#{weight} < #{age}", "age"))
        assertNull(evaluate("#{weight} > #{age}", "weight"))
    }

    @Test
    fun shouldApplyThreeValuedAnd() {
        assertEquals(true, evaluate("true && true"))
        assertEquals(false, evaluate("true && false"))
        assertEquals(false, evaluate("false && true"))
        assertEquals(false, evaluate("false && false"))
        assertNull(evaluate("#{weight} > 0 && #{weight} < 5", "weight"))
        assertNull(evaluate("true && #{weight} > 0", "weight"))
        assertEquals(false, evaluate("false && #{weight} > 0", "weight"))
        assertEquals(true, evaluate("#{weight} > 5 && #{age} > 5"))
    }

    @Test
    fun shouldTakeElseBranchWhenEqualityWithMissingNumberIsUnknown() {
        assertEquals("else", evaluate("d2:condition('#{weight} != 0', 'then', 'else')", "weight"))
        assertEquals("else", evaluate("d2:condition('#{weight} == 0', 'then', 'else')", "weight"))
    }

    @Test
    fun shouldKeepEqualityWithDefaultWhenBooleanOrStringIsMissing() {
        assertEquals(true, evaluate("#{sex} == ''", "sex"))
        assertEquals(false, evaluate("#{sex} != ''", "sex"))
        assertEquals(true, evaluate("#{flag} == false", "flag"))
        assertEquals(true, evaluate("!#{flag}", "flag"))
        assertEquals(true, evaluate("#{sex} < 'z'", "sex"))
    }

    @Test
    fun shouldEvaluateEqualityWhenNumberIsPresent() {
        assertEquals(true, evaluate("#{weight} == 9"))
        assertEquals(false, evaluate("#{weight} != 9"))
        assertEquals(true, evaluate("#{weight} != 0"))
    }

    @Test
    fun shouldApplyThreeValuedLogicWhenComparisonWithMissingNumberIsUnknown() {
        assertNull(evaluate("#{weight} > 0 && true", "weight"))
        assertEquals(false, evaluate("#{weight} > 0 && false", "weight"))
        assertEquals(true, evaluate("#{weight} > 0 || true", "weight"))
        assertNull(evaluate("#{weight} > 0 || false", "weight"))
    }

    @Test
    fun shouldTreatComparisonWithNullLiteralAsPresenceCheck() {
        assertEquals(true, evaluate("#{weight} != null"))
        assertEquals(false, evaluate("#{weight} == null"))
        assertEquals(true, evaluate("!(#{weight} == null)"))
        assertEquals(false, evaluate("#{weight} != null", "weight"))
        assertEquals(true, evaluate("#{weight} == null", "weight"))
        assertEquals(true, evaluate("null == #{weight}", "weight"))
        assertEquals(true, evaluate("#{sex} != null"))
        assertEquals(true, evaluate("null == null"))
        assertEquals(false, evaluate("null != null"))
    }

    private fun evaluate(expression: String, vararg missing: String): Any? {
        val values = mapOf(
            "age" to VariableValue(ValueType.NUMBER, "12", listOf("12"), null),
            "weight" to VariableValue(ValueType.NUMBER, "9", listOf("9"), null),
            "height" to VariableValue(ValueType.NUMBER, "75", listOf("75"), null),
            "sex" to VariableValue(ValueType.STRING, "female", listOf("female"), null),
            "flag" to VariableValue(ValueType.BOOLEAN, "true", listOf("true"), null)
        ).mapValues { (name, value) -> if (name in missing) VariableValue(value.valueType) else value }
        val data = ExpressionData().copy(programRuleVariableValues = values)
        return Expression(expression, ExpressionMode.RULE_ENGINE_ACTION).evaluate(data)
    }
}
