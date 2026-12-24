
package com.reconcileiq.settlement.repository;

import com.reconcileiq.settlement.entity.RazorpaySettlementReconRecord;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    Page<RazorpaySettlementReconRecord>
    findByBusinessAccountId(
            UUID businessAccountId,
            Pageable pageable
    );

    Page<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndPaymentId(
            UUID businessAccountId,
            String paymentId,
            Pageable pageable
    );

    Page<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndSettlementId(
            UUID businessAccountId,
            String settlementId,
            Pageable pageable
    );

    Page<RazorpaySettlementReconRecord>
    findByBusinessAccountIdAndEntityType(
            UUID businessAccountId,
            String entityType,
            Pageable pageable
    );

    @Query("""
            SELECT r
            FROM RazorpaySettlementReconRecord r
            WHERE r.businessAccountId = :businessAccountId
              AND (:paymentId IS NULL OR r.paymentId = :paymentId)
              AND (:settlementId IS NULL OR r.settlementId = :settlementId)
              AND (:entityType IS NULL OR r.entityType = :entityType)
            """)
    Page<RazorpaySettlementReconRecord> searchRecords(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("paymentId") String paymentId,
            @Param("settlementId") String settlementId,
            @Param("entityType") String entityType,
            Pageable pageable
    );
}
