package com.example.cdm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Standalone test that verifies core business logic without CDM dependencies.
 * Run with: java StandaloneTest.java
 */
public class StandaloneTest {

    private static int passed = 0;
    private static int failed = 0;
    private static List<String> failures = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("=" .repeat(60));
        System.out.println("EQUITY SWAP STANDALONE TESTS");
        System.out.println("=" .repeat(60));
        System.out.println();

        // Run all tests
        testRateOfReturnPositive();
        testRateOfReturnNegative();
        testRateOfReturnZero();
        testFinancingCalculation();
        testDayCountFractionAct360();
        testDayCountFractionAct365();
        testEquityMtmLongPosition();
        testEquityMtmShortPosition();
        testNetMtmCalculation();
        testTotalReturnWithDividends();
        testDividendReturn();
        testPartialTerminationProration();
        testSettlementNetting();
        testPortfolioAggregation();
        testStressTestPriceShock();

        // Print results
        System.out.println();
        System.out.println("=" .repeat(60));
        System.out.println(String.format("RESULTS: %d passed, %d failed", passed, failed));
        System.out.println("=" .repeat(60));

        if (!failures.isEmpty()) {
            System.out.println("\nFailed tests:");
            failures.forEach(f -> System.out.println("  - " + f));
        }

        System.exit(failed > 0 ? 1 : 0);
    }

    // ==================== RATE OF RETURN TESTS ====================

    static void testRateOfReturnPositive() {
        // (final - initial) / initial = (115 - 100) / 100 = 0.15
        BigDecimal initial = new BigDecimal("100.00");
        BigDecimal finalPrice = new BigDecimal("115.00");
        BigDecimal expected = new BigDecimal("0.15");

        BigDecimal actual = calculateRateOfReturn(initial, finalPrice);

        assertEqualsDecimal("Rate of return positive", expected, actual);
    }

    static void testRateOfReturnNegative() {
        // (85 - 100) / 100 = -0.15
        BigDecimal initial = new BigDecimal("100.00");
        BigDecimal finalPrice = new BigDecimal("85.00");
        BigDecimal expected = new BigDecimal("-0.15");

        BigDecimal actual = calculateRateOfReturn(initial, finalPrice);

        assertEqualsDecimal("Rate of return negative", expected, actual);
    }

    static void testRateOfReturnZero() {
        BigDecimal initial = new BigDecimal("100.00");
        BigDecimal finalPrice = new BigDecimal("100.00");
        BigDecimal expected = BigDecimal.ZERO;

        BigDecimal actual = calculateRateOfReturn(initial, finalPrice);

        assertEqualsDecimal("Rate of return zero", expected, actual);
    }

    // ==================== FINANCING TESTS ====================

    static void testFinancingCalculation() {
        // Notional $1,000,000, Rate 5%, 30 days, ACT/360
        // = 1,000,000 * 0.05 * (30/360) = 4,166.67
        BigDecimal notional = new BigDecimal("1000000");
        BigDecimal rate = new BigDecimal("0.05");
        int days = 30;
        BigDecimal expected = new BigDecimal("4166.67");

        BigDecimal yearFraction = BigDecimal.valueOf(days).divide(BigDecimal.valueOf(360), 10, RoundingMode.HALF_UP);
        BigDecimal actual = notional.multiply(rate).multiply(yearFraction)
            .setScale(2, RoundingMode.HALF_UP);

        assertEqualsDecimal("Financing calculation", expected, actual);
    }

    static void testDayCountFractionAct360() {
        int days = 90;
        BigDecimal expected = new BigDecimal("0.25"); // 90/360

        BigDecimal actual = BigDecimal.valueOf(days).divide(BigDecimal.valueOf(360), 10, RoundingMode.HALF_UP);

        assertEqualsDecimal("Day count ACT/360", expected, actual);
    }

    static void testDayCountFractionAct365() {
        int days = 365;
        BigDecimal expected = BigDecimal.ONE;

        BigDecimal actual = BigDecimal.valueOf(days).divide(BigDecimal.valueOf(365), 10, RoundingMode.HALF_UP);

        assertEqualsDecimal("Day count ACT/365", expected, actual);
    }

    // ==================== EQUITY MTM TESTS ====================

    static void testEquityMtmLongPosition() {
        // Long equity, price up 10%: should be positive MTM
        BigDecimal notional = new BigDecimal("1000000");
        BigDecimal rateOfReturn = new BigDecimal("0.10");
        boolean isLong = true;
        BigDecimal expected = new BigDecimal("100000"); // 1M * 10%

        BigDecimal actual = calculateEquityMtm(notional, rateOfReturn, isLong);

        assertEqualsDecimal("Equity MTM long position (price up)", expected, actual);
    }

    static void testEquityMtmShortPosition() {
        // Short equity, price up 10%: should be negative MTM
        BigDecimal notional = new BigDecimal("1000000");
        BigDecimal rateOfReturn = new BigDecimal("0.10");
        boolean isLong = false;
        BigDecimal expected = new BigDecimal("-100000"); // -1M * 10%

        BigDecimal actual = calculateEquityMtm(notional, rateOfReturn, isLong);

        assertEqualsDecimal("Equity MTM short position (price up)", expected, actual);
    }

    // ==================== NET MTM TESTS ====================

    static void testNetMtmCalculation() {
        // Long equity: equity MTM positive, financing negative
        BigDecimal equityMtm = new BigDecimal("50000");
        BigDecimal financingMtm = new BigDecimal("-5000");
        BigDecimal expected = new BigDecimal("45000");

        BigDecimal actual = equityMtm.add(financingMtm);

        assertEqualsDecimal("Net MTM calculation", expected, actual);
    }

    // ==================== TOTAL RETURN TESTS ====================

    static void testTotalReturnWithDividends() {
        // Initial: $100, Final: $105 (5% price return)
        // Dividends: $2 per share (2% dividend return)
        // Total return: 7%
        BigDecimal initial = new BigDecimal("100.00");
        BigDecimal finalPrice = new BigDecimal("105.00");
        BigDecimal dividendPerShare = new BigDecimal("2.00");

        BigDecimal priceReturn = calculateRateOfReturn(initial, finalPrice);
        BigDecimal dividendReturn = dividendPerShare.divide(initial, 10, RoundingMode.HALF_UP);
        BigDecimal totalReturn = priceReturn.add(dividendReturn);

        BigDecimal expected = new BigDecimal("0.07");

        assertEqualsDecimal("Total return with dividends", expected, totalReturn);
    }

    static void testDividendReturn() {
        // $1.50 dividend on $150 stock = 1% dividend return
        BigDecimal dividend = new BigDecimal("1.50");
        BigDecimal price = new BigDecimal("150.00");
        BigDecimal expected = new BigDecimal("0.01");

        BigDecimal actual = dividend.divide(price, 10, RoundingMode.HALF_UP);

        assertEqualsDecimal("Dividend return calculation", expected, actual);
    }

    // ==================== TERMINATION TESTS ====================

    static void testPartialTerminationProration() {
        // Full notional: $1,000,000
        // Terminate 30%
        // Settlement should be 30% of full MTM
        BigDecimal fullMtm = new BigDecimal("50000");
        BigDecimal terminationPercent = new BigDecimal("30");
        BigDecimal expected = new BigDecimal("15000"); // 30% of 50000

        BigDecimal reductionFactor = terminationPercent.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
        BigDecimal actual = fullMtm.multiply(reductionFactor).setScale(0, RoundingMode.HALF_UP);

        assertEqualsDecimal("Partial termination proration", expected, actual);
    }

    // ==================== SETTLEMENT TESTS ====================

    static void testSettlementNetting() {
        // Trade 1: Pay $10,000
        // Trade 2: Receive $7,000
        // Net: Pay $3,000
        BigDecimal trade1 = new BigDecimal("-10000"); // Pay
        BigDecimal trade2 = new BigDecimal("7000");   // Receive
        BigDecimal expected = new BigDecimal("-3000"); // Net pay

        BigDecimal actual = trade1.add(trade2);

        assertEqualsDecimal("Settlement netting", expected, actual);
    }

    // ==================== PORTFOLIO TESTS ====================

    static void testPortfolioAggregation() {
        // Trade 1: Long $1M, MTM +$50K
        // Trade 2: Long $500K, MTM +$20K
        // Trade 3: Short $300K, MTM -$10K
        // Total: Gross $1.8M, Net MTM $60K

        BigDecimal[] notionals = {
            new BigDecimal("1000000"),
            new BigDecimal("500000"),
            new BigDecimal("300000")
        };
        BigDecimal[] mtms = {
            new BigDecimal("50000"),
            new BigDecimal("20000"),
            new BigDecimal("-10000")
        };

        BigDecimal grossNotional = BigDecimal.ZERO;
        BigDecimal totalMtm = BigDecimal.ZERO;

        for (int i = 0; i < notionals.length; i++) {
            grossNotional = grossNotional.add(notionals[i]);
            totalMtm = totalMtm.add(mtms[i]);
        }

        assertEqualsDecimal("Portfolio gross notional", new BigDecimal("1800000"), grossNotional);
        assertEqualsDecimal("Portfolio total MTM", new BigDecimal("60000"), totalMtm);
    }

    static void testStressTestPriceShock() {
        // Notional $1M, 20% price drop
        // Long equity: loses 20% of notional = -$200K
        BigDecimal notional = new BigDecimal("1000000");
        BigDecimal priceShock = new BigDecimal("-0.20");
        boolean isLong = true;

        BigDecimal impact = notional.multiply(priceShock);
        if (!isLong) impact = impact.negate();

        BigDecimal expected = new BigDecimal("-200000");

        assertEqualsDecimal("Stress test price shock", expected, impact);
    }

    // ==================== HELPER METHODS ====================

    static BigDecimal calculateRateOfReturn(BigDecimal initial, BigDecimal finalPrice) {
        return finalPrice.subtract(initial)
            .divide(initial, 10, RoundingMode.HALF_UP);
    }

    static BigDecimal calculateEquityMtm(BigDecimal notional, BigDecimal rateOfReturn, boolean isLong) {
        BigDecimal mtm = notional.multiply(rateOfReturn);
        return isLong ? mtm : mtm.negate();
    }

    // ==================== ASSERTION HELPERS ====================

    static void assertEqualsDecimal(String testName, BigDecimal expected, BigDecimal actual) {
        // Compare with tolerance for floating point
        if (expected.subtract(actual).abs().compareTo(new BigDecimal("0.01")) <= 0) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            failed++;
            String msg = testName + " - expected: " + expected + ", actual: " + actual;
            failures.add(msg);
            System.out.println("[FAIL] " + msg);
        }
    }

    static void assertTrue(String testName, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            failed++;
            failures.add(testName);
            System.out.println("[FAIL] " + testName);
        }
    }
}
