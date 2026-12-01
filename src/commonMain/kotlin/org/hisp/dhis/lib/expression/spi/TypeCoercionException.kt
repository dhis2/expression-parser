package org.hisp.dhis.lib.expression.spi

/**
 * Thrown during evaluation when a value that comes from the evaluation data (a variable, data item or named value)
 * cannot be converted to the type the expression needs, for example a variable with value `abc` used as a number.
 *
 * It deliberately extends [IllegalArgumentException] and not [IllegalExpressionException]: the expression is fine,
 * it is the data that has a value of the wrong type. When the value comes only from literals of the expression
 * itself (e.g. `d2:floor('abc')`) the expression is wrong and an [IllegalExpressionException] is thrown instead.
 *
 * @param value the value that could not be converted
 * @param valueType the simple name of the type of the value, empty for null
 * @param targetType the name of the type the value was converted to, e.g. `Double`
 * @param expression the (normalised) expression that produced the value
 */
class TypeCoercionException(
    val value: Any?,
    val valueType: String,
    val targetType: String,
    val expression: String,
    cause: Throwable? = null
) : IllegalArgumentException(
    "Failed to coerce value '$value' ($valueType) to $targetType in expression: $expression", cause)
