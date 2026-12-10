package com.pragma.usuarios.security;

import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtTokenGeneratorAdapterTest {

    private static final String SECRET = "clave-secreta-de-pruebas-con-32-caracteres-o-mas";

    private NimbusJwtDecoder decoder(String secret) {
        return NimbusJwtDecoder.withSecretKey(
                new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")).build();
    }

    private final User owner = User.builder().id(7L).correo("ana@mail.com")
            .rol(Role.builder().nombre("PROPIETARIO").build()).build();

    @Test
    void shouldGenerateTokenWithIdRoleAndEmail() {
        String token = new JwtTokenGeneratorAdapter(SECRET).generate(owner);

        // Lo leemos como lo hará el filtro: con el MISMO secreto.
        Jwt jwt = decoder(SECRET).decode(token);
        assertEquals("7", jwt.getSubject());
        assertEquals("PROPIETARIO", jwt.getClaimAsString("rol"));
        assertEquals("ana@mail.com", jwt.getClaimAsString("correo"));
        // Expira a las 2 horas.
        assertEquals(Duration.ofHours(2), Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));
    }

    @Test
    void shouldBeRejectedWithAnotherSecret() {
        String token = new JwtTokenGeneratorAdapter(SECRET).generate(owner);

        // Con otro secreto la firma no coincide: por eso Usuarios y Plazoleta deben compartir JWT_SECRET.
        assertThrows(JwtException.class,
                () -> decoder("otro-secreto-distinto-tambien-de-32-caracteres!!").decode(token));
    }
}
