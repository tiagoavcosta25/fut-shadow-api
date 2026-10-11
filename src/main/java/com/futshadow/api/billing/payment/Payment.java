package com.futshadow.api.billing.payment;

import com.futshadow.api.licensing.template.LicenseTemplate;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @Column(name = "user_uid", nullable = false)
    private UUID userUid;

    @Column(name = "provider", length = 32, nullable = false)
    private String provider;

    @Column(name = "external_transaction_id", length = 128, unique = true)
    private String externalTransactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "license_template_uid", nullable = false)
    private LicenseTemplate licenseTemplate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "payment_status")
    private PaymentStatus paymentStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected Payment() {}

    public Payment(
            final UUID userUid,
            final String provider,
            final LicenseTemplate licenseTemplate
    ) {
        this.userUid = requireNonNull(userUid);
        this.provider = requireNonNull(provider);
        this.licenseTemplate = requireNonNull(licenseTemplate);
        this.paymentStatus = PaymentStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public UUID getUid() {
        return uid;
    }

    public UUID getUserUid() {
        return userUid;
    }

    public String getProvider() {
        return provider;
    }

    public String getExternalTransactionId() {
        return externalTransactionId;
    }

    public LicenseTemplate getLicenseTemplate() {
        return licenseTemplate;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public void assignExternalTransactionId(final String externalTransactionId) {
        if (this.externalTransactionId != null) {
            throw new IllegalStateException(
                    "External transaction ID already assigned"
            );
        }

        this.externalTransactionId = requireNonNull(externalTransactionId);
    }

    public void markAsPaid() {
        if (paymentStatus == PaymentStatus.PAID) {
            return;
        }

        if (paymentStatus != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending payments can be marked as paid"
            );
        }

        paidAt = Instant.now();
        paymentStatus = PaymentStatus.PAID;
    }

    @Override
    public String toString() {
        return "Payment{" +
                "uid=" + uid +
                ", userUid=" + userUid +
                ", provider='" + provider + '\'' +
                ", externalTransactionId='" + externalTransactionId + '\'' +
                ", paymentStatus=" + paymentStatus +
                ", createdAt=" + createdAt +
                ", paidAt=" + paidAt +
                '}';
    }
}
