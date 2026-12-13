package com.pragma.usuarios.usecase.createowner;

import com.pragma.usuarios.model.constants.ErrorMessages;
import com.pragma.usuarios.model.constants.RoleNames;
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
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;


    public User execute(User user) {

        LocalDate today = LocalDate.now();

        if (Period.between(user.getFechaNacimiento(), today).getYears() < MIN_AGE) {
            throw new BusinessException(ErrorMessages.USER_UNDERAGE);
        }


        if (userRepository.existsByCorreo(user.getCorreo())) {
            throw new UserAlreadyExistsException(ErrorMessages.EMAIL_ALREADY_EXISTS);
        }

        if (userRepository.existsByDocumento(user.getDocumento())) {
            throw new UserAlreadyExistsException(ErrorMessages.DOCUMENT_ALREADY_EXISTS);
        }

        Role role = roleRepository.findByNombre(RoleNames.PROPIETARIO).orElseThrow(() -> new BusinessException(ErrorMessages.OWNER_ROLE_NOT_CONFIGURED));
        user.setRol(role);
        user.setClave(passwordEncoder.encode(user.getClave()));


        return userRepository.save(user);
    }

}
