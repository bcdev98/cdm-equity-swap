package com.example.cdm.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a dividend payment for total return swap calculations.
 *
 * In a Total Return Swap (TRS), the equity leg includes:
 * - Price return: (finalPrice - initialPrice) / initialPrice
 * - Dividend return: dividends received during the period
 *
 * The dividend can be passed through as:
 * - ACTUAL: The actual dividend amount
 * - MANUFACTURED: A synthetic dividend (may differ due to tax treatment)
 */
public record DividendPayment(
    LocalDate exDate,           // Ex-dividend date
    LocalDate payDate,          // Payment date
    LocalDate recordDate,       // Record date
    BigDecimal grossAmount,     // Gross dividend per share
    BigDecimal netAmount,       // Net dividend after withholding tax
    BigDecimal withholdingTax,  // Tax withheld (if any)
    String currency,
    DividendType dividendType
) {

    public enum DividendType {
        ORDINARY,           // Regular cash dividend
        SPECIAL,            // One-time special dividend
        STOCK,              // Stock dividend (shares)
        RETURN_OF_CAPITAL   // Return of capital (tax-advantaged)
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private LocalDate exDate;
        private LocalDate payDate;
        private LocalDate recordDate;
        private BigDecimal grossAmount;
        private BigDecimal netAmount;
        private BigDecimal withholdingTax = BigDecimal.ZERO;
        private String currency = "USD";
        private DividendType dividendType = DividendType.ORDINARY;

        public Builder exDate(LocalDate exDate) {
            this.exDate = exDate;
            return this;
        }

        public Builder payDate(LocalDate payDate) {
            this.payDate = payDate;
            return this;
        }

        public Builder recordDate(LocalDate recordDate) {
            this.recordDate = recordDate;
            return this;
        }

        public Builder grossAmount(BigDecimal grossAmount) {
            this.grossAmount = grossAmount;
            return this;
        }

        public Builder netAmount(BigDecimal netAmount) {
            this.netAmount = netAmount;
            return this;
        }

        public Builder withholdingTax(BigDecimal withholdingTax) {
            this.withholdingTax = withholdingTax;
            return this;
        }

        public Builder currency(String currency) {
            this.currency = currency;
            return this;
        }

        public Builder dividendType(DividendType dividendType) {
            this.dividendType = dividendType;
            return this;
        }

        public DividendPayment build() {
            if (netAmount == null && grossAmount != null) {
                netAmount = grossAmount.subtract(withholdingTax);
            }
            return new DividendPayment(
                exDate, payDate, recordDate,
                grossAmount, netAmount, withholdingTax,
                currency, dividendType
            );
        }
    }
}
