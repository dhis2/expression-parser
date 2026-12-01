package org.hisp.dhis.lib.expression

import org.hisp.dhis.lib.expression.spi.ExpressionData
import org.hisp.dhis.lib.expression.spi.IllegalExpressionException
import org.hisp.dhis.lib.expression.spi.TypeCoercionException
import org.hisp.dhis.lib.expression.spi.ValueType
import org.hisp.dhis.lib.expression.spi.VariableValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests that a value of the wrong type is reported as a problem of the data ([TypeCoercionException]) when it comes
 * from the evaluation data, and as a problem of the expression ([IllegalExpressionException]) when it comes only
 * from literals.
 */
internal class TypeCoercionExpressionTest {

    @Test
    fun testVariableValueOfWrongType() {
        val ex = assertFailsWith(TypeCoercionException::class) { evaluate("d2:floor(#{age})", "abc") }
        assertEquals("Failed to coerce value 'abc' (STRING) to Double in expression: #{age}", ex.message)
        assertEquals("abc", ex.value)
        assertEquals("STRING", ex.valueType)
        assertEquals("Double", ex.targetType)
        assertFalse(IllegalExpressionException::class.isInstance(ex))
    }

    @Test
    fun testVariableValueOfWrongTypeInOperator() {
        assertFailsWith(TypeCoercionException::class) { evaluate("#{age} + 1", "abc") }
        assertFailsWith(TypeCoercionException::class) { evaluate("d2:addDays(#{age}, 1)", "not a date") }
    }

    @Test
    fun testVariableValueOfWrongTypeInNestedExpression() {
        // the wrong typed value comes from data even if wrapped in a function with literal arguments
        assertFailsWith(TypeCoercionException::class) { evaluate("d2:concatenate(#{age}, 'x') + 1", "1") }
    }

    @Test
    fun testLiteralOfWrongType() {
        val ex = assertFailsWith(IllegalExpressionException::class) { evaluate("d2:floor('abc')", "1") }
        assertEquals("Failed to coerce value 'abc' (String) to Double in expression: 'abc'", ex.message)
        assertFailsWith(IllegalExpressionException::class) { evaluate("d2:concatenate('a', 'b') + 1", "1") }
    }

    @Test
    fun testVariableValueOfRightType() {
        assertEquals(3.0, evaluate("d2:floor(#{age})", "3.7"))
        assertTrue(evaluate("#{age} > 2", "3") as Boolean)
    }

    private fun evaluate(expression: String, age: String): Any? {
        val data = ExpressionData().copy(
            programRuleVariableValues = mapOf("age" to VariableValue(ValueType.STRING, age, listOf(), null)))
        return Expression(expression, ExpressionMode.RULE_ENGINE_ACTION).evaluate(data)
    }
}
