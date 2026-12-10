package com.pragma.usuarios.usecase.login;

import com.pragma.usuarios.model.exception.InvalidCredentialsException;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.PasswordEncoder;
import com.pragma.usuarios.model.user.gateways.TokenGenerator;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class LoginUseCase {

    private static final String INVALID_CREDENTIALS = "Correo o clave incorrectos";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenGenerator tokenGenerator;


    public String execute(String correo, String clave) {


        User user = userRepository.findByCorreo(correo).orElseThrow(() -> new InvalidCredentialsException(INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(clave, user.getClave())) {
            throw new InvalidCredentialsException(INVALID_CREDENTIALS);
        }

        return tokenGenerator.generate(user);

    }

}
