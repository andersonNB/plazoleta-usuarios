package com.pragma.usuarios.model.user.gateways;

public interface PasswordEncoder {

    String encode(String text);

    boolean matches(String rawText, String encodedText);

}
