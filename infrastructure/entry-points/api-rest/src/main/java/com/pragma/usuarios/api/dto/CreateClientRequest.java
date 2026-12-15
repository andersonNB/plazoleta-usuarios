package com.pragma.usuarios.api.dto;

public record CreateClientRequest(
        String nombre,
        String apellido,
        String documento,
        String celular,
        String correo,
        String clave
) {
}
