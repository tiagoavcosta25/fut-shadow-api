package com.futshadow.api.licensing.template;

import com.futshadow.api.licensing.api.LicenseTemplateRef;
import com.futshadow.api.licensing.template.dto.CreateLicenseTemplateRequest;
import com.futshadow.api.licensing.template.dto.LicenseTemplateDetails;
import com.futshadow.api.licensing.template.mapper.LicenseTemplateMapper;
import com.futshadow.api.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class LicenseTemplateService {

    private final LicenseTemplateRepository licenseTemplateRepository;

    public LicenseTemplateService(final LicenseTemplateRepository licenseTemplateRepository) {
        this.licenseTemplateRepository = licenseTemplateRepository;
    }

    @Transactional
    public LicenseTemplateDetails createLicenseTemplate(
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

        final LicenseTemplate savedTemplate = licenseTemplateRepository.save(licenseTemplate);

        return LicenseTemplateMapper.toDetails(savedTemplate);
    }

    @Transactional(readOnly = true)
    public LicenseTemplateRef findTemplateRefByCode(final String code) {
        final LicenseTemplate template =
                licenseTemplateRepository
                        .findByCode(code)
                        .orElseThrow(ResourceNotFoundException::new);

        return LicenseTemplateMapper.toRef(template);
    }
}
