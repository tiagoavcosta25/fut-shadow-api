package com.futshadow.api.ea.persona;

import com.futshadow.api.ea.persona.exception.EaPersonaAlreadyLinkedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class EaPersonaService {

    private final EaPersonaRepository eaPersonaRepository;

    public EaPersonaService(final EaPersonaRepository eaPersonaRepository) {
        this.eaPersonaRepository = eaPersonaRepository;
    }

    @Transactional
    public EaPersona getOrCreate(
            final UUID userUid,
            final long eaPersonaId,
            final String personaName
    ) {
        final Optional<EaPersona> existing =
                eaPersonaRepository.findByEaPersonaId(eaPersonaId);

        if (existing.isPresent()) {
            return validateOwner(existing.get(), userUid);
        }

        return eaPersonaRepository.save(
                new EaPersona(userUid, eaPersonaId, personaName)
        );
    }

    public Optional<EaPersona> findByEaPersonaId(final long eaPersonaId) {
        return eaPersonaRepository.findByEaPersonaId(eaPersonaId);
    }

    private EaPersona validateOwner(
            final EaPersona eaPersona,
            final UUID userUid
    ) {
        if (!eaPersona.getUserUid().equals(userUid)) {
            throw new EaPersonaAlreadyLinkedException();
        }

        return eaPersona;
    }
}
