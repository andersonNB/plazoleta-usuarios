package com.pragma.usuarios.usecase.getuser;

import com.pragma.usuarios.model.constants.ErrorMessages;
import com.pragma.usuarios.model.exception.UserNotFoundException;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class GetUserUseCase {

    private final UserRepository userRepository;


    public User execute(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(ErrorMessages.USER_NOT_FOUND));
        return user;
    }

}
