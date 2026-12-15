package com.pragma.usuarios.api.dto;

public record CreateEmployeeRequest(
        String nombre,
        String apellido,
        String documento,
        String celular,
        String correo,
        String clave,
        Long idRestaurante
) {
}
