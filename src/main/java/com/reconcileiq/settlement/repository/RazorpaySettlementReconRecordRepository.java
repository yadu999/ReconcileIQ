
package com.reconcileiq.settlement.repository;

import com.reconcileiq.settlement.entity.RazorpaySettlementReconRecord;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RazorpaySettlementReconRecordRepository
        extends JpaRepository<RazorpaySettlementReconRecord, UUID>,
                RazorpaySettlementReconRecordRepositoryCustom {

    Optional<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndEntityTypeAndEntityId(
            UUID businessAccountId,
            String entityType,
            String entityId
    );

    boolean existsByBusinessAccountIdAndEntityTypeAndEntityId(
            UUID businessAccountId,
            String entityType,
            String entityId
    );

    List<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndSettlementId(
            UUID businessAccountId,
            String settlementId
    );

    List<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndPaymentId(
            UUID businessAccountId,
            String paymentId
    );

    List<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndOrderId(
            UUID businessAccountId,
            String orderId
    );

    List<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndLastSeenRunId(
            UUID businessAccountId,
            UUID lastSeenRunId
    );
}
