package com.futshadow.api.billing.webhook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

import static java.util.Objects.requireNonNull;

@Entity
@Table(name = "processed_webhook_events")
public class ProcessedWebhookEvent {

    @Id
    private String eventId;

    @Column(nullable = false)
    private Instant processedAt;

    protected ProcessedWebhookEvent() {}

    public ProcessedWebhookEvent(final String eventId) {
        this.eventId = requireNonNull(eventId);
        this.processedAt = Instant.now();
    }
}