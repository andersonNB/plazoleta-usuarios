package com.pragma.usuarios.usecase.createowner;

import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.UserAlreadyExistsException;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.role.gateways.RoleRepository;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.PasswordEncoder;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.Period;

@RequiredArgsConstructor
public class CreateOwnerUseCase {

    private static final int MIN_AGE = 18;
    private static final String OWNER_ROLE = "PROPIETARIO";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;


    public User execute(User user) {

        LocalDate today = LocalDate.now();

        if (Period.between(user.getFechaNacimiento(), today).getYears() < MIN_AGE) {
            throw new BusinessException("El usuario debe ser mayor de edad");
        }


        if (userRepository.existsByCorreo(user.getCorreo())) {
            throw new UserAlreadyExistsException("El correo ya está registrado");
        }

        Role role = roleRepository.findByNombre(OWNER_ROLE).orElseThrow(() -> new BusinessException("El rol PROPIETARIO no está configurado"));
        user.setRol(role);
        user.setClave(passwordEncoder.encode(user.getClave()));


        return userRepository.save(user);
    }

}
