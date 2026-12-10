package com.pragma.usuarios.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba el adaptador real de bcrypt. Sin mocks: aquí queremos ver que de verdad encripta.
class BcryptPasswordEncoderAdapterTest {

    private static final String RAW_PASSWORD = "MiClave123";

    // Se crea con new, igual que lo haría Spring con @Component (no necesita dependencias).
    private final BcryptPasswordEncoderAdapter adapter = new BcryptPasswordEncoderAdapter();

    @Test
    void shouldNotReturnThePlainPassword() {
        // Lo mínimo: la clave guardada en BD nunca debe ser la original.
        assertNotEquals(RAW_PASSWORD, adapter.encode(RAW_PASSWORD));
    }

    @Test
    void shouldReturnABcryptHash() {
        // Todo hash bcrypt empieza con "$2a$" (versión del algoritmo); así sabemos que se usó bcrypt y no otra cosa.
        assertTrue(adapter.encode(RAW_PASSWORD).startsWith("$2a$"));
    }

    @Test
    void shouldProduceAHashThatMatchesTheOriginalPassword() {
        String hash = adapter.encode(RAW_PASSWORD);

        // matches() es lo que usará el login (HU-5): compara la clave escrita con el hash guardado.
        // Si esto falla, nadie podría iniciar sesión aunque escriba bien su clave.
        assertTrue(new BCryptPasswordEncoder().matches(RAW_PASSWORD, hash));
    }

    @Test
    void shouldProduceDifferentHashesForTheSamePassword() {
        // bcrypt agrega una "sal" aleatoria: dos usuarios con la misma clave tienen hashes distintos en BD.
        assertNotEquals(adapter.encode(RAW_PASSWORD), adapter.encode(RAW_PASSWORD));
    }

    @Test
    void shouldMatchOnlyTheCorrectPassword() {
        // HU-5: matches() del adaptador es lo que usa LoginUseCase.
        String hash = adapter.encode(RAW_PASSWORD);

        assertTrue(adapter.matches(RAW_PASSWORD, hash));
        assertFalse(adapter.matches("OtraClave", hash));
    }
}
