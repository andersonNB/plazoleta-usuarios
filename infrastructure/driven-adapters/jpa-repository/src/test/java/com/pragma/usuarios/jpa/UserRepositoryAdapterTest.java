package com.pragma.usuarios.jpa;

import com.pragma.usuarios.jpa.entity.RoleData;
import com.pragma.usuarios.jpa.entity.UserData;
import com.pragma.usuarios.model.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivecommons.utils.ObjectMapperImp;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

// Prueba SOLO el método propio del adaptador (existsByCorreo); save/findById ya están en AdapterOperationsTest.
@ExtendWith(MockitoExtension.class)
class UserRepositoryAdapterTest {

    // Simula el repositorio que Spring Data implementa a partir del nombre del método.
    @Mock
    private UserDataRepository repository;

    // Helper: crea el adaptador con el mock y un mapper real (existsByCorreo no lo usa, pero el constructor lo pide).
    private UserRepositoryAdapter adapter() {
        return new UserRepositoryAdapter(repository, new ObjectMapperImp());
    }

    @Test
    void shouldReturnTrueWhenRepositorySaysEmailExists() {
        // Si la BD dice "sí existe"...
        when(repository.existsByCorreo("ana@mail.com")).thenReturn(true);

        // ...el adaptador debe pasar esa respuesta tal cual al caso de uso (delegar, no inventar).
        assertTrue(adapter().existsByCorreo("ana@mail.com"));
    }

    @Test
    void shouldReturnFalseWhenRepositorySaysEmailDoesNotExist() {
        // Caso contrario: el correo está libre.
        when(repository.existsByCorreo("nuevo@mail.com")).thenReturn(false);

        // Con los dos tests juntos se descarta un adaptador que devuelva siempre el mismo valor fijo.
        assertFalse(adapter().existsByCorreo("nuevo@mail.com"));
    }

    // ---------- HU-5: findByCorreo (lo usa el login) ----------

    @Test
    void shouldFindUserByEmailWithHashAndRole() {
        RoleData role = new RoleData();
        role.setNombre("ADMINISTRADOR");
        UserData data = new UserData();
        data.setId(1L);
        data.setCorreo("admin@mail.com");
        data.setClave("$2a$hash");
        data.setRol(role);
        when(repository.findByCorreo("admin@mail.com")).thenReturn(Optional.of(data));

        Optional<User> user = adapter().findByCorreo("admin@mail.com");

        // El login necesita el hash (para matches) y el rol (para el token).
        assertTrue(user.isPresent());
        assertEquals("$2a$hash", user.get().getClave());
        assertEquals("ADMINISTRADOR", user.get().getRol().getNombre());
    }

    @Test
    void shouldReturnEmptyWhenEmailDoesNotExist() {
        when(repository.findByCorreo("nadie@mail.com")).thenReturn(Optional.empty());

        assertTrue(adapter().findByCorreo("nadie@mail.com").isEmpty());
    }

    // ---------- Documento único (HU-1 c3) ----------

    @Test
    void shouldDelegateDocumentExistenceToRepository() {
        when(repository.existsByDocumento("123")).thenReturn(true);
        when(repository.existsByDocumento("456")).thenReturn(false);

        // Los dos valores: descarta un adaptador que devuelva siempre lo mismo.
        assertTrue(adapter().existsByDocumento("123"));
        assertFalse(adapter().existsByDocumento("456"));
    }
}
