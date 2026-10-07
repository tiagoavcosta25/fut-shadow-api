package com.futshadow.api.license_template;

import com.futshadow.api.common.exception.ResourceNotFoundException;
import com.futshadow.api.license_template.dto.CreateLicenseTemplateRequest;
import com.futshadow.api.license_template.dto.CreateLicenseTemplateResponse;
import com.futshadow.api.license_type.LicenseType;
import com.futshadow.api.license_type.LicenseTypeService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class LicenseTemplateService {

    private final LicenseTemplateRepository licenseTemplateRepository;
    private final LicenseTypeService licenseTypeService;

    public LicenseTemplateService(
            final LicenseTemplateRepository licenseTemplateRepository,
            final LicenseTypeService licenseTypeService
    ) {
        this.licenseTemplateRepository = licenseTemplateRepository;
        this.licenseTypeService = licenseTypeService;
    }

    @Transactional
    public CreateLicenseTemplateResponse createLicenseTemplate(
            final UUID userUid,
            final CreateLicenseTemplateRequest request
    ) {
        final LicenseType licenseType = licenseTypeService.findByCode(request.licenseTypeCode());

        final LicenseTemplate licenseTemplate =
                new LicenseTemplate(
                        request.code(),
                        licenseType,
                        userUid,
                        request.validFrom(),
                        request.expiresAt()
                );

        final LicenseTemplate savedLicenseTemplate = licenseTemplateRepository.save(licenseTemplate);

        return new CreateLicenseTemplateResponse(
                savedLicenseTemplate.getUid(),
                savedLicenseTemplate.getCode(),
                licenseType.getCode(),
                savedLicenseTemplate.getValidFrom(),
                savedLicenseTemplate.getExpiresAt(),
                savedLicenseTemplate.getCreatedAt()
        );
    }

    public LicenseTemplate findByCode(final String code) {
        return licenseTemplateRepository
                .findByCode(code)
                .orElseThrow(ResourceNotFoundException::new);
    }
}
