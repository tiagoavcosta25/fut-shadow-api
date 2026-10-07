package com.futshadow.api.license_type;

import com.futshadow.api.common.exception.ResourceNotFoundException;
import com.futshadow.api.license_type.dto.CreateLicenseTypeRequest;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class LicenseTypeService {

    private final LicenseTypeRepository licenseTypeRepository;

    public LicenseTypeService(final LicenseTypeRepository licenseTypeRepository) {
        this.licenseTypeRepository = licenseTypeRepository;
    }

    public LicenseType createLicenseType(
            final UUID userUid,
            final CreateLicenseTypeRequest request
    ) {
        final LicenseType licenseType = new LicenseType(request.code(), request.claimPolicy(), userUid);

        return licenseTypeRepository.save(licenseType);
    }

    public LicenseType findByCode(final String code) {
        return licenseTypeRepository.findByCode(code)
                .orElseThrow(ResourceNotFoundException::new);
    }
}
