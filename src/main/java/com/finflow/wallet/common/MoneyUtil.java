package com.finflow.wallet.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Helpers for working with monetary amounts stored as {@code long} minor units
 * (e.g. paise / cents). Storing integer minor units avoids floating-point drift,
 * the standard practice for financial systems.
 */
public final class MoneyUtil {

    private static final int MINOR_UNIT_SCALE = 2;
    private static final BigDecimal MINOR_FACTOR = BigDecimal.valueOf(100);

    private MoneyUtil() {
    }

    /** Convert a major-unit decimal (e.g. 12.34) into minor units (1234). */
    public static long toMinor(BigDecimal major) {
        return major.movePointRight(MINOR_UNIT_SCALE)
                .setScale(0, RoundingMode.HALF_EVEN)
                .longValueExact();
    }

    /** Convert minor units (1234) into a major-unit decimal (12.34). */
    public static BigDecimal toMajor(long minor) {
        return BigDecimal.valueOf(minor).divide(MINOR_FACTOR, MINOR_UNIT_SCALE, RoundingMode.HALF_EVEN);
    }
}
