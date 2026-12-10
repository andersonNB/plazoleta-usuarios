package com.pragma.usuarios.security;

import com.pragma.usuarios.model.user.gateways.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BcryptPasswordEncoderAdapter implements PasswordEncoder {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public String encode(String text) {
        return passwordEncoder.encode(text);
    }

    @Override
    public boolean matches(String rawText, String encodedText) {
        return passwordEncoder.matches(rawText, encodedText);
    }
}
