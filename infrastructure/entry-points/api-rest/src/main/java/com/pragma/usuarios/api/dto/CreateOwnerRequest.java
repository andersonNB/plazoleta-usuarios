package com.pragma.usuarios.api.dto;

import com.pragma.usuarios.api.constants.ValidationConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record CreateOwnerRequest(
        @NotBlank(message = ValidationConstants.NAME_REQUIRED) String nombre,
        @NotBlank(message = ValidationConstants.LAST_NAME_REQUIRED) String apellido,
        @NotBlank @Pattern(regexp = ValidationConstants.ONLY_NUMBERS, message = ValidationConstants.DOCUMENT_NUMERIC) String documento,
        @NotBlank @Pattern(regexp = ValidationConstants.PHONE) String celular,
        @NotNull LocalDate fechaNacimiento,
        @NotBlank(message = ValidationConstants.EMAIL_REQUIRED) @Email String correo,
        @NotBlank String clave
) {
}
