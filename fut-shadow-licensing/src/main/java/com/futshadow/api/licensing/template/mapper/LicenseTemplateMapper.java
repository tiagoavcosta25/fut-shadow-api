package com.futshadow.api.licensing.template.mapper;

import com.futshadow.api.licensing.api.LicenseTemplateRef;
import com.futshadow.api.licensing.template.LicenseTemplate;
import com.futshadow.api.licensing.template.dto.LicenseTemplateDetails;

public final class LicenseTemplateMapper {

    private LicenseTemplateMapper() {}

    public static LicenseTemplateDetails toDetails(
            final LicenseTemplate template
    ) {
        return new LicenseTemplateDetails(
                template.getUid(),
                template.getCode(),
                template.getCreatedBy(),
                template.getValidFrom(),
                template.getExpiresAt(),
                template.getCreatedAt()
        );
    }

    public static LicenseTemplateRef toRef(final LicenseTemplate template) {
        return new LicenseTemplateRef(template.getUid(), template.getCode());
    }
}
