package com.example.cdm.service;

import cdm.event.common.*;
import cdm.observable.asset.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for valuing equity swap trades using CDM conventions.
 *
 * Equity swap valuation involves:
 * 1. Equity Leg: Calculate performance (price return or total return)
 * 2. Financing Leg: Calculate accrued interest on notional
 * 3. Net: Combine both legs based on payer/receiver direction
 */
public class EquitySwapValuationService {

    private static final Logger log = LoggerFactory.getLogger(EquitySwapValuationService.class);

    /**
     * Complete valuation result for an equity swap.
     */
    public record ValuationResult(
        LocalDate valuationDate,
        BigDecimal currentPrice,
        BigDecimal initialPrice,
        BigDecimal notionalAmount,
        BigDecimal rateOfReturn,
        BigDecimal equityLegMtm,
        BigDecimal financingLegMtm,
        BigDecimal netMtm,
        String direction // "LONG_EQUITY" or "SHORT_EQUITY"
    ) {
        @Override
        public String toString() {
            return String.format("""
                Equity Swap Valuation as of %s
                =====================================
                Direction:       %s
                Initial Price:   %.4f
                Current Price:   %.4f
                Notional:        %.2f
                Rate of Return:  %.4f%%
                Equity Leg MTM:  %.2f
                Financing MTM:   %.2f
                Net MTM:         %.2f
                """,
                valuationDate, direction, initialPrice, currentPrice,
                notionalAmount, rateOfReturn.multiply(BigDecimal.valueOf(100)),
                equityLegMtm, financingLegMtm, netMtm);
        }
    }

    /**
     * Values an equity swap given the current market price and financing rate.
     */
    public ValuationResult valueTrade(
            TradeState tradeState,
            LocalDate valuationDate,
            BigDecimal currentPrice,
            BigDecimal currentRate,
            int daysSinceLastReset) {

        return valueTrade(
            tradeState,
            valuationDate,
            currentPrice,
            currentRate,
            daysSinceLastReset,
            currentPrice,  // Use current price as initial if not extracted
            BigDecimal.valueOf(1000000),  // Default notional
            BigDecimal.ZERO,  // Default spread
            true  // Default long equity
        );
    }

    /**
     * Values an equity swap with explicit parameters.
     */
    public ValuationResult valueTrade(
            TradeState tradeState,
            LocalDate valuationDate,
            BigDecimal currentPrice,
            BigDecimal currentRate,
            int daysSinceLastReset,
            BigDecimal initialPrice,
            BigDecimal notional,
            BigDecimal spread,
            boolean isLongEquity) {

        log.debug("Valuing trade as of {}", valuationDate);

        // Calculate equity leg MTM using CDM RateOfReturn formula
        BigDecimal rateOfReturn = calculateRateOfReturn(initialPrice, currentPrice);
        BigDecimal equityLegMtm = calculateEquityLegMtm(notional, rateOfReturn, isLongEquity);

        // Calculate financing leg MTM
        BigDecimal financingLegMtm = calculateFinancingLegMtm(
            notional, currentRate, spread, daysSinceLastReset, "ACT_360", isLongEquity);

        // Net MTM
        BigDecimal netMtm = equityLegMtm.add(financingLegMtm);

        return new ValuationResult(
            valuationDate,
            currentPrice,
            initialPrice,
            notional,
            rateOfReturn,
            equityLegMtm,
            financingLegMtm,
            netMtm,
            isLongEquity ? "LONG_EQUITY" : "SHORT_EQUITY"
        );
    }

    /**
     * Calculates the rate of return per CDM specification.
     * Formula: (finalPrice - initialPrice) / initialPrice
     */
    public BigDecimal calculateRateOfReturn(BigDecimal initialPrice, BigDecimal finalPrice) {
        if (initialPrice.signum() == 0) {
            throw new IllegalArgumentException("Initial price cannot be zero");
        }
        return finalPrice.subtract(initialPrice)
            .divide(initialPrice, 10, RoundingMode.HALF_UP);
    }

