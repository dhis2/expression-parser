package org.hisp.dhis.lib.expression.math

import org.hisp.dhis.lib.expression.spi.InvalidArgumentException
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.round

/**
 * @author Zubair Asghar (original in rule engine)
 * @author Jan Bernitt (imported into expression parser)
 */
object ZScore {

    fun value(mode: Mode, parameter: Number?, weight: Number?, gender: String?): Double {
        if (parameter == null) throw InvalidArgumentException(mode.function, mode.parameter, null, "must not be null")
        if (weight == null) throw InvalidArgumentException(mode.function, mode.measurement, null, "must not be null")
        if (gender == null) throw InvalidArgumentException(mode.function, "gender", null, "must not be null")
        val genderIndex = when (gender) {
            in GENDER_MALE_CODES -> 0
            in GENDER_FEMALE_CODES -> 1
            else -> throw InvalidArgumentException(mode.function, "gender", gender, "is not a known gender code")
        }
        checkParameter(mode, genderIndex, parameter.toDouble())
        checkMeasurement(mode, weight.toDouble())
        val z = getZScore(mode, parameter, weight, genderIndex)
        // safety net: the checks above should make a non-finite result impossible
        if (!z.isFinite()) throw InvalidArgumentException(mode.function, mode.measurement, weight.toDouble(),
            "gives no finite z-score")
        return z
    }

    /**
     * Rejects a measurement (weight or height) for which the LMS method gives no meaningful z-score.
     */
    private fun checkMeasurement(mode: Mode, measurement: Double) {
        if (!measurement.isFinite() || measurement <= 0.0) throw InvalidArgumentException(mode.function,
            mode.measurement, measurement, "must be a number greater than 0")
    }

    /**
     * Rejects a parameter (age or height) for which the WHO tables have no data,
     * naming the valid range so the cause is clear to whoever entered the value.
     */
    private fun checkParameter(mode: Mode, gender: Int, parameter: Double) {
        val range = mode.range(gender)
        val inRange = parameter >= range.start && parameter <= range.endInclusive // false for NaN
        if (mode == Mode.WFH) {
            if (!inRange) throw InvalidArgumentException(mode.function, mode.parameter, parameter,
                "is not in ${format(range.start)}-${format(range.endInclusive)} cm")
        } else if (!inRange || parameter % 1.0 != 0.0) {
            throw InvalidArgumentException(mode.function, mode.parameter, parameter,
                "is not a whole month in ${format(range.start)}-${format(range.endInclusive)}")
        }
    }

    private fun format(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }

    private val GENDER_MALE_CODES = setOf("male", "MALE", "Male", "ma", "m", "M", "0", "false")
    private val GENDER_FEMALE_CODES = setOf("female", "FEMALE", "Female", "fe", "f", "F", "1", "true")

    /**
     * Weight-for-height switches from the WHO weight-for-length to the weight-for-height standard at this height (cm).
     */
    private const val WFH_HEIGHT_STANDARD_FROM = 87.0

    private fun getZScore(mode: Mode, parameter: Number, measurement: Number, gender: Int): Double {
        val table = if (gender == 1) mode.girl else mode.boy
        val lms = if (mode == Mode.WFH) getInterpolatedRow(table, gender, parameter.toDouble())
                  else getRow(table, gender, parameter.toFloat())
        return getZScore(lms, measurement.toDouble())
    }

    private fun getRow(table: Map<ZScoreTable.Key, ZScoreTable.Lms>, gender: Int, parameter: Float): ZScoreTable.Lms {
        return table[ZScoreTable.Key(gender, parameter)]
            // the parameter was checked to be in range, so a missing row is a gap in the table data
            ?: throw IllegalStateException("No z-score table row for gender $gender and parameter $parameter")
    }

