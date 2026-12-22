
package com.reconcileiq.settlement.service;

import com.reconcileiq.ledger.service.JournalPostingService;
import com.reconcileiq.payment.entity.Payment;
import com.reconcileiq.payment.repository.PaymentRepository;
import com.reconcileiq.settlement.dto.CreateSettlementRequest;
import com.reconcileiq.settlement.dto.SettlementResponse;
import com.reconcileiq.settlement.entity.RazorpaySettlement;
import com.reconcileiq.settlement.entity.RazorpaySettlementItem;
import com.reconcileiq.settlement.repository.SettlementItemRepository;
import com.reconcileiq.settlement.repository.SettlementRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class SettlementService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final SettlementRepository settlementRepository;
    private final SettlementItemRepository itemRepository;
    private final PaymentRepository paymentRepository;
    private final JournalPostingService journalPostingService;

    public SettlementService(
            SettlementRepository settlementRepository,
            SettlementItemRepository itemRepository,
            PaymentRepository paymentRepository,
            JournalPostingService journalPostingService) {

        this.settlementRepository = settlementRepository;
        this.itemRepository = itemRepository;
        this.paymentRepository = paymentRepository;
        this.journalPostingService = journalPostingService;
    }

    @Transactional
    public SettlementResponse createManualSettlement(
            UUID businessAccountId,
            CreateSettlementRequest request) {

        validateHeader(request);

        String settlementId =
                request.getRazorpaySettlementId().trim();

        String currency =
                request.getCurrency().trim().toUpperCase(Locale.ROOT);

        if (settlementRepository
                .existsByBusinessAccountIdAndRazorpaySettlementId(
                        businessAccountId, settlementId)) {

            throw new IllegalArgumentException(
                    "Settlement ID already exists for this business account.");
        }

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException(
                    "Settlement must contain at least one item.");
        }

        RazorpaySettlement settlement = new RazorpaySettlement();

        settlement.setBusinessAccountId(businessAccountId);
        settlement.setRazorpaySettlementId(settlementId);
        settlement.setCurrency(currency);
        settlement.setGrossAmount(request.getGrossAmount());
        settlement.setFeeAmount(request.getFeeAmount());
        settlement.setTaxAmount(request.getTaxAmount());
        settlement.setNetAmount(request.getNetAmount());
        settlement.setSettledAt(request.getSettledAt());
        settlement.setSource("MANUAL");
        settlement.setStatus("RECEIVED");

        settlement = settlementRepository.saveAndFlush(settlement);

        Set<UUID> paymentIds = new HashSet<>();
        Set<String> providerReferences = new HashSet<>();

        BigDecimal signedItemTotal = ZERO;

        for (CreateSettlementRequest.SettlementItemRequest item
                : request.getItems()) {

            validateItem(item);

            String itemType =
                    item.getItemType().trim().toUpperCase(Locale.ROOT);

            String direction =
                    item.getDirection().trim().toUpperCase(Locale.ROOT);

            if ("PAYMENT".equals(itemType)) {

                validateCapturedPayment(
                        businessAccountId,
                        currency,
                        item,
                        paymentIds
                );

            } else if ("REFUND".equals(itemType)) {

                validateRefund(
                        businessAccountId,
                        currency,
                        item,
                        providerReferences
                );

            } else {

                validateAdjustment(item, providerReferences);
            }

            BigDecimal itemValue = item.getNetAmount();

            if ("DEBIT".equals(direction)) {
                signedItemTotal = signedItemTotal.subtract(itemValue);
            } else {
                signedItemTotal = signedItemTotal.add(itemValue);
            }

            RazorpaySettlementItem entity =
                    new RazorpaySettlementItem();

            entity.setBusinessAccountId(businessAccountId);
            entity.setSettlementId(settlement.getId());
            entity.setItemType(itemType);
            entity.setDirection(direction);
            entity.setPaymentId(item.getPaymentId());
            entity.setProviderReference(item.getProviderReference());
            entity.setGrossAmount(item.getGrossAmount());
            entity.setFeeAmount(item.getFeeAmount());
            entity.setTaxAmount(item.getTaxAmount());
            entity.setNetAmount(item.getNetAmount());

            itemRepository.save(entity);
        }

        if (signedItemTotal.compareTo(request.getGrossAmount()) != 0) {
            throw new IllegalArgumentException(
                    "Settlement gross amount must equal the signed total "
                    + "of settlement item net amounts.");
        }

        BigDecimal calculatedNet = request.getGrossAmount()
                .subtract(request.getFeeAmount())
                .subtract(request.getTaxAmount());

        if (calculatedNet.compareTo(request.getNetAmount()) != 0) {
            throw new IllegalArgumentException(
                    "Settlement net amount does not match gross minus fees and tax.");
        }

        return toResponse(settlement);
    }

    // Post settlement to the existing double-entry ledger.
    @Transactional
    public SettlementResponse postSettlement(
            UUID businessAccountId,
            UUID settlementId) {

        RazorpaySettlement settlement =
                settlementRepository.findForUpdate(
                        businessAccountId,
                        settlementId
                ).orElseThrow(() -> new IllegalArgumentException(
                        "Settlement not found for this business account."
                ));

        if ("POSTED".equalsIgnoreCase(settlement.getStatus())) {
    return toResponse(settlement);
}

if (!"RECEIVED".equalsIgnoreCase(settlement.getStatus())) {
    throw new IllegalArgumentException(
            "Only RECEIVED settlements can be posted."
    );
}

        List<RazorpaySettlementItem> items =
                itemRepository.findByBusinessAccountIdAndSettlementId(
                        businessAccountId,
                        settlementId
                );

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "Settlement has no items."
            );
        }

        for (RazorpaySettlementItem item : items) {

            if (!"PAYMENT".equalsIgnoreCase(item.getItemType())
                    || !"CREDIT".equalsIgnoreCase(item.getDirection())) {

                throw new IllegalArgumentException(
                        "Automatic posting currently supports PAYMENT "
                        + "items with CREDIT direction only."
                );
            }
        }

        journalPostingService.postSettlement(settlement);

        settlement.setStatus("POSTED");

        settlement = settlementRepository.saveAndFlush(settlement);

        return toResponse(settlement);
    }

    private void validateHeader(CreateSettlementRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Request body is required.");
        }

        if (request.getRazorpaySettlementId() == null
                || request.getRazorpaySettlementId().isBlank()) {
            throw new IllegalArgumentException(
                    "Razorpay settlement ID is required.");
        }

        if (request.getCurrency() == null
                || !request.getCurrency().trim().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException(
                    "Currency must be a valid three-letter code.");
        }

        requirePositive(
                request.getGrossAmount(),
                "Settlement gross amount");

        requireNonNegative(
                request.getFeeAmount(),
                "Settlement fee amount");

        requireNonNegative(
                request.getTaxAmount(),
                "Settlement tax amount");

        requireNonNegative(
                request.getNetAmount(),
                "Settlement net amount");
    }

    private void validateItem(
            CreateSettlementRequest.SettlementItemRequest item) {

        if (item == null) {
            throw new IllegalArgumentException(
                    "Settlement item cannot be null.");
        }

        if (item.getItemType() == null
                || item.getDirection() == null) {
            throw new IllegalArgumentException(
                    "Item type and direction are required.");
        }

        String type =
                item.getItemType().trim().toUpperCase(Locale.ROOT);

        String direction =
                item.getDirection().trim().toUpperCase(Locale.ROOT);

        if (!List.of("PAYMENT", "REFUND", "ADJUSTMENT").contains(type)) {
            throw new IllegalArgumentException(
                    "Unsupported settlement item type.");
        }

        if (!List.of("CREDIT", "DEBIT").contains(direction)) {
            throw new IllegalArgumentException(
                    "Direction must be CREDIT or DEBIT.");
        }

        requirePositive(item.getGrossAmount(), "Item gross amount");
        requireNonNegative(item.getFeeAmount(), "Item fee amount");
        requireNonNegative(item.getTaxAmount(), "Item tax amount");
        requireNonNegative(item.getNetAmount(), "Item net amount");

        BigDecimal calculated = item.getGrossAmount()
                .subtract(item.getFeeAmount())
                .subtract(item.getTaxAmount());

        if (calculated.compareTo(item.getNetAmount()) != 0) {
            throw new IllegalArgumentException(
                    "Item net amount must equal gross minus fee and tax.");
        }

        if ("PAYMENT".equals(type)
                && (!"CREDIT".equals(direction)
                || item.getPaymentId() == null)) {
            throw new IllegalArgumentException(
                    "PAYMENT items require CREDIT direction and payment ID.");
        }

        if ("REFUND".equals(type)
                && (!"DEBIT".equals(direction)
                || item.getProviderReference() == null
                || item.getProviderReference().isBlank())) {
            throw new IllegalArgumentException(
                    "REFUND items require DEBIT direction and provider reference.");
        }

        if ("ADJUSTMENT".equals(type)
                && (item.getProviderReference() == null
                || item.getProviderReference().isBlank())) {
            throw new IllegalArgumentException(
                    "ADJUSTMENT items require a provider reference.");
        }
    }

    private void validateCapturedPayment(
            UUID businessAccountId,
            String currency,
            CreateSettlementRequest.SettlementItemRequest item,
            Set<UUID> paymentIds) {

        UUID paymentId = item.getPaymentId();

        if (!paymentIds.add(paymentId)) {
            throw new IllegalArgumentException(
                    "Duplicate payment in settlement request.");
        }

        Payment payment = paymentRepository.findForUpdate(
                businessAccountId,
                paymentId
        ).orElseThrow(() -> new IllegalArgumentException(
                "Payment does not exist for this business account."));

        if (!"CAPTURED".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException(
                    "Only captured payments can be included in a settlement.");
        }

        if (!currency.equalsIgnoreCase(payment.getCurrency())) {
            throw new IllegalArgumentException(
                    "Settlement currency does not match payment currency.");
        }

        if (payment.getAmount().compareTo(item.getGrossAmount()) != 0) {
            throw new IllegalArgumentException(
                    "Payment item gross amount does not match payment amount.");
        }

        if (itemRepository.existsByBusinessAccountIdAndPaymentId(
                businessAccountId, paymentId)) {
            throw new IllegalArgumentException(
                    "Payment is already assigned to another settlement.");
        }
    }

    private void validateRefund(
            UUID businessAccountId,
            String currency,
            CreateSettlementRequest.SettlementItemRequest item,
            Set<String> providerReferences) {

        String reference = item.getProviderReference().trim();

        if (!providerReferences.add("REFUND:" + reference)) {
            throw new IllegalArgumentException(
                    "Duplicate refund reference in settlement request.");
        }

        if (item.getPaymentId() == null) {
            throw new IllegalArgumentException(
                    "Refund must reference its original payment.");
        }

        Payment payment = paymentRepository.findForUpdate(
                businessAccountId,
                item.getPaymentId()
        ).orElseThrow(() -> new IllegalArgumentException(
                "Refund payment does not exist for this business account."));

        if (!"CAPTURED".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException(
                    "Refund must reference a captured payment.");
        }

        if (!currency.equalsIgnoreCase(payment.getCurrency())) {
            throw new IllegalArgumentException(
                    "Refund currency does not match payment currency.");
        }

        if (item.getGrossAmount().compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException(
                    "Individual refund cannot exceed original payment amount.");
        }

        BigDecimal alreadyRefunded = payment.getRefundedAmount() == null
                ? ZERO : payment.getRefundedAmount();

        BigDecimal refundTotal =
                alreadyRefunded.add(item.getGrossAmount());

        if (refundTotal.compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException(
                    "Cumulative refund amount exceeds original payment amount.");
        }

        // Refund cumulative accounting will be implemented separately.
    }

    private void validateAdjustment(
            CreateSettlementRequest.SettlementItemRequest item,
            Set<String> providerReferences) {

        String reference = item.getProviderReference().trim();

        if (!providerReferences.add("ADJUSTMENT:" + reference)) {
            throw new IllegalArgumentException(
                    "Duplicate adjustment reference in settlement request.");
        }
    }

    private void requirePositive(
            BigDecimal value,
            String field) {

        if (value == null || value.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(
                    field + " must be greater than zero.");
        }
    }

    private void requireNonNegative(
            BigDecimal value,
            String field) {

        if (value == null || value.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    field + " cannot be negative.");
        }
    }

    private SettlementResponse toResponse(
            RazorpaySettlement settlement) {

        SettlementResponse response = new SettlementResponse();

        response.setId(settlement.getId());
        response.setBusinessAccountId(
                settlement.getBusinessAccountId());
        response.setRazorpaySettlementId(
                settlement.getRazorpaySettlementId());
        response.setGrossAmount(settlement.getGrossAmount());
        response.setFeeAmount(settlement.getFeeAmount());
        response.setTaxAmount(settlement.getTaxAmount());
        response.setNetAmount(settlement.getNetAmount());
        response.setCurrency(settlement.getCurrency());
        response.setSource(settlement.getSource());
        response.setStatus(settlement.getStatus());
        response.setSettledAt(settlement.getSettledAt());

        return response;
    }
}
