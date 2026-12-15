package com.pragma.usuarios.usecase.createemployee;

import com.pragma.usuarios.model.validation.DomainValidator;
import com.pragma.usuarios.model.constants.ErrorMessages;
import com.pragma.usuarios.model.constants.RoleNames;
import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.ForbiddenException;
import com.pragma.usuarios.model.exception.UserAlreadyExistsException;
import com.pragma.usuarios.model.restaurant.gateways.RestaurantGateway;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.role.gateways.RoleRepository;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.PasswordEncoder;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class CreateEmployeeUseCase {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestaurantGateway restaurantGateway;


    public User execute(User user, Long idRestaurante, Long idPropietario) {

        user.validate();
        DomainValidator.requireNotNull(idRestaurante, ErrorMessages.RESTAURANT_REQUIRED);

        if (!restaurantGateway.isOwner(idRestaurante, idPropietario)) {
            throw new ForbiddenException(ErrorMessages.NOT_RESTAURANT_OWNER);
        }


        if (userRepository.existsByCorreo(user.getCorreo())) {
            throw new UserAlreadyExistsException(ErrorMessages.EMAIL_ALREADY_EXISTS);
        }


        if (userRepository.existsByDocumento(user.getDocumento())) {
            throw new UserAlreadyExistsException(ErrorMessages.DOCUMENT_ALREADY_EXISTS);
        }


        Role role = roleRepository.findByNombre(RoleNames.EMPLEADO)
                .orElseThrow(() -> new BusinessException(ErrorMessages.EMPLOYEE_ROLE_NOT_CONFIGURED));


        user.setRol(role);
        user.setClave(passwordEncoder.encode(user.getClave()));

        User saved = userRepository.save(user);

        restaurantGateway.registerEmployee(idRestaurante, saved.getId());

        return saved;

    }
}
