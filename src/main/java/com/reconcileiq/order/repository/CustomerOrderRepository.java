
package com.reconcileiq.order.repository;

import com.reconcileiq.order.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerOrderRepository
        extends JpaRepository<CustomerOrder, UUID> {

    List<CustomerOrder> findByBusinessAccountId(UUID businessAccountId);

    List<CustomerOrder> findByBusinessAccountIdAndStatus(
            UUID businessAccountId, String status);

    Optional<CustomerOrder> findByBusinessAccountIdAndOrderNumber(
            UUID businessAccountId, String orderNumber);

    Optional<CustomerOrder> findByBusinessAccountIdAndRazorpayOrderId(
        UUID businessAccountId,
        String razorpayOrderId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o FROM CustomerOrder o
        WHERE o.businessAccountId = :businessAccountId
        AND o.razorpayOrderId = :razorpayOrderId
    """)
     Optional<CustomerOrder> findForUpdate(
        @Param("businessAccountId") UUID businessAccountId,
        @Param("razorpayOrderId") String razorpayOrderId
);
}
