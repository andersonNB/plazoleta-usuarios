package com.pragma.usuarios.jpa;

import com.pragma.usuarios.jpa.entity.UserData;
import com.pragma.usuarios.jpa.helper.AdapterOperations;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepositoryAdapter extends AdapterOperations<User, UserData, Long, UserDataRepository> implements UserRepository
// implements ModelRepository from domain
{

    public UserRepositoryAdapter(UserDataRepository repository, ObjectMapper mapper) {
        super(repository, mapper, d -> mapper.map(d, User.class));
    }

    @Override
    public boolean existsByCorreo(String correo) {
        return repository.existsByCorreo(correo);
    }

}
