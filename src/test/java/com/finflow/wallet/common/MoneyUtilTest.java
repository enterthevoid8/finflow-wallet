package com.finflow.wallet.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyUtilTest {

    @Test
    void toMinorConvertsMajorDecimal() {
        assertThat(MoneyUtil.toMinor(new BigDecimal("12.34"))).isEqualTo(1234L);
        assertThat(MoneyUtil.toMinor(new BigDecimal("0.01"))).isEqualTo(1L);
        assertThat(MoneyUtil.toMinor(new BigDecimal("1000"))).isEqualTo(100000L);
    }

    @Test
    void toMajorConvertsMinorUnits() {
        assertThat(MoneyUtil.toMajor(1234L)).isEqualByComparingTo("12.34");
        assertThat(MoneyUtil.toMajor(5L)).isEqualByComparingTo("0.05");
    }

    @Test
    void roundTripIsStable() {
        BigDecimal original = new BigDecimal("987.65");
        assertThat(MoneyUtil.toMajor(MoneyUtil.toMinor(original))).isEqualByComparingTo(original);
    }

    @Test
    void bankersRoundingAppliedAtHalf() {
        // HALF_EVEN: 0.125 -> 0.12 (rounds to even), 0.135 -> 0.14
        assertThat(MoneyUtil.toMinor(new BigDecimal("0.125"))).isEqualTo(12L);
        assertThat(MoneyUtil.toMinor(new BigDecimal("0.135"))).isEqualTo(14L);
    }
}
