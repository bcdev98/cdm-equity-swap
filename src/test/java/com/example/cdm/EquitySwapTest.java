package com.example.cdm;

import cdm.event.common.*;

import com.example.cdm.model.EquitySwapTerms;
import com.example.cdm.service.*;
import com.example.cdm.service.EquitySwapValuationService.ValuationResult;

import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for equity swap booking and valuation using CDM.
 */
class EquitySwapTest {

    private EquitySwapBookingService bookingService;
    private EquitySwapValuationService valuationService;
    private EquitySwapTerms sampleTerms;

    @BeforeEach
    void setUp() {
        bookingService = new EquitySwapBookingService();
        valuationService = new EquitySwapValuationService();

        sampleTerms = EquitySwapTerms.builder()
            .tradeId("TEST-001")
            .tradeDate(LocalDate.of(2024, 1, 15))
            .underlier("MSFT.O")
            .underlierSource("RIC")
            .initialPrice(new BigDecimal("400.00"))
            .numberOfShares(1000)
            .notionalAmount(new BigDecimal("400000"))
            .notionalCurrency("USD")
            .priceReturn()
            .floatingRateIndex("USD-SOFR")
            .spread(new BigDecimal("25"))
            .dayCountFraction("ACT/360")
            .effectiveDate(LocalDate.of(2024, 1, 17))
            .terminationDate(LocalDate.of(2024, 7, 17))
            .paymentFrequency("3M")
            .resetFrequency("1M")
            .party1("CLIENT-001", "Test Client")
            .party2("DEALER-001", "Test Dealer")
            .party1PaysEquity(false)
            .build();
    }

    @Nested
    @DisplayName("Trade Booking Tests")
    class BookingTests {

        @Test
        @DisplayName("Should validate terms successfully")
        void shouldValidateTerms() {
            List<String> errors = bookingService.validateTerms(sampleTerms);
            assertThat(errors).isEmpty();
        }

        @Test
        @DisplayName("Should book a valid trade")
        void shouldBookValidTrade() {
            TradeState tradeState = bookingService.bookTradeSimple(sampleTerms);

            assertThat(tradeState).isNotNull();
            assertThat(tradeState.getTrade()).isNotNull();
        }

        @Test
        @DisplayName("Should fail validation for missing required fields")
        void shouldFailValidationForMissingFields() {
            EquitySwapTerms invalidTerms = EquitySwapTerms.builder()
                .tradeId(null)  // Missing
                .build();

            List<String> errors = bookingService.validateTerms(invalidTerms);

            assertThat(errors)
                .contains("Trade ID is required")
                .contains("Trade date is required")
                .contains("Underlier is required");
        }

        @Test
        @DisplayName("Should fail validation when termination before effective")
        void shouldFailValidationForInvalidDates() {
            EquitySwapTerms invalidTerms = EquitySwapTerms.builder()
                .tradeId("TEST-002")
                .tradeDate(LocalDate.now())
                .underlier("AAPL.O")
                .notionalAmount(new BigDecimal("1000000"))
                .initialPrice(new BigDecimal("100"))
                .numberOfShares(1000)
                .effectiveDate(LocalDate.of(2024, 6, 1))
                .terminationDate(LocalDate.of(2024, 1, 1))  // Before effective
                .party1("P1", "Party 1")
                .party2("P2", "Party 2")
                .build();

            List<String> errors = bookingService.validateTerms(invalidTerms);

            assertThat(errors)
                .contains("Termination date must be after effective date");
        }
    }

    @Nested
    @DisplayName("Valuation Tests")
    class ValuationTests {

        @Test
        @DisplayName("Should calculate positive return correctly")
        void shouldCalculatePositiveReturn() {
            BigDecimal initial = new BigDecimal("100.00");
            BigDecimal finalPrice = new BigDecimal("110.00");

            BigDecimal ror = valuationService.calculateRateOfReturn(initial, finalPrice);

            assertThat(ror).isEqualByComparingTo(new BigDecimal("0.10"));
        }

