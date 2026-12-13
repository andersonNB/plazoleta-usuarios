package com.pragma.usuarios.model.user.gateways;

import com.pragma.usuarios.model.user.User;

import java.util.Optional;

public interface UserRepository {


    User save(User user);

    boolean existsByCorreo(String correo);

    Optional<User> findById(Long id);


    Optional<User> findByCorreo(String correo);

    boolean existsByDocumento(String documento);
}
