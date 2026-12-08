package com.pragma.usuarios.jpa;

import com.pragma.usuarios.jpa.entity.RoleData;
import com.pragma.usuarios.model.role.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivecommons.utils.ObjectMapperImp;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

// Prueba el método propio del adaptador de roles: buscar por nombre y convertir RoleData -> Role.
@ExtendWith(MockitoExtension.class)
class RoleRepositoryAdapterTest {

    // Simula el repositorio de Spring Data para la tabla roles.
    @Mock
    private RoleDataRepository repository;

    // Helper: mapper real, porque aquí sí importa que la conversión a Role funcione.
    private RoleRepositoryAdapter adapter() {
        return new RoleRepositoryAdapter(repository, new ObjectMapperImp());
    }

    @Test
    void shouldReturnRoleMappedToDomainWhenNameExists() {
        // La fila sembrada en el paso 3.5 (seed) existe en la tabla roles.
        when(repository.findByNombre("PROPIETARIO"))
                .thenReturn(Optional.of(new RoleData(2L, "PROPIETARIO", "Dueño de restaurante")));

        Optional<Role> result = adapter().findByNombre("PROPIETARIO");

        // Debe llegar un Role de dominio (no RoleData) con los mismos datos.
        assertTrue(result.isPresent());
        assertEquals(2L, result.get().getId());
        assertEquals("PROPIETARIO", result.get().getNombre());
    }

    @Test
    void shouldReturnEmptyWhenNameDoesNotExist() {
        // Si olvidaste el seed, la tabla está vacía.
        when(repository.findByNombre("PROPIETARIO")).thenReturn(Optional.empty());

        // Optional vacío: el caso de uso decide qué hacer (lanza "El rol no existe"), el adaptador no.
        assertTrue(adapter().findByNombre("PROPIETARIO").isEmpty());
    }
}
