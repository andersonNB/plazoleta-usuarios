package com.pragma.usuarios.jpa;

import com.pragma.usuarios.jpa.entity.UserData;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

public interface UserDataRepository extends CrudRepository<UserData, Long>, QueryByExampleExecutor<UserData> {

    boolean existsByCorreo(String correo);

}
