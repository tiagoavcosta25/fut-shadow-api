package com.futshadow.api.billing.checkout.dto;

import com.futshadow.api.billing.checkout.BillingProduct;
import jakarta.validation.constraints.NotNull;

public record CreateCheckoutRequest(
        @NotNull
        BillingProduct billingProduct
) {}