    /**
     * Calculates equity leg mark-to-market.
     */
    public BigDecimal calculateEquityLegMtm(
            BigDecimal notional,
            BigDecimal rateOfReturn,
            boolean isLongEquity) {

        BigDecimal rawMtm = notional.multiply(rateOfReturn);
        return isLongEquity ? rawMtm : rawMtm.negate();
    }

    /**
     * Calculates financing leg mark-to-market (accrued interest).
     */
    public BigDecimal calculateFinancingLegMtm(
            BigDecimal notional,
            BigDecimal rate,
            BigDecimal spread,
            int days,
            String dayCountFraction,
            boolean isLongEquity) {

        BigDecimal totalRate = rate.add(spread);
        BigDecimal yearFraction = calculateYearFraction(days, dayCountFraction);
        BigDecimal accrued = notional.multiply(totalRate).multiply(yearFraction);

        // Long equity pays financing, short equity receives financing
        return isLongEquity ? accrued.negate() : accrued;
    }

    /**
     * Calculates year fraction based on day count convention.
     */
    public BigDecimal calculateYearFraction(int days, String dayCountFraction) {
        int daysInYear = switch (dayCountFraction) {
            case "ACT/360", "ACT_360" -> 360;
            case "ACT/365", "ACT_365_FIXED" -> 365;
            case "30/360", "_30_360" -> 360;
            default -> 360;
        };
        return BigDecimal.valueOf(days).divide(BigDecimal.valueOf(daysInYear), 10, RoundingMode.HALF_UP);
    }

    /**
     * Creates a reset event for the equity leg at a given observation.
     */
    public TradeState createReset(
            TradeState tradeState,
            LocalDate resetDate,
            BigDecimal observedPrice) {

        log.info("Creating reset for {} at price {}", resetDate, observedPrice);

        // Build reset with the observed price
        Reset reset = Reset.builder()
            .setResetDate(com.rosetta.model.lib.records.Date.of(
                resetDate.getYear(),
                resetDate.getMonthValue(),
                resetDate.getDayOfMonth()))
            .setResetValue(Price.builder()
                .setValue(observedPrice)
                .setPriceType(PriceTypeEnum.ASSET_PRICE)
                .build())
            .build();

        // Create new trade state with reset history
        TradeState.TradeStateBuilder builder = TradeState.builder()
            .setTrade(tradeState.getTrade());

        // Add existing resets
        if (tradeState.getResetHistory() != null) {
            for (var existingReset : tradeState.getResetHistory()) {
                builder.addResetHistory(existingReset);
            }
        }
        // Add new reset
        builder.addResetHistory(reset);

        return builder.build();
    }

    /**
     * Values based on reset history if available.
     */
    public ValuationResult valueFromResetHistory(
            TradeState tradeState,
            LocalDate valuationDate,
            BigDecimal currentPrice,
            BigDecimal currentRate) {

        BigDecimal lastResetPrice = currentPrice;
        int daysSinceReset = 30;

        var resets = tradeState.getResetHistory();
        if (resets != null && !resets.isEmpty()) {
            Reset lastReset = resets.get(resets.size() - 1);
            if (lastReset.getResetValue() != null) {
                lastResetPrice = lastReset.getResetValue().getValue();
            }
            if (lastReset.getResetDate() != null) {
                LocalDate lastResetDate = LocalDate.of(
                    lastReset.getResetDate().getYear(),
                    lastReset.getResetDate().getMonth(),
                    lastReset.getResetDate().getDay()
                );
                daysSinceReset = (int) java.time.temporal.ChronoUnit.DAYS.between(lastResetDate, valuationDate);
            }
        }

        return valueTrade(tradeState, valuationDate, currentPrice, currentRate, daysSinceReset,
            lastResetPrice, BigDecimal.valueOf(1000000), BigDecimal.ZERO, true);
    }
}
