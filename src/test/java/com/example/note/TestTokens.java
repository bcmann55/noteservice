package com.example.note;

import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.build.JwtClaimsBuilder;

import java.time.Instant;

final class TestTokens {

    static final String ISSUER = "https://notes.example.com/issuer";
    static final String AUDIENCE = "notes-service";

    private TestTokens() {
    }

    static String forTeam(String team, String user) {
        return base(user).claim("team", team).sign("privateKey.pem");
    }

    static String withoutTeam(String user) {
        return base(user).sign("privateKey.pem");
    }

    static String withIssuer(String issuer) {
        return Jwt.issuer(issuer).audience(AUDIENCE).upn("mallory").groups("user")
                .claim("team", "team-a").expiresIn(3600).sign("privateKey.pem");
    }

    static String withAudience(String audience) {
        JwtClaimsBuilder builder = Jwt.issuer(ISSUER).upn("mallory").groups("user")
                .claim("team", "team-a").expiresIn(3600);
        if (audience != null) {
            builder.audience(audience);
        }
        return builder.sign("privateKey.pem");
    }

    static String withGroups(String... groups) {
        return Jwt.issuer(ISSUER).audience(AUDIENCE).upn("mallory").groups(java.util.Set.of(groups))
                .claim("team", "team-a").expiresIn(3600).sign("privateKey.pem");
    }

    static String withoutGroups() {
        return Jwt.issuer(ISSUER).audience(AUDIENCE).upn("mallory")
                .claim("team", "team-a").expiresIn(3600).sign("privateKey.pem");
    }

    static String issuedAndExpiring(Instant issuedAt, Instant expiresAt) {
        return Jwt.issuer(ISSUER).audience(AUDIENCE).upn("mallory").groups("user")
                .claim("team", "team-a").issuedAt(issuedAt).expiresAt(expiresAt).sign("privateKey.pem");
    }

    private static JwtClaimsBuilder base(String user) {
        return Jwt.issuer(ISSUER).audience(AUDIENCE).upn(user).groups("user").expiresIn(3600);
    }
}