    /**
     * Like WHO Anthro, a length/height between two 0.1 cm rows linearly interpolates the L, M and S of those rows.
     * Interpolation never crosses the switch from the weight-for-length to the weight-for-height standard:
     * just below it the weight-for-length curve is extended from its last two rows instead.
     */
    private fun getInterpolatedRow(table: Map<ZScoreTable.Key, ZScoreTable.Lms>, gender: Int, height: Double): ZScoreTable.Lms {
        val tenths = floor(height * 10 + 1e-9)
        val fraction = height * 10 - tenths
        val lower = getRow(table, gender, (tenths / 10).toFloat())
        if (fraction < 1e-9) {
            return lower
        }
        val upper = if ((tenths + 1) / 10 == WFH_HEIGHT_STANDARD_FROM) {
            val previous = getRow(table, gender, ((tenths - 1) / 10).toFloat())
            ZScoreTable.Lms(2 * lower.l - previous.l, 2 * lower.m - previous.m, 2 * lower.s - previous.s)
        } else getRow(table, gender, ((tenths + 1) / 10).toFloat())
        return ZScoreTable.Lms(
            lower.l + fraction * (upper.l - lower.l),
            lower.m + fraction * (upper.m - lower.m),
            lower.s + fraction * (upper.s - lower.s))
    }

    /**
     * WHO LMS method, with the WHO restricted application beyond +/-3 SD: outside that range the
     * z-score continues in steps of the distance between the 2nd and 3rd SD.
     */
    private fun getZScore(lms: ZScoreTable.Lms, measurement: Double): Double {
        var z = if (lms.l == 0.0) ln(measurement / lms.m) / lms.s
                else ((measurement / lms.m).pow(lms.l) - 1) / (lms.l * lms.s)
        if (z > 3) {
            val sd3 = measurementAt(lms, 3.0)
            z = 3 + (measurement - sd3) / (sd3 - measurementAt(lms, 2.0))
        }
        else if (z < -3) {
            val sd3neg = measurementAt(lms, -3.0)
            z = -3 + (measurement - sd3neg) / (measurementAt(lms, -2.0) - sd3neg)
        }
        val rounded = round(z * 100) / 100
        // avoid returning -0.0 for slightly negative values
        return if (rounded == 0.0) 0.0 else rounded
    }

    private fun measurementAt(lms: ZScoreTable.Lms, z: Double): Double {
        return if (lms.l == 0.0) lms.m * exp(lms.s * z)
               else lms.m * (1 + lms.l * lms.s * z).pow(1 / lms.l)
    }

    /**
     * @param function the expression function name, used in error messages
     * @param parameter the name of the table parameter (age or height), as in the function signature
     * @param measurement the name of the measured value, as in the function signature
     */
    enum class Mode(
        val boy: Map<ZScoreTable.Key, ZScoreTable.Lms>,
        val girl: Map<ZScoreTable.Key, ZScoreTable.Lms>,
        internal val function: String,
        internal val parameter: String,
        internal val measurement: String
    ) {
        WFA(ZScoreTable.Z_SCORE_WFA_TABLE_BOY, ZScoreTable.Z_SCORE_WFA_TABLE_GIRL, "d2:zScoreWFA", "ageInMonths", "weight"),
        HFA(ZScoreTable.Z_SCORE_HFA_TABLE_BOY, ZScoreTable.Z_SCORE_HFA_TABLE_GIRL, "d2:zScoreHFA", "ageInMonths", "height"),
        WFH(ZScoreTable.Z_SCORE_WFH_TABLE_BOY, ZScoreTable.Z_SCORE_WFH_TABLE_GIRL, "d2:zScoreWFH", "height", "weight");

        private val boyRange by lazy { rangeOf(boy) }
        private val girlRange by lazy { rangeOf(girl) }

        /**
         * @return the min and max parameter value covered by the table for the gender (0 = boy, 1 = girl)
         */
        internal fun range(gender: Int): ClosedFloatingPointRange<Double> = if (gender == 1) girlRange else boyRange

        private fun rangeOf(table: Map<ZScoreTable.Key, ZScoreTable.Lms>): ClosedFloatingPointRange<Double> {
            // Float keys like 45.1f must not show as 45.099998, so go through the decimal string
            val params = table.keys.map { it.parameter.toString().toDouble() }
            return params.min()..params.max()
        }
    }
}
