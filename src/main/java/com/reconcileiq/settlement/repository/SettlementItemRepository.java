
package com.reconcileiq.settlement.repository;

import com.reconcileiq.settlement.entity.RazorpaySettlementItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SettlementItemRepository
        extends JpaRepository<RazorpaySettlementItem, UUID> {

    List<RazorpaySettlementItem> findByBusinessAccountIdAndSettlementId(
        UUID businessAccountId,
        UUID settlementId
    );

    boolean existsByBusinessAccountIdAndPaymentId(
        UUID businessAccountId,
        UUID paymentId
    );
}
