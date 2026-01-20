package com.cashcheck.utils;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.*;

public class MoneyParserTest {

    // parseIdr tests
    @Test
    public void testParseIdr_simpleNumber() {
        assertEquals(5000000L, MoneyParser.parseIdr("5000000"));
    }

    @Test
    public void testParseIdr_withDots() {
        assertEquals(5000000L, MoneyParser.parseIdr("5.000.000"));
    }

    @Test
    public void testParseIdr_withRpPrefix() {
        assertEquals(1234567L, MoneyParser.parseIdr("Rp 1.234.567"));
    }

    @Test
    public void testParseIdr_withRpLowercase() {
        assertEquals(1000000L, MoneyParser.parseIdr("rp 1.000.000"));
    }

    @Test
    public void testParseIdr_withSpaces() {
        assertEquals(500000L, MoneyParser.parseIdr("  500 000  "));
    }

    @Test
    public void testParseIdr_emptyString() {
        assertEquals(0L, MoneyParser.parseIdr(""));
    }

    @Test
    public void testParseIdr_null() {
        assertEquals(0L, MoneyParser.parseIdr(null));
    }

    @Test
    public void testParseIdr_onlyWhitespace() {
        assertEquals(0L, MoneyParser.parseIdr("   "));
    }

    @Test
    public void testParseIdr_invalidChars() {
        assertEquals(0L, MoneyParser.parseIdr("abc"));
    }

    @Test
    public void testParseIdr_mixedValid() {
        assertEquals(50000000L, MoneyParser.parseIdr("Rp50.000.000"));
    }

    // formatIdr tests
    @Test
    public void testFormatIdr_simple() {
        assertEquals("Rp 5.000.000", MoneyParser.formatIdr(5000000L));
    }

    @Test
    public void testFormatIdr_zero() {
        assertEquals("Rp 0", MoneyParser.formatIdr(0L));
    }

    @Test
    public void testFormatIdr_small() {
        assertEquals("Rp 100", MoneyParser.formatIdr(100L));
    }

    @Test
    public void testFormatIdr_large() {
        assertEquals("Rp 999.999.999.999", MoneyParser.formatIdr(999999999999L));
    }

    // formatIdrNoPrefix tests
    @Test
    public void testFormatIdrNoPrefix() {
        assertEquals("5.000.000", MoneyParser.formatIdrNoPrefix(5000000L));
    }

    // formatIdrCompact tests
    @Test
    public void testFormatIdrCompact_juta() {
        String result = MoneyParser.formatIdrCompact(50000000L);
        assertTrue(result.contains("50"));
        assertTrue(result.contains("Jt"));
    }

    @Test
    public void testFormatIdrCompact_ribu() {
        String result = MoneyParser.formatIdrCompact(50000L);
        assertTrue(result.contains("50"));
        assertTrue(result.contains("Rb"));
    }

    @Test
    public void testFormatIdrCompact_miliar() {
        String result = MoneyParser.formatIdrCompact(5000000000L);
        assertTrue(result.contains("5"));
        assertTrue(result.contains("M"));
    }

    @Test
    public void testFormatIdrCompact_small() {
        String result = MoneyParser.formatIdrCompact(500L);
        assertEquals("Rp 500", result);
    }

    // parseDecimal tests
    @Test
    public void testParseDecimal_simple() {
        assertEquals(new BigDecimal("92133.09"), MoneyParser.parseDecimal("92133.09"));
    }

    @Test
    public void testParseDecimal_withDollarSign() {
        assertEquals(new BigDecimal("100.50"), MoneyParser.parseDecimal("$100.50"));
    }

    @Test
    public void testParseDecimal_withComma() {
        assertEquals(new BigDecimal("1000.50"), MoneyParser.parseDecimal("1,000.50"));
    }

    @Test
    public void testParseDecimal_empty() {
        assertEquals(BigDecimal.ZERO, MoneyParser.parseDecimal(""));
    }

    @Test
    public void testParseDecimal_null() {
        assertEquals(BigDecimal.ZERO, MoneyParser.parseDecimal(null));
    }

    // validateAmount tests
    @Test
    public void testValidateAmount_valid() {
        assertNull(MoneyParser.validateAmount(1000000L));
    }

    @Test
    public void testValidateAmount_zero() {
        assertNotNull(MoneyParser.validateAmount(0L));
    }

    @Test
    public void testValidateAmount_negative() {
        assertNotNull(MoneyParser.validateAmount(-1000L));
    }

    @Test
    public void testValidateAmount_tooLarge() {
        assertNotNull(MoneyParser.validateAmount(1_000_000_000_000L));
    }

    @Test
    public void testValidateAmount_atMax() {
        assertNull(MoneyParser.validateAmount(999_999_999_999L));
    }

    // Round trip test
    @Test
    public void testRoundTrip() {
        long original = 123456789L;
        String formatted = MoneyParser.formatIdrNoPrefix(original);
        long parsed = MoneyParser.parseIdr(formatted);
        assertEquals(original, parsed);
    }

    @Test
    public void testRoundTrip_withPrefix() {
        long original = 50000000L;
        String formatted = MoneyParser.formatIdr(original);
        long parsed = MoneyParser.parseIdr(formatted);
        assertEquals(original, parsed);
    }
}
