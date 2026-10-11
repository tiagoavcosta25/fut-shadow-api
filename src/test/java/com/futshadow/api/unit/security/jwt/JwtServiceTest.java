//package com.futshadow.api.unit.security.jwt;
//
//import com.futshadow.api.identity.security.jwt.JwtProperties;
//import com.futshadow.api.identity.security.jwt.JwtService;
//import com.futshadow.api.identity.user.User;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Tag;
//import org.junit.jupiter.api.Test;
//import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
//import org.springframework.security.oauth2.jwt.Jwt;
//import org.springframework.security.oauth2.jwt.JwtEncoder;
//import org.springframework.security.oauth2.jwt.JwtValidators;
//import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
//import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
//
//import javax.crypto.SecretKey;
//import javax.crypto.spec.SecretKeySpec;
//import java.nio.charset.StandardCharsets;
//import java.time.Duration;
//import java.util.Base64;
//import java.util.UUID;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.mock;
//import static org.mockito.Mockito.when;
//
//@Tag("unit")
//class JwtServiceTest {
//
//    private static final String ISSUER = "https://api.futshadow.com";
//    private static final Duration ACCESS_TOKEN_EXPIRATION = Duration.ofMinutes(15);
//
//    private static final byte[] SECRET_BYTES =
//            "0123456789abcdef0123456789abcdef"
//                    .getBytes(StandardCharsets.UTF_8);
//
//    private static final String SECRET =
//            Base64.getEncoder().encodeToString(SECRET_BYTES);
//
//    private static final SecretKey SECRET_KEY =
//            new SecretKeySpec(SECRET_BYTES, "HmacSHA256");
//
//    private JwtEncoder encoder;
//
//    private NimbusJwtDecoder decoder;
//
//    @BeforeEach
//    void setup() {
//        encoder = NimbusJwtEncoder
//                .withSecretKey(SECRET_KEY)
//                .algorithm(MacAlgorithm.HS256)
//                .build();
//
//        decoder = NimbusJwtDecoder
//                .withSecretKey(SECRET_KEY)
//                .macAlgorithm(MacAlgorithm.HS256)
//                .build();
//
//        decoder.setJwtValidator(
//                JwtValidators.createDefaultWithIssuer(ISSUER)
//        );
//    }
//
//    @Test
//    void shouldGenerateAccessTokenWithExpectedClaims() {
//        final UUID userUid = UUID.randomUUID();
//
//        final User user = mock(User.class);
//        when(user.getUid()).thenReturn(userUid);
//
//        final JwtProperties properties = new JwtProperties(
//                ISSUER,
//                SECRET,
//                ACCESS_TOKEN_EXPIRATION
//        );
//
//        final JwtService jwtService = new JwtService(encoder, properties);
//
//        final String token = jwtService.generateAccessToken(user);
//
//        assertNotNull(token);
//        assertFalse(token.isBlank());
//
//        final Jwt jwt = decoder.decode(token);
//
//        assertEquals(ISSUER, jwt.getIssuer().toString());
//        assertEquals(userUid.toString(), jwt.getSubject());
//
//        assertNotNull(jwt.getIssuedAt());
//        assertNotNull(jwt.getExpiresAt());
//
//        assertEquals(
//                ACCESS_TOKEN_EXPIRATION,
//                Duration.between(
//                        jwt.getIssuedAt(),
//                        jwt.getExpiresAt()
//                )
//        );
//    }
//}