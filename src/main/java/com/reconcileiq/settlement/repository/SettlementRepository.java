
package com.reconcileiq.settlement.repository;

import com.reconcileiq.settlement.entity.RazorpaySettlement;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SettlementRepository
        extends JpaRepository<RazorpaySettlement, UUID> {

    List<RazorpaySettlement> findByBusinessAccountId(UUID businessAccountId);

    Optional<RazorpaySettlement>
    findByBusinessAccountIdAndRazorpaySettlementId(
            UUID businessAccountId,
            String razorpaySettlementId
    );

    boolean existsByBusinessAccountIdAndRazorpaySettlementId(
            UUID businessAccountId,
            String razorpaySettlementId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s FROM RazorpaySettlement s
            WHERE s.businessAccountId = :businessAccountId
              AND s.id = :settlementId
            """)
    Optional<RazorpaySettlement> findForUpdate(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("settlementId") UUID settlementId
    );
}
