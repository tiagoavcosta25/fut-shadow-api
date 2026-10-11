package com.futshadow.api.licensing.license;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface LicenseRepository extends JpaRepository<License, UUID> {

    @Query("""
        SELECT l
        FROM License l
        JOIN FETCH l.licenseTemplate lt
        WHERE l.userUid = :userUid
            AND l.revokedAt IS NULL
            AND :now >= lt.validFrom
            AND :now < lt.expiresAt
    """)
    Optional<License> findActiveLicense(
            UUID userUid,
            Instant now
    );
}
