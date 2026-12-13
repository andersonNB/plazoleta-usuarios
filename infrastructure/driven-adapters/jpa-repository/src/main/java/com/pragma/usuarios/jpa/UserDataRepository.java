package com.pragma.usuarios.jpa;

import com.pragma.usuarios.jpa.entity.UserData;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

import java.util.Optional;

public interface UserDataRepository extends CrudRepository<UserData, Long>, QueryByExampleExecutor<UserData> {

    boolean existsByCorreo(String correo);

    Optional<UserData> findByCorreo(String correo);

    boolean existsByDocumento(String documento);

}
