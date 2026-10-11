package com.futshadow.api.licensing.template;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LicenseTemplateRepository extends JpaRepository<LicenseTemplate, UUID> {

    Optional<LicenseTemplate> findByCode(String code);
}
