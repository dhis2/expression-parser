package org.hisp.dhis.lib.expression.spi

/**
 * Thrown during evaluation when a function needs [ExpressionData.supplementaryValues] that the caller did not provide,
 * for example the user roles for `d2:hasUserRole`.
 *
 * It deliberately extends [IllegalArgumentException] and not [IllegalExpressionException]: the expression is fine,
 * it is the data passed for the evaluation that is incomplete.
 *
 * @param function the name of the function as used in expressions, e.g. `d2:hasUserRole`
 * @param key the [ExpressionData.supplementaryValues] key that is missing, e.g. `USER_ROLES`
 */
class MissingSupplementaryDataException(
    val function: String,
    val key: String
) : IllegalArgumentException("$function: supplementary data $key for the user needs to be provided")
