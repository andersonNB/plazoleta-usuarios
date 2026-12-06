package com.pragma.usuarios.model.user.gateways;

public interface PasswordEncoder {

    String encode(String text);
}
