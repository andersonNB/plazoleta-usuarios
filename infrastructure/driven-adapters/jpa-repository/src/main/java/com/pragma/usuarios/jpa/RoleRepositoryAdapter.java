package com.pragma.usuarios.jpa;

import com.pragma.usuarios.jpa.entity.RoleData;
import com.pragma.usuarios.jpa.helper.AdapterOperations;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.role.gateways.RoleRepository;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class RoleRepositoryAdapter extends AdapterOperations<Role, RoleData, Long, RoleDataRepository> implements RoleRepository {

    public RoleRepositoryAdapter(RoleDataRepository repository, ObjectMapper mapper) {
        /**
         *  Could be use mapper.mapBuilder if your domain model implement builder pattern
         *  super(repository, mapper, d -> mapper.mapBuilder(d,ObjectModel.ObjectModelBuilder.class).build());
         *  Or using mapper.map with the class of the object model
         */
        super(repository, mapper, d -> mapper.map(d, Role.class));
    }

    @Override
    public Optional<Role> findByNombre(String nombre) {

        return repository.findByNombre(nombre).map(this::toEntity);
    }
}
