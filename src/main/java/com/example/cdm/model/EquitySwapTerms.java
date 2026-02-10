package com.example.cdm.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Value object representing the economic terms of an equity swap.
 * Used as input to build CDM-compliant equity swap trades.
 */
public record EquitySwapTerms(
    // Identification
    String tradeId,
    LocalDate tradeDate,

    // Equity Leg
    String underlier,           // e.g., "AAPL.N" (RIC) or ISIN
    String underlierSource,     // e.g., "RIC", "ISIN", "CUSIP"
    BigDecimal notionalAmount,
    String notionalCurrency,
    BigDecimal initialPrice,
    int numberOfShares,

    // Return Type
    ReturnType returnType,      // PRICE or TOTAL_RETURN
    DividendTreatment dividendTreatment,  // How dividends are handled in TRS

    // Financing Leg
    String floatingRateIndex,   // e.g., "USD-SOFR"
    BigDecimal spread,          // in basis points
    String dayCountFraction,    // e.g., "ACT/360"

    // Schedule
    LocalDate effectiveDate,
    LocalDate terminationDate,
    String paymentFrequency,    // e.g., "1M", "3M", "6M"
    String resetFrequency,

    // Parties
    String party1Id,
    String party1Name,
    String party2Id,
    String party2Name,

    // Direction
    boolean party1PaysEquity    // true if party1 pays equity returns, receives financing
) {

    /**
     * Type of return calculation for the equity leg.
     */
    public enum ReturnType {
        PRICE,          // Price return only (excludes dividends)
        TOTAL_RETURN    // Total return (price + dividends)
    }

    /**
     * How dividends are treated in a Total Return Swap.
     */
    public enum DividendTreatment {
        PASS_THROUGH,       // Pass through actual dividends
        MANUFACTURED,       // Synthetic dividend (may adjust for taxes)
        REINVESTED,         // Dividends reinvested in shares
        EXCLUDED            // Dividends excluded (price return only)
    }

    /**
     * Builder for EquitySwapTerms
     */
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String tradeId;
        private LocalDate tradeDate;
        private String underlier;
        private String underlierSource = "RIC";
        private BigDecimal notionalAmount;
        private String notionalCurrency = "USD";
        private BigDecimal initialPrice;
        private int numberOfShares;
        private ReturnType returnType = ReturnType.PRICE;
        private DividendTreatment dividendTreatment = DividendTreatment.EXCLUDED;
        private String floatingRateIndex = "USD-SOFR";
        private BigDecimal spread = BigDecimal.ZERO;
        private String dayCountFraction = "ACT/360";
        private LocalDate effectiveDate;
        private LocalDate terminationDate;
        private String paymentFrequency = "3M";
        private String resetFrequency = "1M";
        private String party1Id;
        private String party1Name;
        private String party2Id;
        private String party2Name;
        private boolean party1PaysEquity = true;

        public Builder tradeId(String tradeId) {
            this.tradeId = tradeId;
            return this;
        }

        public Builder tradeDate(LocalDate tradeDate) {
            this.tradeDate = tradeDate;
            return this;
        }

        public Builder underlier(String underlier) {
            this.underlier = underlier;
            return this;
        }

        public Builder underlierSource(String underlierSource) {
            this.underlierSource = underlierSource;
            return this;
        }

        public Builder notionalAmount(BigDecimal notionalAmount) {
            this.notionalAmount = notionalAmount;
            return this;
        }

        public Builder notionalCurrency(String notionalCurrency) {
            this.notionalCurrency = notionalCurrency;
            return this;
        }

        public Builder initialPrice(BigDecimal initialPrice) {
            this.initialPrice = initialPrice;
            return this;
        }

        public Builder numberOfShares(int numberOfShares) {
            this.numberOfShares = numberOfShares;
            return this;
        }

        public Builder returnType(ReturnType returnType) {
            this.returnType = returnType;
            return this;
        }

        public Builder dividendTreatment(DividendTreatment dividendTreatment) {
            this.dividendTreatment = dividendTreatment;
            return this;
        }

        public Builder totalReturn() {
            this.returnType = ReturnType.TOTAL_RETURN;
            this.dividendTreatment = DividendTreatment.PASS_THROUGH;
            return this;
        }

        public Builder priceReturn() {
            this.returnType = ReturnType.PRICE;
            this.dividendTreatment = DividendTreatment.EXCLUDED;
            return this;
        }

        public Builder floatingRateIndex(String floatingRateIndex) {
            this.floatingRateIndex = floatingRateIndex;
            return this;
        }

        public Builder spread(BigDecimal spread) {
            this.spread = spread;
            return this;
        }

        public Builder dayCountFraction(String dayCountFraction) {
            this.dayCountFraction = dayCountFraction;
            return this;
        }

        public Builder effectiveDate(LocalDate effectiveDate) {
            this.effectiveDate = effectiveDate;
            return this;
        }

        public Builder terminationDate(LocalDate terminationDate) {
            this.terminationDate = terminationDate;
            return this;
        }

        public Builder paymentFrequency(String paymentFrequency) {
            this.paymentFrequency = paymentFrequency;
            return this;
        }

        public Builder resetFrequency(String resetFrequency) {
            this.resetFrequency = resetFrequency;
            return this;
        }

        public Builder party1(String id, String name) {
            this.party1Id = id;
            this.party1Name = name;
            return this;
        }

        public Builder party2(String id, String name) {
            this.party2Id = id;
            this.party2Name = name;
            return this;
        }

        public Builder party1PaysEquity(boolean party1PaysEquity) {
            this.party1PaysEquity = party1PaysEquity;
            return this;
        }

        public EquitySwapTerms build() {
            return new EquitySwapTerms(
                tradeId, tradeDate, underlier, underlierSource,
                notionalAmount, notionalCurrency, initialPrice, numberOfShares,
                returnType, dividendTreatment,
                floatingRateIndex, spread, dayCountFraction,
                effectiveDate, terminationDate, paymentFrequency, resetFrequency,
                party1Id, party1Name, party2Id, party2Name, party1PaysEquity
            );
        }
    }
}
