package com.pragma.usuarios.api.dto;

import java.time.LocalDate;

public record CreateOwnerRequest(
        String nombre,
        String apellido,
        String documento,
        String celular,
        LocalDate fechaNacimiento,
        String correo,
        String clave
) {
}
