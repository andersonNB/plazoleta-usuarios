package com.pragma.usuarios.usecase.login;

import com.pragma.usuarios.model.exception.InvalidCredentialsException;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.PasswordEncoder;
import com.pragma.usuarios.model.user.gateways.TokenGenerator;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// HU-5: R1 (login por correo y clave), R2 (credenciales correctas). Sin Spring ni JWT reales: todo con mocks.
@ExtendWith(MockitoExtension.class)
class LoginUseCaseTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenGenerator tokenGenerator;

    @InjectMocks
    private LoginUseCase useCase;

    private final User user = User.builder().id(1L).correo("ana@mail.com").clave("$2a$hash").build();

    @Test
    void shouldReturnTokenWhenCredentialsAreValid() {
        when(userRepository.findByCorreo("ana@mail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("1234", "$2a$hash")).thenReturn(true);
        when(tokenGenerator.generate(user)).thenReturn("token-falso");

        assertEquals("token-falso", useCase.execute("ana@mail.com", "1234"));
    }

    @Test
    void shouldThrowWhenPasswordIsWrong() {
        when(userRepository.findByCorreo("ana@mail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("mala", "$2a$hash")).thenReturn(false);

        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> useCase.execute("ana@mail.com", "mala"));

        assertEquals("Correo o clave incorrectos", ex.getMessage());
        verify(tokenGenerator, never()).generate(any());
    }

    @Test
    void shouldThrowSameMessageWhenEmailDoesNotExist() {
        when(userRepository.findByCorreo("nadie@mail.com")).thenReturn(Optional.empty());

        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> useCase.execute("nadie@mail.com", "1234"));

        // MISMO mensaje que con clave mala: no revela qué correos existen.
        assertEquals("Correo o clave incorrectos", ex.getMessage());
        verify(passwordEncoder, never()).matches(any(), any());
        verify(tokenGenerator, never()).generate(any());
    }
}