        @Test
        @DisplayName("Should calculate negative return correctly")
        void shouldCalculateNegativeReturn() {
            BigDecimal initial = new BigDecimal("100.00");
            BigDecimal finalPrice = new BigDecimal("90.00");

            BigDecimal ror = valuationService.calculateRateOfReturn(initial, finalPrice);

            assertThat(ror).isEqualByComparingTo(new BigDecimal("-0.10"));
        }

        @Test
        @DisplayName("Should throw for zero initial price")
        void shouldThrowForZeroInitialPrice() {
            assertThatThrownBy(() ->
                valuationService.calculateRateOfReturn(BigDecimal.ZERO, new BigDecimal("100"))
            ).isInstanceOf(IllegalArgumentException.class)
             .hasMessage("Initial price cannot be zero");
        }

        @Test
        @DisplayName("Should calculate equity MTM for long position")
        void shouldCalculateEquityMtmLong() {
            BigDecimal notional = new BigDecimal("1000000");
            BigDecimal ror = new BigDecimal("0.05");

            BigDecimal mtm = valuationService.calculateEquityLegMtm(notional, ror, true);

            assertThat(mtm).isEqualByComparingTo(new BigDecimal("50000"));
        }

        @Test
        @DisplayName("Should calculate equity MTM for short position")
        void shouldCalculateEquityMtmShort() {
            BigDecimal notional = new BigDecimal("1000000");
            BigDecimal ror = new BigDecimal("0.05");

            BigDecimal mtm = valuationService.calculateEquityLegMtm(notional, ror, false);

            assertThat(mtm).isEqualByComparingTo(new BigDecimal("-50000"));
        }

        @Test
        @DisplayName("Should calculate year fraction ACT/360")
        void shouldCalculateYearFractionAct360() {
            BigDecimal yearFrac = valuationService.calculateYearFraction(30, "ACT_360");

            assertThat(yearFrac).isEqualByComparingTo(
                new BigDecimal("30").divide(new BigDecimal("360"), 10, java.math.RoundingMode.HALF_UP));
        }

        @Test
        @DisplayName("Should calculate financing leg MTM")
        void shouldCalculateFinancingMtm() {
            BigDecimal notional = new BigDecimal("1000000");
            BigDecimal rate = new BigDecimal("0.05");
            BigDecimal spread = new BigDecimal("0.005");

            BigDecimal mtm = valuationService.calculateFinancingLegMtm(
                notional, rate, spread, 30, "ACT_360", true);

            // Long equity pays financing, so negative
            assertThat(mtm).isNegative();
        }
    }

    @Nested
    @DisplayName("Reset Tests")
    class ResetTests {

        @Test
        @DisplayName("Should create reset and add to history")
        void shouldCreateReset() {
            TradeState bookedTrade = bookingService.bookTradeSimple(sampleTerms);

            LocalDate resetDate = LocalDate.of(2024, 2, 17);
            BigDecimal resetPrice = new BigDecimal("410.00");

            TradeState afterReset = valuationService.createReset(
                bookedTrade, resetDate, resetPrice);

            assertThat(afterReset.getResetHistory()).hasSize(1);
            assertThat(afterReset.getResetHistory().get(0).getResetValue().getValue())
                .isEqualByComparingTo(resetPrice);
        }

        @Test
        @DisplayName("Should accumulate multiple resets")
        void shouldAccumulateResets() {
            TradeState state = bookingService.bookTradeSimple(sampleTerms);

            // First reset
            state = valuationService.createReset(
                state, LocalDate.of(2024, 2, 17), new BigDecimal("410.00"));

            // Second reset
            state = valuationService.createReset(
                state, LocalDate.of(2024, 3, 17), new BigDecimal("420.00"));

            assertThat(state.getResetHistory()).hasSize(2);
        }
    }
}
