package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StatFormatTest {

    @Test
    void ordinaryValuesUseTwoDecimals() {
        assertEquals("0.00", StatFormat.number(0));
        assertEquals("1.50", StatFormat.number(1.5));
        assertEquals("999999.00", StatFormat.number(999_999));
        assertEquals("-3.25", StatFormat.number(-3.25));
    }

    @Test
    void hugeAndTinyValuesUseScientificNotationSoTheyStayShort() {
        assertEquals("1.51e+39", StatFormat.number(1.5093984536710241e39));
        assertEquals("1.00e+06", StatFormat.number(1_000_000));
        assertEquals("5.00e-04", StatFormat.number(0.0005));
    }

    @Test
    void overflowedValuesAreReadable() {
        assertEquals("∞", StatFormat.number(Double.POSITIVE_INFINITY));
        assertEquals("-∞", StatFormat.number(Double.NEGATIVE_INFINITY));
        assertEquals("n/a", StatFormat.number(Double.NaN));
    }

    @Test
    void percentAppendsASign() {
        assertEquals("12.50%", StatFormat.percent(12.5));
        assertEquals("2.00e+07%", StatFormat.percent(2e7));
    }

    @Test
    void changeIsAWholePercentOrScientificWhenEnormous() {
        assertEquals("+25%", StatFormat.change(4, 5));
        assertEquals("-50%", StatFormat.change(2, 1));
        assertEquals("0%", StatFormat.change(1, 1.001));
        assertEquals("-", StatFormat.change(0, 5));
        assertEquals("+2.15e+69%", StatFormat.change(1, 2.15e67));
        assertEquals("n/a", StatFormat.change(1, Double.POSITIVE_INFINITY));
    }
}
