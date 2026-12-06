package com.pragma.usuarios.model.user.gateways;

import com.pragma.usuarios.model.user.User;

public interface UserRepository {


    User save(User user);

    boolean existsByCorreo(String correo);

}
