package com.pragma.usuarios.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CreateEmployeeRequest(

        @NotBlank(message = "El nombre es obligatorio") String nombre,
        @NotBlank(message = "El apellido es obligatorio") String apellido,
        @NotBlank @Pattern(regexp = "^\\d+$", message = "El documento debe ser numérico") String documento,
        @NotBlank @Pattern(regexp = "^\\+?\\d{1,12}$") String celular,
        @NotBlank(message = "El correo es obligatorio") @Email String correo,
        @NotBlank String clave,
        @NotNull(message = "El restaurante es obligatorio") Long idRestaurante

) {
}
