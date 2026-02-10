package com.example.cdm.service;

import cdm.event.common.*;

import com.example.cdm.model.EquitySwapTerms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Service for booking equity swap trades into the CDM lifecycle.
 */
public class EquitySwapBookingService {

    private static final Logger log = LoggerFactory.getLogger(EquitySwapBookingService.class);

    private final EquitySwapBuilder swapBuilder;

    public EquitySwapBookingService() {
        this.swapBuilder = new EquitySwapBuilder();
    }

    public EquitySwapBookingService(EquitySwapBuilder swapBuilder) {
        this.swapBuilder = swapBuilder;
    }

    /**
     * Books a new equity swap trade and returns the TradeState.
     */
    public TradeState bookTradeSimple(EquitySwapTerms terms) {
        log.info("Booking equity swap trade: {}", terms.tradeId());

        // Build the CDM TradeState from business terms
        TradeState tradeState = swapBuilder.buildTradeState(terms);

        log.info("Trade booked successfully: {}", terms.tradeId());
        return tradeState;
    }

    /**
     * Validates the trade terms before booking.
     * Returns a list of validation errors (empty if valid).
     */
    public List<String> validateTerms(EquitySwapTerms terms) {
        List<String> errors = new java.util.ArrayList<>();

        if (terms.tradeId() == null || terms.tradeId().isBlank()) {
            errors.add("Trade ID is required");
        }
        if (terms.tradeDate() == null) {
            errors.add("Trade date is required");
        }
        if (terms.underlier() == null || terms.underlier().isBlank()) {
            errors.add("Underlier is required");
        }
        if (terms.notionalAmount() == null || terms.notionalAmount().signum() <= 0) {
            errors.add("Notional amount must be positive");
        }
        if (terms.initialPrice() == null || terms.initialPrice().signum() <= 0) {
            errors.add("Initial price must be positive");
        }
        if (terms.numberOfShares() <= 0) {
            errors.add("Number of shares must be positive");
        }
        if (terms.effectiveDate() == null) {
            errors.add("Effective date is required");
        }
        if (terms.terminationDate() == null) {
            errors.add("Termination date is required");
        }
        if (terms.effectiveDate() != null && terms.terminationDate() != null
                && !terms.terminationDate().isAfter(terms.effectiveDate())) {
            errors.add("Termination date must be after effective date");
        }
        if (terms.party1Id() == null || terms.party1Id().isBlank()) {
            errors.add("Party 1 ID is required");
        }
        if (terms.party2Id() == null || terms.party2Id().isBlank()) {
            errors.add("Party 2 ID is required");
        }

        return errors;
    }
}
