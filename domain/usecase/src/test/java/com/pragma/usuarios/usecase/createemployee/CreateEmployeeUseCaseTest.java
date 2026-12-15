package com.pragma.usuarios.usecase.createemployee;

import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.ForbiddenException;
import com.pragma.usuarios.model.exception.UserAlreadyExistsException;
import com.pragma.usuarios.model.restaurant.gateways.RestaurantGateway;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// HU-6: R2 rol EMPLEADO fijo, R4 solo para SU restaurante (pregunta a Plazoleta), R5 correo único.
@ExtendWith(MockitoExtension.class)
class CreateEmployeeUseCaseTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RestaurantGateway restaurantGateway;

    @InjectMocks
    private CreateEmployeeUseCase useCase;

    private User employee() {
        return User.builder().nombre("Luis").apellido("Rojas").documento("123").celular("+573001112233")
                .correo("luis@mail.com").clave("1234").build();
    }

    @Test
    void shouldCreateEmployeeWithRoleEmpleadoAndRegisterItInRestaurant() {
        when(restaurantGateway.isOwner(5L, 7L)).thenReturn(true);
        when(userRepository.existsByCorreo("luis@mail.com")).thenReturn(false);
        when(roleRepository.findByNombre("EMPLEADO")).thenReturn(Optional.of(Role.builder().id(3L).nombre("EMPLEADO").build()));
        when(passwordEncoder.encode("1234")).thenReturn("$2a$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> ((User) inv.getArgument(0)).toBuilder().id(20L).build());

        User saved = useCase.execute(employee(), 5L, 7L);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("EMPLEADO", captor.getValue().getRol().getNombre());
        assertEquals("$2a$hash", captor.getValue().getClave());
        // La relación se registra en Plazoleta con el id que generó la BD.
        verify(restaurantGateway).registerEmployee(5L, 20L);
        assertEquals(20L, saved.getId());
    }

    @Test
    void shouldThrowForbiddenAndSaveNothingWhenRestaurantIsNotFromCaller() {
        when(restaurantGateway.isOwner(5L, 8L)).thenReturn(false);

        ForbiddenException ex = assertThrows(ForbiddenException.class, () -> useCase.execute(employee(), 5L, 8L));

        assertEquals("No eres el propietario de este restaurante", ex.getMessage());
        // Se valida ANTES de guardar: no queda un usuario huérfano.
        verifyNoInteractions(userRepository);
        verify(restaurantGateway, never()).registerEmployee(any(), any());
    }

    @Test
    void shouldThrowWhenEmailAlreadyExists() {
        when(restaurantGateway.isOwner(5L, 7L)).thenReturn(true);
        when(userRepository.existsByCorreo("luis@mail.com")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class, () -> useCase.execute(employee(), 5L, 7L));

        verify(userRepository, never()).save(any());
        verify(restaurantGateway, never()).registerEmployee(any(), any());
    }

    @Test
    void shouldThrowWhenDocumentAlreadyExists() {
        // HU-6 c4: el documento también es único para los empleados.
        when(restaurantGateway.isOwner(5L, 7L)).thenReturn(true);
        when(userRepository.existsByCorreo("luis@mail.com")).thenReturn(false);
        when(userRepository.existsByDocumento("123")).thenReturn(true);

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class,
                () -> useCase.execute(employee(), 5L, 7L));

        assertEquals("El documento ya está registrado", ex.getMessage());
        verify(userRepository, never()).save(any());
        verify(restaurantGateway, never()).registerEmployee(any(), any());
    }

    @Test
    void shouldThrowWhenEmployeeRoleIsNotConfigured() {
        // Falta el seed del rol EMPLEADO en la BD: error de negocio claro, sin guardar nada.
        when(restaurantGateway.isOwner(5L, 7L)).thenReturn(true);
        when(roleRepository.findByNombre("EMPLEADO")).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> useCase.execute(employee(), 5L, 7L));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldValidateBeforeCallingAnyGateway() {
        User invalid = employee().toBuilder().correo("no-es-un-correo").build();

        assertThrows(BusinessException.class, () -> useCase.execute(invalid, 5L, 7L));
        assertThrows(BusinessException.class, () -> useCase.execute(employee(), null, 7L));

        verifyNoInteractions(restaurantGateway, userRepository);
    }
}
