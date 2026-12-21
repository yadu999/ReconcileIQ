
package com.reconcileiq.webhook.repository;

import com.reconcileiq.webhook.entity.RazorpayWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RazorpayWebhookEventRepository
        extends JpaRepository<RazorpayWebhookEvent, UUID> {

    Optional<RazorpayWebhookEvent> findByBusinessAccountIdAndEventId(
            UUID businessAccountId,
            String eventId
    );

    boolean existsByBusinessAccountIdAndEventId(
            UUID businessAccountId,
            String eventId
    );

    List<RazorpayWebhookEvent> findByBusinessAccountIdAndProcessingStatus(
            UUID businessAccountId,
            String processingStatus
    );
}
