package com.pragma.usuarios.jpa.helper;

import com.pragma.usuarios.jpa.UserDataRepository;
import com.pragma.usuarios.jpa.UserRepositoryAdapter;
import com.pragma.usuarios.jpa.entity.RoleData;
import com.pragma.usuarios.jpa.entity.UserData;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.reactivecommons.utils.ObjectMapper;
import org.reactivecommons.utils.ObjectMapperImp;
import org.springframework.data.domain.Example;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Prueba las operaciones heredadas de AdapterOperations (save, findById, findAll...) usando UserRepositoryAdapter.
// El test generado por el scaffold usaba Object/"value"; al tipar el adaptador con User/UserData hay que reescribirlo.
class AdapterOperationsTest {

    // Mock: no queremos MySQL real en un test unitario; simulamos lo que respondería Spring Data.
    @Mock
    private UserDataRepository repository;

    // Mapper REAL (no mock): justamente queremos comprobar que la conversión UserData <-> User funciona.
    private final ObjectMapper objectMapper = new ObjectMapperImp();

    private UserRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        // Crea los @Mock de esta clase antes de cada test (equivale a @ExtendWith(MockitoExtension.class)).
        MockitoAnnotations.openMocks(this);
        // Construimos el adaptador a mano, igual que lo haría Spring inyectando sus dos dependencias.
        adapter = new UserRepositoryAdapter(repository, objectMapper);
    }

    // Helper: una fila tal como vendría de la tabla usuarios, con su rol (tabla roles) ya cargado.
    private UserData buildUserData() {
        RoleData rol = new RoleData(2L, "PROPIETARIO", "Dueño de restaurante");
        return new UserData(1L, "Ana", "Pérez", "123", "+573001112233",
                LocalDate.of(2000, 1, 1), "ana@mail.com", "hash", rol);
    }

    @Test
    void shouldConvertUserToDataSaveItAndConvertBackToDomain() {
        // Captor: atrapa el UserData que el adaptador le pasa al repositorio, para revisar la conversión de ida.
        ArgumentCaptor<UserData> captor = ArgumentCaptor.forClass(UserData.class);
        // Simula que MySQL guardó la fila y le asignó id 1.
        when(repository.save(any(UserData.class))).thenReturn(buildUserData());

        // Usuario de dominio SIN id (aún no existe en BD), con su rol, como lo deja el caso de uso.
        User user = User.builder().nombre("Ana").correo("ana@mail.com").clave("hash")
                .rol(Role.builder().id(2L).nombre("PROPIETARIO").build()).build();
        User result = adapter.save(user);

        // Ida (User -> UserData): el correo y el rol llegaron a la entidad JPA.
        verify(repository).save(captor.capture());
        assertEquals("ana@mail.com", captor.getValue().getCorreo());
        assertEquals(2L, captor.getValue().getRol().getId());
        // Vuelta (UserData -> User): el dominio recibe el id generado y el rol anidado convertido a Role.
        assertEquals(1L, result.getId());
        assertEquals("PROPIETARIO", result.getRol().getNombre());
        assertEquals(LocalDate.of(2000, 1, 1), result.getFechaNacimiento());
    }

    @Test
    void shouldFindByIdAndMapToDomain() {
        // Simula que la fila con id 1 existe.
        when(repository.findById(1L)).thenReturn(Optional.of(buildUserData()));

        Optional<User> result = adapter.findById(1L);

        // findById ahora devuelve Optional: primero comprobamos que la "caja" trae algo.
        assertTrue(result.isPresent());
        // Comprobamos un campo con @Column(name=...) para asegurar que el nombre Java se conserva al mapear.
        assertEquals("123", result.get().getDocumento());
        // El rol anidado también se convierte (RoleData -> Role) dentro del map.
        assertEquals("PROPIETARIO", result.get().getRol().getNombre());
    }

    @Test
    void shouldReturnEmptyWhenIdDoesNotExist() {
        // Simula que no hay fila con ese id.
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // Con .map, si no hay fila la caja sigue vacía: Optional.empty(), nunca null.
        // Esto es lo que permite al caso de uso hacer orElseThrow (y lanzar UserNotFoundException).
        assertTrue(adapter.findById(99L).isEmpty());
    }

    @Test
    void shouldFindAllAndMapEachRow() {
        // Dos filas en la tabla.
        when(repository.findAll()).thenReturn(List.of(buildUserData(), buildUserData()));

        List<User> result = adapter.findAll();

        // Cada UserData se convirtió a User.
        assertEquals(2, result.size());
        assertEquals("Ana", result.get(0).getNombre());
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldFindByExample() {
        // findByExample convierte el User de ejemplo a UserData y lo envuelve en Example; aceptamos cualquiera.
        when(repository.findAll(any(Example.class))).thenReturn(List.of(buildUserData()));

        List<User> result = adapter.findByExample(User.builder().correo("ana@mail.com").build());

        assertEquals(1, result.size());
    }
}
