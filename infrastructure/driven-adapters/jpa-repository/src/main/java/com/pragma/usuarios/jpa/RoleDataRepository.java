package com.pragma.usuarios.jpa;

import com.pragma.usuarios.jpa.entity.RoleData;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

import java.util.Optional;

public interface RoleDataRepository extends CrudRepository<RoleData, Long>, QueryByExampleExecutor<RoleData> {

    Optional<RoleData> findByNombre(String nombre);
}
