package com.futshadow.api.billing.checkout;

public enum BillingProduct {
    EA_FC_27_LICENSE("EA_FC_27_LICENSE");

    private final String licenseTemplateCode;

    BillingProduct(String licenseTemplateCode) {
        this.licenseTemplateCode = licenseTemplateCode;
    }

    public String getLicenseTemplateCode() {
        return licenseTemplateCode;
    }
}
