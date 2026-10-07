package com.futshadow.api.license;

import com.futshadow.api.license_template.LicenseTemplate;
import com.futshadow.api.license_template.LicenseTemplateService;
import com.futshadow.api.user.UserService;
import com.futshadow.api.user.exception.UserNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class LicenseService {

    private final UserService userService;
    private final LicenseTemplateService licenseTemplateService;
    private final LicenseRepository licenseRepository;

    public LicenseService(
            final UserService userService,
            final LicenseTemplateService licenseTemplateService,
            final LicenseRepository licenseRepository
    ) {
        this.userService = userService;
        this.licenseTemplateService = licenseTemplateService;
        this.licenseRepository = licenseRepository;
    }

    @Transactional
    public License issueLicense(
            final UUID userUid,
            final String licenseTemplateCode
    ) {
        if (!userService.existsByUid(userUid)) {
            throw new UserNotFoundException();
        }

        final LicenseTemplate licenseTemplate =
                licenseTemplateService.findByCode(licenseTemplateCode);

        final License license = new License(userUid, licenseTemplate);

        return licenseRepository.save(license);
    }

}
