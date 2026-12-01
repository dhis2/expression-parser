package org.hisp.dhis.lib.expression.spi

/**
 * Thrown during evaluation when the expression is valid but a function rejects the value of one of its arguments,
 * for example an age that is not covered by the WHO z-score tables.
 *
 * It deliberately extends [IllegalArgumentException] and not [IllegalExpressionException]: the expression is fine,
 * it is the input data that is outside what the function accepts.
 *
 * @param function the name of the function as used in expressions, e.g. `d2:zScoreWFA`
 * @param parameter the name of the rejected parameter, e.g. `ageInMonths`
 * @param value the rejected value, null if the argument was missing
 * @param reason why the value was rejected, e.g. `is not a whole month in 0-120`
 */
class InvalidArgumentException(
    val function: String,
    val parameter: String,
    val value: Any?,
    val reason: String,
    cause: Throwable? = null
) : IllegalArgumentException(message(function, parameter, value, reason), cause) {

    private companion object {
        fun message(function: String, parameter: String, value: Any?, reason: String): String {
            return if (value == null) "$function: $parameter $reason"
            else "$function: $parameter ${format(value)} $reason"
        }

        fun format(value: Any): String {
            return if (value is Double && value.isFinite() && value % 1.0 == 0.0) value.toLong().toString()
            else value.toString()
        }
    }
}
