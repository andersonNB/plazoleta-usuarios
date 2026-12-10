package com.pragma.usuarios.api;

import com.pragma.usuarios.api.dto.CreateOwnerRequest;
import com.pragma.usuarios.api.dto.LoginRequest;
import com.pragma.usuarios.api.dto.LoginResponse;
import com.pragma.usuarios.api.dto.UserResponse;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.usecase.createowner.CreateOwnerUseCase;
import com.pragma.usuarios.usecase.getuser.GetUserUseCase;
import com.pragma.usuarios.usecase.login.LoginUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ApiRest {

    private final CreateOwnerUseCase createOwnerUseCase;
    private final GetUserUseCase getUserUseCase;
    private final LoginUseCase loginUseCase;


    @PostMapping(path = "/auth/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        String token = loginUseCase.execute(request.correo(), request.clave());

        return ResponseEntity.ok(new LoginResponse(token));
    }


    @PostMapping(path = "/usuarios/propietario")
    public ResponseEntity<UserResponse> createOwner(@Valid @RequestBody CreateOwnerRequest request) {


        User user = User.builder()
                .nombre(request.nombre())
                .apellido(request.apellido())
                .documento(request.documento())
                .celular(request.celular())
                .fechaNacimiento(request.fechaNacimiento())
                .correo(request.correo())
                .clave(request.clave())
                .build();

        User saved = createOwnerUseCase.execute(user);


        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(saved));
    }


    @GetMapping(path = "/usuarios/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable("id") Long id) {

        User findUser = getUserUseCase.execute(id);

        return ResponseEntity.ok(UserResponse.from(findUser));
    }

}
