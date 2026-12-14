package com.pragma.usuarios.api;

import com.pragma.usuarios.api.dto.*;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.usecase.createclient.CreateClientUseCase;
import com.pragma.usuarios.usecase.createemployee.CreateEmployeeUseCase;
import com.pragma.usuarios.usecase.createowner.CreateOwnerUseCase;
import com.pragma.usuarios.usecase.getuser.GetUserUseCase;
import com.pragma.usuarios.usecase.login.LoginUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ApiRest {

    private final CreateOwnerUseCase createOwnerUseCase;
    private final GetUserUseCase getUserUseCase;
    private final LoginUseCase loginUseCase;
    private final CreateEmployeeUseCase createEmployeeUseCase;
    private final CreateClientUseCase createClientUseCase;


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

    @PostMapping(path = "/usuarios/empleado")
    public ResponseEntity<UserResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request, @AuthenticationPrincipal Jwt jwt) {

        User user = User.builder()
                .nombre(request.nombre())
                .apellido(request.apellido())
                .documento(request.documento())
                .celular(request.celular())
                .correo(request.correo())
                .clave(request.clave())
                .build();

        User saved = createEmployeeUseCase.execute(user, request.idRestaurante(), Long.valueOf(jwt.getSubject()));


        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(saved));
    }


    @PostMapping(path = "/usuarios/cliente")
    public ResponseEntity<UserResponse> createClient(@Valid @RequestBody CreateClientRequest request) {

        User user = User.builder()
                .nombre(request.nombre())
                .apellido(request.apellido())
                .documento(request.documento())
                .celular(request.celular())
                .correo(request.correo())
                .clave(request.clave())
                .build();


        User saved = createClientUseCase.execute(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(saved));

    }

}
