package com.pragma.usuarios.api;

import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.UserAlreadyExistsException;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.usecase.createowner.CreateOwnerUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Test del entry point: levanta SOLO la capa web (TestConfig) y simula el caso de uso.
// Aquí no probamos reglas de negocio (eso es CreateOwnerUseCaseTest), sino HTTP: ruta, validaciones, status y JSON.
@SpringBootTest(classes = TestConfig.class)
class ApiRestTest {

    private static final String URL = "/api/usuarios/propietario";

    // Contexto web de Spring ya armado con ApiRest; el cliente de prueba se "conecta" a él sin abrir un puerto real.
    @Autowired
    private WebApplicationContext context;

    // @MockitoBean: mete un mock del caso de uso DENTRO del contexto de Spring.
    // Sin esto, ApiRest no arranca porque nadie le da su CreateOwnerUseCase (no hay BD ni adaptadores aquí).
    @MockitoBean
    private CreateOwnerUseCase createOwnerUseCase;

    // Cliente HTTP de pruebas: como hacer fetch() contra la API, pero en memoria.
    private RestTestClient client;

    @BeforeEach
    void setup() {
        client = RestTestClient.bindToApplicationContext(context).build();
    }

    // Helper: JSON válido de un adulto; cada test cambia solo el campo que le interesa.
    private String body(String documento, String celular, String correo) {
        return """
                {"nombre":"Ana","apellido":"Pérez","documento":"%s","celular":"%s",
                 "fechaNacimiento":"2000-01-01","correo":"%s","clave":"1234"}
                """.formatted(documento, celular, correo);
    }

    @Test
    void shouldReturn201WithUserDataWithoutPassword() {
        // El mock responde como si el caso de uso hubiera guardado: con id, rol y clave encriptada.
        when(createOwnerUseCase.execute(any(User.class))).thenReturn(User.builder()
                .id(1L).nombre("Ana").correo("ana@mail.com").clave("$2a$hash")
                .rol(Role.builder().nombre("PROPIETARIO").build()).build());

        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "ana@mail.com"))
                .exchange()
                .expectStatus().isCreated()                              // 201: se creó
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)                           // el id generado llega al cliente
                .jsonPath("$.rol").isEqualTo("PROPIETARIO")              // rol aplanado a texto (UserResponse.from)
                .jsonPath("$.clave").doesNotExist();                     // ¡la clave NUNCA sale en el JSON!
    }

    @Test
    void shouldReturn400AndNotCallUseCaseWhenPhoneIsTooLong() {
        // R3: 14 caracteres. @Valid lo rechaza antes de entrar al método del controller.
        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+5730056983251", "ana@mail.com"))
                .exchange()
                .expectStatus().isBadRequest();

        // Prueba de que la validación de FORMA cortó antes: el caso de uso ni se enteró.
        verify(createOwnerUseCase, never()).execute(any());
    }

    @Test
    void shouldReturn400WhenDocumentHasLetters() {
        // R4: documento solo numérico.
        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("ABC123", "+573005698325", "ana@mail.com"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturn400WhenEmailIsInvalid() {
        // R2: correo con formato inválido.
        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "no-es-un-correo"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturn400WhenRequiredFieldIsMissing() {
        // R1: falta todo menos el nombre → @NotBlank/@NotNull fallan.
        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"nombre\":\"Ana\"}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldPassRequestDataToUseCaseWithoutRole() {
        // Verifica la conversión DTO → User: el controller NO asigna rol (eso es del caso de uso, R6).
        when(createOwnerUseCase.execute(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "ana@mail.com"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.documento").isEqualTo("123")                // el dato del JSON llegó al User
                .jsonPath("$.fechaNacimiento").isEqualTo("2000-01-01")   // la fecha se leyó bien como LocalDate
                .jsonPath("$.rol").doesNotExist();                       // rol null → el controller no lo inventó
    }

    @Test
    void shouldReturn400WithMessageWhenUseCaseRejectsUnderage() {
        // El JSON es válido en FORMA, pero el caso de uso rompe una regla de NEGOCIO (R5) y lanza BusinessException.
        when(createOwnerUseCase.execute(any(User.class)))
                .thenThrow(new BusinessException("El usuario debe ser mayor de edad"));

        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "ana@mail.com"))
                .exchange()
                .expectStatus().isBadRequest()                                        // el advisor la convirtió en 400 (no 500)
                .expectBody()
                .jsonPath("$.message").isEqualTo("El usuario debe ser mayor de edad"); // y el cliente ve el motivo
    }

    @Test
    void shouldReturn409WhenEmailAlreadyExists() {
        // Correo repetido (R8): la subclase UserAlreadyExistsException debe dar 409 Conflict, no el 400 genérico.
        when(createOwnerUseCase.execute(any(User.class)))
                .thenThrow(new UserAlreadyExistsException("El correo ya está registrado"));

        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "ana@mail.com"))
                .exchange()
                .expectStatus().isEqualTo(409)                                        // Spring elige el handler MÁS específico
                .expectBody()
                .jsonPath("$.message").isEqualTo("El correo ya está registrado");
    }
}
