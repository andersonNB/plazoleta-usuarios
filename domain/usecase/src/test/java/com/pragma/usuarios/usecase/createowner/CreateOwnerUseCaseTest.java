package com.pragma.usuarios.usecase.createowner;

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

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Activa las anotaciones de Mockito (@Mock, @InjectMocks) en esta clase. Sin Spring ni BD: test unitario puro.
@ExtendWith(MockitoExtension.class)
class CreateOwnerUseCaseTest {

    // Valores fijos reutilizados en varios tests: si cambian, se cambian en un solo lugar.
    private static final String EMAIL = "ana@mail.com";
    private static final String RAW_PASSWORD = "1234";      // la clave tal como la escribe el usuario
    private static final String ENCODED_PASSWORD = "hash";  // lo que "devuelve" el encoder falso
    private static final String OWNER_ROLE = "PROPIETARIO"; // el nombre que el caso de uso debe buscar

    // Gateways falsos: tienen todos los métodos, pero sin configurar devuelven false / null / Optional.empty().
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    // El caso de uso REAL (el que probamos). Mockito le pasa los 3 mocks de arriba por el constructor.
    @InjectMocks
    private CreateOwnerUseCase useCase;

    // Arma el usuario de entrada como llegaría del DTO: con todos sus datos y SIN rol (HU-1 c1 no lo pide).
    // Recibe la fecha de nacimiento porque es lo único que cambia entre tests.
    private User buildUser(LocalDate birthDate) {
        return User.builder()
                .nombre("Ana")
                .apellido("Gomez")
                .documento("123456")
                .celular("+573005698325")
                .correo(EMAIL)
                .clave(RAW_PASSWORD)
                .fechaNacimiento(birthDate)
                .build();
    }

    // Configura los mocks para que TODAS las reglas pasen y el caso de uso llegue hasta save.
    // Solo lo usan los tests que esperan que se guarde; los de error configuran menos (Mockito estricto).
    private void mockHappyPath() {
        // El rol que "está en la BD". Se construye a mano porque no hay BD.
        Role ownerRole = Role.builder().id(2L).nombre(OWNER_ROLE).descripcion("Propietario").build();
        // Regla R8: el correo NO existe todavía, así que se puede registrar.
        when(userRepository.existsByCorreo(EMAIL)).thenReturn(false);
        // Regla R6: al buscar "PROPIETARIO" la BD lo encuentra. Optional.of = "sí existe".
        when(roleRepository.findByNombre(OWNER_ROLE)).thenReturn(Optional.of(ownerRole));
        // Regla R7: el encoder convierte "1234" en "hash". Así sabemos qué valor esperar luego.
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        // save devuelve el mismo usuario que recibe, como haría la BD real (sin el id autogenerado).
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldSaveOwnerWithOwnerRoleAndEncodedPassword() {
        // Arrange
        // Adulto de 30 años: pasa la regla de edad (R5) con margen.
        User user = buildUser(LocalDate.now().minusYears(30));
        // Todas las demás reglas también pasan.
        mockHappyPath();

        // Act
        // Ejecutamos el caso de uso real y guardamos lo que devuelve para revisarlo al final.
        User result = useCase.execute(user);

        // Assert
        // El captor "atrapa" el objeto exacto que el caso de uso le pasó a save (como fn.mock.calls[0][0] en Jest).
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        // verify comprueba que save se llamó (una vez) y, de paso, llena el captor.
        verify(userRepository).save(captor.capture());
        // El usuario que realmente se iba a guardar en la BD.
        User saved = captor.getValue();
        // R6: el rol lo asignó el sistema, aunque el usuario de entrada no traía rol.
        assertEquals(OWNER_ROLE, saved.getRol().getNombre());
        // R7: se guarda el hash, nunca la clave original "1234".
        assertEquals(ENCODED_PASSWORD, saved.getClave());
        // El caso de uso devuelve lo que guardó el repositorio (Pitest detectó que nadie lo revisaba).
        assertSame(saved, result);
    }

    @Test
    void shouldThrowAndNotSaveWhenUserIsUnderage() {
        // Arrange
        // 17 años: no cumple R5.
        // No hay ningún when: el caso de uso se corta en la primera regla y nunca llama a los gateways.
        User user = buildUser(LocalDate.now().minusYears(17));

        // Act + Assert
        // La lambda () -> ... deja que assertThrows ejecute el método y atrape la excepción esperada.
        assertThrows(BusinessException.class, () -> useCase.execute(user));
        // Lo más importante: un menor de edad nunca llega a la BD.
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldSaveWhenUserTurns18Today() {
        // Arrange
        // Caso borde: cumple 18 exactamente hoy. Detecta si alguien cambia "< 18" por "<= 18".
        User user = buildUser(LocalDate.now().minusYears(18));
        // Como sí debe guardarse, todas las reglas tienen que pasar.
        mockHappyPath();

        // Act
        useCase.execute(user);

        // Assert
        // Basta con comprobar que se guardó: el detalle del rol y la clave ya lo cubre el primer test.
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldThrowAndNotSaveWhenEmailAlreadyExists() {
        // Arrange
        // Adulto: pasa R5 y llega a la regla del correo.
        User user = buildUser(LocalDate.now().minusYears(30));
        // R8: el correo YA está registrado. Solo se configura esto porque el método se corta aquí.
        when(userRepository.existsByCorreo(EMAIL)).thenReturn(true);

        // Act + Assert
        // Debe ser la subclase específica: el advisor la convertirá en 409 (no en 400).
        assertThrows(UserAlreadyExistsException.class, () -> useCase.execute(user));
        // No se guarda un usuario duplicado.
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowAndNotSaveWhenOwnerRoleIsNotConfigured() {
        // Arrange
        // Adulto: pasa R5.
        User user = buildUser(LocalDate.now().minusYears(30));
        // Correo libre: pasa R8 y llega a buscar el rol.
        when(userRepository.existsByCorreo(EMAIL)).thenReturn(false);
        // El rol no está en la BD (se olvidó el seed). Optional.empty = "no existe".
        when(roleRepository.findByNombre(OWNER_ROLE)).thenReturn(Optional.empty());

        // Act + Assert
        // orElseThrow del caso de uso debe lanzar la excepción de negocio.
        assertThrows(BusinessException.class, () -> useCase.execute(user));
        // Sin rol, no se guarda nada.
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowAndNotSaveWhenDocumentAlreadyExists() {
        // HU-1 c3: el correo está libre, pero el documento ya es de otro usuario.
        User user = buildUser(LocalDate.now().minusYears(30));
        when(userRepository.existsByCorreo(EMAIL)).thenReturn(false);
        when(userRepository.existsByDocumento("123456")).thenReturn(true);

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class, () -> useCase.execute(user));

        assertEquals("El documento ya está registrado", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenBirthDateIsMissingOrDataIsInvalid() {
        // Sin fecha antes daba NullPointerException en el caso de uso; ahora es un error de negocio claro.
        User withoutBirthDate = buildUser(null);
        User withoutName = buildUser(LocalDate.now().minusYears(30)).toBuilder().nombre(" ").build();

        assertThrows(BusinessException.class, () -> useCase.execute(withoutBirthDate));
        assertThrows(BusinessException.class, () -> useCase.execute(withoutName));
        verify(userRepository, never()).save(any());
    }
}
