# FUT Shadow — Admin Authorization

## Current decision

FUT Shadow currently uses **JWT role claims + Spring Method Security** for admin authorization.

Current flow:

```text
User logs in
→ backend reads User.role from DB
→ access JWT receives claim role=USER|ADMIN
→ JwtAuthenticationConverter maps role to ROLE_*
→ @PreAuthorize("hasRole('ADMIN')")
→ ADMIN allowed / USER receives 403
```

This is now the preferred current implementation. A DB lookup on every admin request is not required.

---

## JWT claims

Access tokens currently contain the identity/session claims plus role:

```json
{
  "sub": "user-uuid",
  "sid": "session-uuid",
  "role": "ADMIN",
  "iat": 0,
  "exp": 0
}
```

Example generation:

```java
final JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(jwtProperties.issuer())
        .subject(user.getUid().toString())
        .claim("sid", session.getUid().toString())
        .claim("role", user.getRole().name())
        .issuedAt(now)
        .expiresAt(now.plus(jwtProperties.accessTokenExpiration()))
        .build();
```

`role` is not confidential information. JWT payloads are readable; the JWT signature protects integrity.

---

## Spring Security mapping

Method security must be enabled:

```java
@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
}
```

The JWT role claim is converted into a Spring authority:

```java
@Bean
JwtAuthenticationConverter jwtAuthenticationConverter() {
    final JwtGrantedAuthoritiesConverter authoritiesConverter =
            new JwtGrantedAuthoritiesConverter();

    authoritiesConverter.setAuthoritiesClaimName("role");
    authoritiesConverter.setAuthorityPrefix("ROLE_");

    final JwtAuthenticationConverter authenticationConverter =
            new JwtAuthenticationConverter();

    authenticationConverter.setJwtGrantedAuthoritiesConverter(
            authoritiesConverter
    );

    return authenticationConverter;
}
```

And the converter is connected to the Resource Server:

```java
.oauth2ResourceServer(oauth2 ->
        oauth2.jwt(jwt ->
                jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)
        )
)
```

Mental model:

```text
JWT role = ADMIN
→ ROLE_ADMIN
→ hasRole("ADMIN")
→ allowed
```

---

## Protecting admin endpoints

Preferred current style:

```java
@PreAuthorize("hasRole('ADMIN')")
@PostMapping
public ResponseEntity<?> createSomething(...) {
    ...
}
```

Examples:

```text
POST /api/admin/license-types
POST /api/admin/license-templates
POST /api/admin/licenses
```

Expected HTTP behavior:

```text
No/invalid/expired JWT
→ 401 Unauthorized

Valid JWT with USER
→ 403 Forbidden

Valid JWT with ADMIN
→ method executes
```

Spring Security handles the normal `401/403` authorization path. The application `ApiExceptionHandler` does not need a custom handler just for `@PreAuthorize` to work.

If FUT Shadow later needs the same JSON error envelope for Spring Security failures, configure an `AuthenticationEntryPoint` and `AccessDeniedHandler`.

---

## Role freshness trade-off

Because the role is carried in the access JWT, a role change in the DB is not reflected until a new JWT is issued.

Example with a 15-minute access token:

```text
12:00 ADMIN JWT issued
12:05 DB role changed ADMIN → USER
12:10 existing JWT still says ADMIN
12:15 token expires
next access token contains USER
```

This is accepted for v1 because access tokens are short-lived.

If immediate role revocation becomes necessary later, options include checking current role/session state against the DB for sensitive operations. Do not add this complexity without a concrete need.

---

## `created_by`

Administrative resources such as license types/templates currently record who created them:

```text
license_types.created_by
license_templates.created_by
```

These columns reference `users.uid`.

Java can keep them as UUIDs:

```java
@Column(name = "created_by", nullable = false)
private UUID createdBy;
```

The value must come from the authenticated identity:

```java
final UUID creatorUid = UUID.fromString(jwt.getSubject());
```

Never accept `createdBy` from the client body.

`created_by` is historical audit data:

```text
"who created this?"
```

It does not mean that the user must remain an ADMIN forever.

---

## UserRole

```java
public enum UserRole {
    USER,
    ADMIN
}
```

PostgreSQL native enum mapping:

```java
@Enumerated(EnumType.STRING)
@JdbcTypeCode(SqlTypes.NAMED_ENUM)
@Column(
        name = "role",
        nullable = false,
        columnDefinition = "user_role"
)
private UserRole role;
```

Normal registration always creates:

```java
role = UserRole.USER;
```

`RegisterRequest` must never accept a role supplied by the client.

Admin promotion is a separate trusted/admin operation or a controlled DB operation during early development.

---

## Current recommendation

Use:

```text
JWT sub
→ user identity

JWT sid
→ authenticated session identity

JWT role
→ Spring authority

@PreAuthorize("hasRole('ADMIN')")
→ admin authorization
```

Do not add complex RBAC yet. `USER` and `ADMIN` are enough for the current licensing/admin work.
