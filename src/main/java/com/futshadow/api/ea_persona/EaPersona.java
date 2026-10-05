package com.futshadow.api.ea_persona;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "ea_personas")
public class EaPersona {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @Column(name = "user_uid", nullable = false)
    private UUID userUid;

    @Column(name = "ea_persona_id", nullable = false, unique = true)
    private long eaPersonaId;

    @Column(name = "persona_name", length = 50)
    private String personaName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EaPersona() {}

    public EaPersona(
            final UUID userUid,
            final long eaPersonaId
    ) {
        this.userUid = Objects.requireNonNull(userUid);
        this.eaPersonaId = eaPersonaId;
        this.createdAt = Instant.now();
    }

    public EaPersona(
            final UUID userUid,
            final long eaPersonaId,
            final String personaName
    ) {
        this(userUid, eaPersonaId);
        this.personaName = personaName;
    }

    public UUID getUid() {
        return uid;
    }

    public UUID getUserUid() {
        return userUid;
    }

    public long getEaPersonaId() {
        return eaPersonaId;
    }

    public String getPersonaName() {
        return personaName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "EaPersona{" +
                "userUid=" + uid +
                ", userUid=" + userUid +
                ", eaPersonaId=" + eaPersonaId +
                ", personaName='" + personaName + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
