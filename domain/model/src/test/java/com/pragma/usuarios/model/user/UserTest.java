package com.pragma.usuarios.model.user;

import com.pragma.usuarios.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Reglas propias del usuario (HU-1, HU-6, HU-8): se prueban sin Spring, sin BD y sin mocks.
class UserTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    private User.UserBuilder valid() {
        return User.builder().nombre("Ana").apellido("Pérez").documento("123").celular("+573001112233")
                .correo("ana@mail.com").clave("1234");
    }

    private void expectError(User user, String message) {
        assertEquals(message, assertThrows(BusinessException.class, user::validate).getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana@mail.com", "ana.p+1@mail.com.co", "a_b@sub.mail.co"})
    void shouldAcceptValidEmails(String email) {
        assertDoesNotThrow(() -> valid().correo(email).build().validate());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana", "ana@", "@mail.com", "ana@mail", "a na@mail.com", "ana@mail..com", "ana@@mail.com", "ana@mail.com."})
    void shouldRejectInvalidEmails(String email) {
        expectError(valid().correo(email).build(), "El correo no es válido");
    }

    @Test
    void shouldRejectHugeEmailWithoutBreaking() {
        // Sin límite de largo, la expresión regular lanza StackOverflowError (500) en un registro público.
        expectError(valid().correo("a@a" + ".a".repeat(100_000)).build(), "El correo no es válido");
    }

    @Test
    void shouldRejectInvalidFields() {
        expectError(valid().nombre(null).build(), "El nombre es obligatorio");
        expectError(valid().apellido(" ").build(), "El apellido es obligatorio");
        expectError(valid().documento(null).build(), "El documento es obligatorio");
        expectError(valid().documento("12A").build(), "El documento debe ser numérico");
        expectError(valid().celular(null).build(), "El celular es obligatorio");
        expectError(valid().celular("+5730011122334").build(), "El celular debe tener máximo 13 caracteres y puede iniciar con +");
        expectError(valid().correo(null).build(), "El correo es obligatorio");
        expectError(valid().clave("").build(), "La clave es obligatoria");
    }

    @Test
    void shouldRequireOwnerToBeAdult() {
        User turns18Today = valid().fechaNacimiento(TODAY.minusYears(18)).build();
        User turns18Tomorrow = valid().fechaNacimiento(TODAY.minusYears(18).plusDays(1)).build();
        User withoutBirthDate = valid().build();

        assertDoesNotThrow(() -> turns18Today.validateAdult(TODAY));
        assertEquals("El usuario debe ser mayor de edad",
                assertThrows(BusinessException.class, () -> turns18Tomorrow.validateAdult(TODAY)).getMessage());
        assertEquals("La fecha de nacimiento es obligatoria",
                assertThrows(BusinessException.class, () -> withoutBirthDate.validateAdult(TODAY)).getMessage());
    }
}
