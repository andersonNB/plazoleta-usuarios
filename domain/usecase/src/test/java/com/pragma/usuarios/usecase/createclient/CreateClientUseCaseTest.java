package com.pragma.usuarios.usecase.createclient;

import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.UserAlreadyExistsException;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.role.gateways.RoleRepository;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.PasswordEncoder;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// HU-8: registro público. El rol CLIENTE lo fija el sistema; correo y documento son únicos.
@ExtendWith(MockitoExtension.class)
class CreateClientUseCaseTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CreateClientUseCase useCase;

    private User client() {
        return User.builder().nombre("Ana").apellido("Pérez").documento("123").celular("+573001112233")
                .correo("ana@mail.com").clave("1234").build();
    }

    @Test
    void shouldSaveClientWithRoleClienteAndEncodedPassword() {
        when(roleRepository.findByNombre("CLIENTE")).thenReturn(Optional.of(Role.builder().id(4L).nombre("CLIENTE").build()));
        when(passwordEncoder.encode("1234")).thenReturn("$2a$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        // Aunque el User llegue con otro rol, el sistema lo reemplaza por CLIENTE.
        User user = client();
        user.setRol(Role.builder().id(1L).nombre("ADMINISTRADOR").build());
        useCase.execute(user);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("CLIENTE", captor.getValue().getRol().getNombre());
        assertEquals("$2a$hash", captor.getValue().getClave());
    }

    @Test
    void shouldThrowWhenEmailAlreadyExists() {
        when(userRepository.existsByCorreo("ana@mail.com")).thenReturn(true);

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class, () -> useCase.execute(client()));

        assertEquals("El correo ya está registrado", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenDocumentAlreadyExists() {
        when(userRepository.existsByDocumento("123")).thenReturn(true);

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class, () -> useCase.execute(client()));

        assertEquals("El documento ya está registrado", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenClientRoleIsNotConfigured() {
        when(roleRepository.findByNombre("CLIENTE")).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> useCase.execute(client()));

        assertEquals("El rol CLIENTE no está configurado", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldValidateBeforeCallingAnyGateway() {
        User invalid = client().toBuilder().documento("ABC").build();

        BusinessException ex = assertThrows(BusinessException.class, () -> useCase.execute(invalid));

        assertEquals("El documento debe ser numérico", ex.getMessage());
        verifyNoInteractions(userRepository, roleRepository, passwordEncoder);
    }
}
