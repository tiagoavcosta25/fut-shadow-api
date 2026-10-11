package com.futshadow.api.licensing.template;

import com.futshadow.api.shared.exception.ResourceNotFoundException;
import com.futshadow.api.licensing.template.dto.CreateLicenseTemplateRequest;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class LicenseTemplateService {

    private final LicenseTemplateRepository licenseTemplateRepository;

    public LicenseTemplateService(final LicenseTemplateRepository licenseTemplateRepository) {
        this.licenseTemplateRepository = licenseTemplateRepository;
    }

    public LicenseTemplate createLicenseTemplate(
            final UUID userUid,
            final CreateLicenseTemplateRequest request
    ) {
        final LicenseTemplate licenseTemplate =
                new LicenseTemplate(
                        request.code(),
                        userUid,
                        request.validFrom(),
                        request.expiresAt()
                );

        return licenseTemplateRepository.save(licenseTemplate);


    }

    public LicenseTemplate findByCode(final String code) {
        return licenseTemplateRepository
                .findByCode(code)
                .orElseThrow(ResourceNotFoundException::new);
    }
}
