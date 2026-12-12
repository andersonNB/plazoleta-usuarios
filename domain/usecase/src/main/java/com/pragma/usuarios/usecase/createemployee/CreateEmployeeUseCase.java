package com.pragma.usuarios.usecase.createemployee;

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

    private static final String EMPLOYEE_ROLE = "EMPLEADO";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestaurantGateway restaurantGateway;


    public User execute(User user, Long idRestaurante, Long idPropietario) {

        if (!restaurantGateway.isOwner(idRestaurante, idPropietario)) {
            throw new ForbiddenException("No eres el propietario de este restaurante");
        }


        if (userRepository.existsByCorreo(user.getCorreo())) {
            throw new UserAlreadyExistsException("El correo ya está registrado");
        }


        Role role = roleRepository.findByNombre(EMPLOYEE_ROLE)
                .orElseThrow(() -> new BusinessException("El rol EMPLEADO no está configurado"));


        user.setRol(role);
        user.setClave(passwordEncoder.encode(user.getClave()));

        User saved = userRepository.save(user);

        restaurantGateway.registerEmployee(idRestaurante, saved.getId());

        return saved;

    }
}
