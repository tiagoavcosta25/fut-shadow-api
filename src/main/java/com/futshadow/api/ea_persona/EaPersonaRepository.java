package com.futshadow.api.ea_persona;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EaPersonaRepository extends JpaRepository<EaPersona, UUID> {

    Optional<EaPersona> findByEaPersonaId(long eaPersonaId);
}
