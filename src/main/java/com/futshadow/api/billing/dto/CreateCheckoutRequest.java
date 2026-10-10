package com.futshadow.api.billing.dto;

import com.futshadow.api.billing.BillingProduct;
import jakarta.validation.constraints.NotNull;

public record CreateCheckoutRequest(
        @NotNull
        BillingProduct billingProduct
) {}
