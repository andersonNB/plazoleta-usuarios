package com.pragma.usuarios.jpa;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivecommons.utils.ObjectMapperImp;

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
}
