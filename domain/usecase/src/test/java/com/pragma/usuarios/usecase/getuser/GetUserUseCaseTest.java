package com.pragma.usuarios.usecase.getuser;

import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.UserNotFoundException;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Test unitario puro: Mockito reemplaza el gateway, no hay Spring ni BD.
@ExtendWith(MockitoExtension.class)
class GetUserUseCaseTest {

    // Id usado en todos los tests.
    private static final Long USER_ID = 1L;

    // Gateway falso: sin configurar, findById devolvería null (no Optional.empty), por eso siempre lo configuramos.
    @Mock
    private UserRepository userRepository;

    // El caso de uso REAL que probamos; recibe el mock por constructor.
    @InjectMocks
    private GetUserUseCase useCase;

    @Test
    void shouldReturnUserWhenItExists() {
        // Arrange
        // Usuario que "está en la BD".
        User stored = User.builder().id(USER_ID).nombre("Ana").build();
        // La BD lo encuentra: Optional.of = "sí existe".
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(stored));

        // Act
        User result = useCase.execute(USER_ID);

        // Assert
        // Devuelve exactamente el objeto que entregó el repositorio, sin copiarlo ni cambiarlo.
        assertSame(stored, result);
        // Se buscó con el id recibido (no con otro valor).
        verify(userRepository).findById(USER_ID);
    }

    @Test
    void shouldThrowUserNotFoundWhenUserDoesNotExist() {
        // Arrange
        // La BD no lo encuentra: Optional.empty = "no existe".
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        // Act + Assert
        // orElseThrow debe lanzar la excepción específica de "no encontrado".
        UserNotFoundException ex = assertThrows(UserNotFoundException.class, () -> useCase.execute(USER_ID));
        // El mensaje es el que verá el cliente en el JSON de error.
        assertEquals("Usuario no encontrado", ex.getMessage());
        // Es subclase de BusinessException: si no hay handler propio, el advisor igual la atrapa (400 y no 500).
        assertInstanceOf(BusinessException.class, ex);
    }
}
