package com.futshadow.api.billing;

import com.futshadow.api.billing.dto.Checkout;
import com.futshadow.api.billing.paddle.PaddleClient;
import com.futshadow.api.billing.paddle.PaddleProperties;
import com.futshadow.api.billing.paddle.dto.CreatedTransaction;
import com.futshadow.api.billing.paddle.dto.PaddleWebhookEvent;
import com.futshadow.api.billing.paddle.dto.PaddleWebhookTransaction;
import com.futshadow.api.license.LicenseService;
import com.futshadow.api.license_template.LicenseTemplate;
import com.futshadow.api.license_template.LicenseTemplateService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Service
public class BillingService {

    private final LicenseTemplateService licenseTemplateService;
    private final LicenseService licenseService;
    private final PaymentService paymentService;
    private final PaddleClient paddleClient;
    private final ProcessedWebhookEventRepository webhookEventRepository;
    private final PaddleProperties paddleProperties;

    public BillingService(
            final LicenseTemplateService licenseTemplateService,
            final LicenseService licenseService,
            final PaymentService paymentService,
            final PaddleClient paddleClient,
            final ProcessedWebhookEventRepository webhookEventRepository,
            final PaddleProperties paddleProperties
    ) {
        this.licenseTemplateService = licenseTemplateService;
        this.licenseService = licenseService;
        this.paymentService = paymentService;
        this.paddleClient = paddleClient;
        this.webhookEventRepository = webhookEventRepository;
        this.paddleProperties = paddleProperties;
    }

    public Checkout createCheckout(
            final UUID userUid,
            final BillingProduct product
    ) {
        final LicenseTemplate licenseTemplate = licenseTemplateService.findByCode(product.getLicenseTemplateCode());
        final String priceId = getPriceIdForProduct(product);

        final Payment payment = paymentService.createPending(userUid, licenseTemplate);

        final CreatedTransaction transaction =
                paddleClient.createTransaction(
                        payment.getUid(),
                        priceId
                );

        paymentService.assignExternalTransactionId(payment.getUid(), transaction.transactionId());

        return new Checkout(payment.getUid(), transaction.checkoutUrl());
    }

    @Transactional
    public void handleTransactionCompleted(final PaddleWebhookEvent event) {
        final String eventId = requireNonNull(event.eventId());

        final int inserted = webhookEventRepository.reserve(eventId);

        if (inserted == 0) {
            return;
        }

        final PaddleWebhookTransaction transaction = requireNonNull(event.data());
        final String transactionId = requireNonNull(transaction.id());
        final Map<String, String> customData = requireNonNull(transaction.customData());
        final String paymentUidRaw = requireNonNull(customData.get("fut_shadow_payment_uid"));

        final UUID paymentUid;

        try {
            paymentUid = UUID.fromString(paymentUidRaw);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Invalid FUT Shadow payment UID in Paddle webhook",
                    e
            );
        }

        final Payment payment = paymentService.findByUid(paymentUid);

        if (!transactionId.equals(payment.getExternalTransactionId())) {
            throw new IllegalStateException(
                    "Paddle transaction does not match payment"
            );
        }

        payment.markAsPaid();

        licenseService.issueLicense(
                payment.getUserUid(),
                payment.getLicenseTemplate().getCode()
        );
    }

    private String getPriceIdForProduct(BillingProduct product) {
        return switch(product) {
            case EA_FC_27_LICENSE -> paddleProperties.eaFc27PriceId();
        };
    }
}
