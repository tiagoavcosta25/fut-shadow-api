package com.futshadow.api.billing;

import com.futshadow.api.billing.dto.Checkout;
import com.futshadow.api.billing.paddle.PaddleClient;
import com.futshadow.api.billing.paddle.PaddleProperties;
import com.futshadow.api.billing.paddle.dto.CreatedTransaction;
import com.futshadow.api.license_template.LicenseTemplate;
import com.futshadow.api.license_template.LicenseTemplateService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class BillingService {

    private final LicenseTemplateService licenseTemplateService;
    private final PaymentService paymentService;
    private final PaddleClient paddleClient;
    private final PaddleProperties paddleProperties;

    public BillingService(
            final LicenseTemplateService licenseTemplateService,
            final PaymentService paymentService,
            final PaddleClient paddleClient,
            final PaddleProperties paddleProperties
    ) {
        this.licenseTemplateService = licenseTemplateService;
        this.paymentService = paymentService;
        this.paddleClient = paddleClient;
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

    private String getPriceIdForProduct(BillingProduct product) {
        return switch(product) {
            case EA_FC_27_LICENSE -> paddleProperties.eaFc27PriceId();
        };
    }
}
