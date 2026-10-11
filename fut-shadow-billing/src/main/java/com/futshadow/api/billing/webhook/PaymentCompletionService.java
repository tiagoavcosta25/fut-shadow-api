package com.futshadow.api.billing.webhook;

import com.futshadow.api.billing.payment.Payment;
import com.futshadow.api.billing.payment.PaymentService;
import com.futshadow.api.licensing.api.LicensingFacade;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Service
public class PaymentCompletionService {

    private final LicensingFacade licensingFacade;
    private final PaymentService paymentService;
    private final ProcessedWebhookEventRepository webhookEventRepository;

    public PaymentCompletionService(
            final LicensingFacade licensingFacade,
            final PaymentService paymentService,
            final ProcessedWebhookEventRepository webhookEventRepository
    ) {
        this.licensingFacade = licensingFacade;
        this.paymentService = paymentService;
        this.webhookEventRepository = webhookEventRepository;
    }

    @Transactional
    public void complete(final PaymentCompletionCommand event) {
        final String eventId = requireNonNull(event.eventId());
        final String transactionId = requireNonNull(event.transactionId());
        final UUID paymentUid = requireNonNull(event.paymentUid());

        final int inserted = webhookEventRepository.reserve(eventId);

        if (inserted == 0) {
            return;
        }

        final Payment payment = paymentService.findByUid(paymentUid);

        if (!transactionId.equals(payment.getExternalTransactionId())) {
            throw new IllegalStateException(
                    "External transaction does not match payment"
            );
        }

        payment.markAsPaid();

        licensingFacade.issueLicense(
                payment.getUserUid(),
                payment.getLicenseTemplateUid()
        );
    }
}
