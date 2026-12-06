package com.pragma.usuarios.model.role.gateways;

import com.pragma.usuarios.model.role.Role;

import java.util.Optional;

public interface RoleRepository {

    Optional<Role> findByNombre(String nombre);

}
