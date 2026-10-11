package com.futshadow.api.billing.webhook;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedWebhookEventRepository extends JpaRepository<ProcessedWebhookEvent, String> {

    @Modifying
    @Query(
            value = """
        INSERT INTO processed_webhook_events (event_id, processed_at)
        VALUES (:eventId, now())
        ON CONFLICT (event_id) DO NOTHING
        """,
            nativeQuery = true
    )
    int reserve(@Param("eventId") String eventId);
}
