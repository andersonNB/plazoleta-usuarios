package com.pragma.usuarios.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record CreateOwnerRequest(
        @NotBlank(message = "El nombre es obligatorio") String nombre,
        @NotBlank(message = "El apellido es obligatorio") String apellido,
        @NotBlank @Pattern(regexp = "^\\d+$", message = "El documento debe ser numérico") String documento,
        @NotBlank @Pattern(regexp = "^\\+?\\d{1,12}$") String celular,
        @NotNull LocalDate fechaNacimiento,
        @NotBlank(message = "El correo es obligatorio") @Email String correo,
        @NotBlank String clave
) {
}
