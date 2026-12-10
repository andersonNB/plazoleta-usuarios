package com.pragma.usuarios.model.user.gateways;

import com.pragma.usuarios.model.user.User;

public interface TokenGenerator {

    String generate(User user);
}