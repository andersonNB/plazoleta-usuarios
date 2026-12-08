package com.pragma.usuarios.api.dto;

import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.user.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Prueba la "fábrica" UserResponse.from: que copie cada campo y que no reviente si falta el rol.
class UserResponseTest {

    @Test
    void shouldCopyEveryFieldAndFlattenRoleToItsName() {
        // Usuario como lo devuelve el caso de uso tras guardar: con id y rol.
        User user = User.builder()
                .id(1L).nombre("Ana").apellido("Pérez").documento("123")
                .celular("+573001112233").fechaNacimiento(LocalDate.of(2000, 1, 1))
                .correo("ana@mail.com").clave("hash")
                .rol(Role.builder().id(2L).nombre("PROPIETARIO").build())
                .build();

        UserResponse response = UserResponse.from(user);

        // Cada campo comprobado: si alguien cambia el orden en new UserResponse(...), un assert falla.
        assertEquals(1L, response.id());
        assertEquals("Ana", response.nombre());
        assertEquals("Pérez", response.apellido());
        assertEquals("123", response.documento());
        assertEquals("+573001112233", response.celular());
        assertEquals(LocalDate.of(2000, 1, 1), response.fechaNacimiento());
        assertEquals("ana@mail.com", response.correo());
        // El rol llega "aplanado": solo su nombre, no el objeto completo.
        assertEquals("PROPIETARIO", response.rol());
        // No hay assert de clave porque el record ni siquiera tiene ese campo: imposible filtrarla.
    }

    @Test
    void shouldReturnNullRoleWhenUserHasNoRole() {
        // Caso borde: usuario sin rol. Antes de la corrección esto lanzaba NullPointerException.
        User user = User.builder().id(1L).nombre("Ana").build();

        assertNull(UserResponse.from(user).rol());
    }
}
