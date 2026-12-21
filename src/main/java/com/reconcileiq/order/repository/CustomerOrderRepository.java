
package com.reconcileiq.order.repository;

import com.reconcileiq.order.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
