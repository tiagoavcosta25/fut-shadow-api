package com.futshadow.api.billing.checkout;

import com.futshadow.api.billing.checkout.dto.Checkout;
import com.futshadow.api.billing.paddle.client.PaddleClient;
import com.futshadow.api.billing.paddle.client.dto.CreatedTransaction;
import com.futshadow.api.billing.paddle.config.PaddleProperties;
import com.futshadow.api.billing.payment.Payment;
import com.futshadow.api.billing.payment.PaymentService;
import com.futshadow.api.licensing.api.LicenseTemplateRef;
import com.futshadow.api.licensing.api.LicensingFacade;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CheckoutService {

    private final LicensingFacade licensingFacade;
    private final PaymentService paymentService;
    private final PaddleClient paddleClient;
    private final PaddleProperties paddleProperties;

    public CheckoutService(
            final LicensingFacade licensingFacade,
            final PaymentService paymentService,
            final PaddleClient paddleClient,
            final PaddleProperties paddleProperties
    ) {
        this.licensingFacade = licensingFacade;
        this.paymentService = paymentService;
        this.paddleClient = paddleClient;
        this.paddleProperties = paddleProperties;
    }

    public Checkout createCheckout(
            final UUID userUid,
            final BillingProduct product
    ) {
        final LicenseTemplateRef licenseTemplateRef =
                licensingFacade.findTemplate(product.getLicenseTemplateCode());

        final String priceId = getPriceIdForProduct(product);

        final Payment payment = paymentService.createPending(userUid, licenseTemplateRef);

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
