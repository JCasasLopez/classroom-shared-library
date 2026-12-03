package dev.jcasaslopez.classroom.shared.security;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import dev.jcasaslopez.classroom.shared.enums.RoleName;
import dev.jcasaslopez.classroom.shared.enums.TokenPurpose;

public class GenerateJwt {

    // Default values
    private final List<String> roles = new ArrayList<>(List.of(RoleName.ROLE_USER.name()));
    private int idUser = 1;
    private String email = "user@example.com";
    private long expirationTimeMs = TokenPurpose.ACCESS.timeToLive().toMillis();
    
    private final JwtGenerator generator;

    public GenerateJwt(String base64SecretKey) {
        this.generator = new JwtGenerator(base64SecretKey);
    }

    public GenerateJwt withRoleAdmin() {
        this.roles.add(RoleName.ROLE_ADMIN.name());
        return this;
    }

    public GenerateJwt withRoleSuperAdmin() {
        this.roles.add(RoleName.ROLE_SUPERADMIN.name());
        return this;
    }

    public GenerateJwt withIdUser(int idUser) {
        this.idUser = idUser;
        return this;
    }

    public GenerateJwt withEmail(String email) {
        this.email = email;
        return this;
    }

    public GenerateJwt withExpirationInMs(long ms) {
        this.expirationTimeMs = ms;
        return this;
    }

    public String build() {
        return generator.generate(idUser, email, roles, Duration.ofMillis(expirationTimeMs));
    }
}