package com.example.cdm.service;

import cdm.base.datetime.*;
import cdm.base.datetime.daycount.DayCountFractionEnum;
import cdm.base.datetime.daycount.metafields.FieldWithMetaDayCountFractionEnum;
import cdm.base.staticdata.identifier.*;
import cdm.base.staticdata.party.*;
import cdm.base.staticdata.party.metafields.ReferenceWithMetaParty;
import cdm.event.common.*;
import cdm.product.asset.*;
import cdm.product.common.schedule.*;
import cdm.product.template.*;

import com.example.cdm.model.EquitySwapTerms;
import com.rosetta.model.lib.records.Date;
import com.rosetta.model.metafields.FieldWithMetaDate;
import com.rosetta.model.metafields.FieldWithMetaString;

import java.time.LocalDate;
import java.util.List;

/**
 * Builds CDM-compliant equity swap trade structures from business terms.
 * Updated for CDM 6.0.0 API.
 */
public class EquitySwapBuilder {

    /**
     * Builds a complete CDM TradeState from equity swap terms.
     */
    public TradeState buildTradeState(EquitySwapTerms terms) {
        Trade trade = buildTrade(terms);
        return TradeState.builder()
            .setTrade(trade)
            .build();
    }

    /**
     * Builds the CDM Trade object containing the equity swap product.
     */
    public Trade buildTrade(EquitySwapTerms terms) {
        // Build the parties
        List<Party> parties = buildParties(terms);

        // Build party roles
        List<PartyRole> partyRoles = buildPartyRoles(terms);

        // Build trade identifiers
        List<TradeIdentifier> tradeIdentifiers = buildTradeIdentifiers(terms);

        // Build product
        NonTransferableProduct product = NonTransferableProduct.builder()
            .setEconomicTerms(buildEconomicTerms(terms))
            .build();

        return Trade.builder()
            .setTradeDate(toFieldWithMetaDate(terms.tradeDate()))
            .addTradeIdentifier(tradeIdentifiers)
            .setProduct(product)
            .addParty(parties)
            .addPartyRole(partyRoles)
            .build();
    }

    private EconomicTerms buildEconomicTerms(EquitySwapTerms terms) {
        return EconomicTerms.builder()
            .setEffectiveDate(buildAdjustableDate(terms.effectiveDate()))
            .setTerminationDate(buildAdjustableDate(terms.terminationDate()))
            .build();
    }

    private PerformancePayout buildEquityLeg(EquitySwapTerms terms) {
        // Define the return type
        ReturnTypeEnum returnType = (terms.returnType() == EquitySwapTerms.ReturnType.TOTAL_RETURN)
            ? ReturnTypeEnum.TOTAL
            : ReturnTypeEnum.PRICE;

        // Build return terms
        ReturnTerms returnTerms = ReturnTerms.builder()
            .setPriceReturnTerms(PriceReturnTerms.builder()
                .setReturnType(returnType)
                .build())
            .build();

        // Payer/Receiver direction
        PayerReceiver payerReceiver = PayerReceiver.builder()
            .setPayer(terms.party1PaysEquity() ? CounterpartyRoleEnum.PARTY_1 : CounterpartyRoleEnum.PARTY_2)
            .setReceiver(terms.party1PaysEquity() ? CounterpartyRoleEnum.PARTY_2 : CounterpartyRoleEnum.PARTY_1)
            .build();

        return PerformancePayout.builder()
            .setReturnTerms(returnTerms)
            .setPayerReceiver(payerReceiver)
            .build();
    }

    private InterestRatePayout buildFinancingLeg(EquitySwapTerms terms) {
        // Payer/Receiver - financing is opposite to equity leg
        PayerReceiver payerReceiver = PayerReceiver.builder()
            .setPayer(terms.party1PaysEquity() ? CounterpartyRoleEnum.PARTY_2 : CounterpartyRoleEnum.PARTY_1)
            .setReceiver(terms.party1PaysEquity() ? CounterpartyRoleEnum.PARTY_1 : CounterpartyRoleEnum.PARTY_2)
            .build();

        // Day count fraction
        DayCountFractionEnum dayCount = parseDayCountFraction(terms.dayCountFraction());

        // Calculation period dates
        CalculationPeriodDates calcPeriodDates = CalculationPeriodDates.builder()
            .setEffectiveDate(buildAdjustableDate(terms.effectiveDate()))
            .setTerminationDate(buildAdjustableDate(terms.terminationDate()))
            .build();

        return InterestRatePayout.builder()
            .setPayerReceiver(payerReceiver)
            .setDayCountFraction(FieldWithMetaDayCountFractionEnum.builder()
                .setValue(dayCount)
                .build())
            .setCalculationPeriodDates(calcPeriodDates)
            .build();
    }

    private List<Party> buildParties(EquitySwapTerms terms) {
        return List.of(
            Party.builder()
                .setName(FieldWithMetaString.builder().setValue(terms.party1Name()).build())
                .addPartyId(PartyIdentifier.builder()
                    .setIdentifier(FieldWithMetaString.builder().setValue(terms.party1Id()).build())
                    .build())
                .build(),
            Party.builder()
                .setName(FieldWithMetaString.builder().setValue(terms.party2Name()).build())
                .addPartyId(PartyIdentifier.builder()
                    .setIdentifier(FieldWithMetaString.builder().setValue(terms.party2Id()).build())
                    .build())
                .build()
        );
    }

    private List<PartyRole> buildPartyRoles(EquitySwapTerms terms) {
        return List.of(
            PartyRole.builder()
                .setPartyReference(ReferenceWithMetaParty.builder()
                    .setExternalReference(terms.party1Id())
                    .build())
                .setRole(PartyRoleEnum.CLIENT)
                .build(),
            PartyRole.builder()
                .setPartyReference(ReferenceWithMetaParty.builder()
                    .setExternalReference(terms.party2Id())
                    .build())
                .setRole(PartyRoleEnum.COUNTERPARTY)
                .build()
        );
    }

    private List<TradeIdentifier> buildTradeIdentifiers(EquitySwapTerms terms) {
        return List.of(
            TradeIdentifier.builder()
                .addAssignedIdentifier(AssignedIdentifier.builder()
                    .setIdentifier(FieldWithMetaString.builder()
                        .setValue(terms.tradeId())
                        .build())
                    .build())
                .setIssuer(FieldWithMetaString.builder().setValue(terms.party1Id()).build())
                .build()
        );
    }

    private AdjustableOrRelativeDate buildAdjustableDate(LocalDate date) {
        return AdjustableOrRelativeDate.builder()
            .setAdjustableDate(AdjustableDate.builder()
                .setUnadjustedDate(toDate(date))
                .build())
            .build();
    }

    private FieldWithMetaDate toFieldWithMetaDate(LocalDate date) {
        return FieldWithMetaDate.builder()
            .setValue(toDate(date))
            .build();
    }

    private DayCountFractionEnum parseDayCountFraction(String dcf) {
        return switch (dcf) {
            case "ACT/360" -> DayCountFractionEnum.ACT_360;
            case "ACT/365" -> DayCountFractionEnum.ACT_365_FIXED;
            case "ACT/ACT" -> DayCountFractionEnum.ACT_ACT_ISDA;
            case "30/360" -> DayCountFractionEnum._30_360;
            case "30E/360" -> DayCountFractionEnum._30E_360;
            default -> DayCountFractionEnum.ACT_360;
        };
    }

    private Date toDate(LocalDate localDate) {
        return Date.of(localDate.getYear(), localDate.getMonthValue(), localDate.getDayOfMonth());
    }
}
