package com.futshadow.api.license_type;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LicenseTypeRepository extends JpaRepository<LicenseType, UUID> {

    Optional<LicenseType> findByCode(String code);
}