package com.pragma.usuarios.api.dto;

import com.pragma.usuarios.api.constants.ValidationConstants;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = ValidationConstants.EMAIL_REQUIRED)
        String correo,

        @NotBlank(message = ValidationConstants.PASSWORD_REQUIRED)
        String clave
) {
}
