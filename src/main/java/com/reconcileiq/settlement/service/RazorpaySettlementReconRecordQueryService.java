
package com.reconcileiq.settlement.service;

import com.reconcileiq.account.service.BusinessAccountValidator;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconRecordResponse;
import com.reconcileiq.settlement.repository.RazorpaySettlementReconRecordRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RazorpaySettlementReconRecordQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> SUPPORTED_ENTITY_TYPES =
            Set.of("payment", "refund", "transfer", "adjustment");

    private final RazorpaySettlementReconRecordRepository repository;
    private final BusinessAccountValidator businessAccountValidator;

    public RazorpaySettlementReconRecordQueryService(
            RazorpaySettlementReconRecordRepository repository,
            BusinessAccountValidator businessAccountValidator) {

        this.repository = repository;
        this.businessAccountValidator = businessAccountValidator;
    }

    @Transactional(readOnly = true)
    public Page<RazorpaySettlementReconRecordResponse> searchRecords(
            UUID businessAccountId,
            String paymentId,
            String settlementId,
            String entityType,
            int page,
            int size) {

        businessAccountValidator.requireExisting(businessAccountId);

        validatePagination(page, size);

        String normalizedPaymentId = normalizeFilter(paymentId);
        String normalizedSettlementId = normalizeFilter(settlementId);
        String normalizedEntityType = normalizeEntityType(entityType);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("lastSeenAt"),
                        Sort.Order.desc("id")
                )
        );

        return repository.searchRecords(
                        businessAccountId,
                        normalizedPaymentId,
                        normalizedSettlementId,
                        normalizedEntityType,
                        pageable
                )
                .map(RazorpaySettlementReconRecordResponse::from);
    }

    private void validatePagination(int page, int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative.");
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and "
                    + MAX_PAGE_SIZE + ".");
        }
    }

    private String normalizeFilter(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private String normalizeEntityType(String entityType) {

        String normalized = normalizeFilter(entityType);

        if (normalized == null) {
            return null;
        }

        normalized = normalized.toLowerCase(Locale.ROOT);

        if (!SUPPORTED_ENTITY_TYPES.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported entity type: " + normalized);
        }

        return normalized;
    }
}
