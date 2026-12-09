package com.example.note;

import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.build.JwtClaimsBuilder;

final class TestTokens {

    static final String ISSUER = "https://notes.example.com/issuer";

    private TestTokens() {
    }

    static String forTeam(String team, String user) {
        return base(user).claim("team", team).sign("privateKey.pem");
    }

    static String withoutTeam(String user) {
        return base(user).sign("privateKey.pem");
    }

    private static JwtClaimsBuilder base(String user) {
        return Jwt.issuer(ISSUER).upn(user).groups("user").expiresIn(3600);
    }
}
