package com.pragma.usuarios.api.dto;

import com.pragma.usuarios.model.user.User;

import java.time.LocalDate;

public record UserResponse(
        Long id,
        String nombre,
        String apellido,
        String documento,
        String celular,
        LocalDate fechaNacimiento,
        String correo,
        String rol
) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getNombre(),
                user.getApellido(),
                user.getDocumento(),
                user.getCelular(),
                user.getFechaNacimiento(),
                user.getCorreo(),
                user.getRol() != null ? user.getRol().getNombre() : null

        );
    }

}
