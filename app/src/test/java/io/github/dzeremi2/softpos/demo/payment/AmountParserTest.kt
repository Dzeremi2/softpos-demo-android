package io.github.dzeremi2.softpos.demo.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountParserTest {
    @Test
    fun parsesCommaDecimalAmount() {
        assertEquals(25_000L, AmountParser.parse("250,00")?.minorUnits)
    }

    @Test
    fun parsesDotAndWholeAmounts() {
        assertEquals(1_250L, AmountParser.parse("12.5")?.minorUnits)
        assertEquals(1_200L, AmountParser.parse("12")?.minorUnits)
    }

    @Test
    fun rejectsInvalidAmounts() {
        assertNull(AmountParser.parse(""))
        assertNull(AmountParser.parse("0,00"))
        assertNull(AmountParser.parse("1,234"))
        assertNull(AmountParser.parse("-5"))
        assertNull(AmountParser.parse("abc"))
    }

    @Test
    fun formatsMinorUnitsWithComma() {
        assertEquals("250,00", AmountParser.format(25_000L))
        assertEquals("1,05", AmountParser.format(105L))
    }
}
