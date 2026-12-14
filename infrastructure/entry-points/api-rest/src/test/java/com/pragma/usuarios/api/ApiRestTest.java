package com.pragma.usuarios.api;

import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.InvalidCredentialsException;
import com.pragma.usuarios.model.exception.UserAlreadyExistsException;
import com.pragma.usuarios.model.exception.UserNotFoundException;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.exception.ForbiddenException;
import com.pragma.usuarios.model.exception.ServiceUnavailableException;
import com.pragma.usuarios.usecase.createclient.CreateClientUseCase;
import com.pragma.usuarios.usecase.createemployee.CreateEmployeeUseCase;
import com.pragma.usuarios.usecase.createowner.CreateOwnerUseCase;
import com.pragma.usuarios.usecase.getuser.GetUserUseCase;
import com.pragma.usuarios.usecase.login.LoginUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Test del entry point: levanta SOLO la capa web (TestConfig) y simula el caso de uso.
// Aquí no probamos reglas de negocio (eso es CreateOwnerUseCaseTest), sino HTTP: ruta, validaciones, status y JSON.
// HU-5: jwt.secret de prueba; los tokens se firman aquí con el mismo secreto que usa SecurityConfig.
@SpringBootTest(classes = TestConfig.class, properties = "jwt.secret=" + ApiRestTest.SECRET)
class ApiRestTest {

    static final String SECRET = "clave-secreta-de-pruebas-con-32-caracteres-o-mas";

    private static final String URL = "/api/usuarios/propietario";
    // {id} se reemplaza con el valor que se pasa en uri(GET_URL, id).
    private static final String GET_URL = "/api/usuarios/{id}";

    // Contexto web de Spring ya armado con ApiRest; el cliente de prueba se "conecta" a él sin abrir un puerto real.
    @Autowired
    private WebApplicationContext context;

    // @MockitoBean: mete un mock del caso de uso DENTRO del contexto de Spring.
    // Sin esto, ApiRest no arranca porque nadie le da su CreateOwnerUseCase (no hay BD ni adaptadores aquí).
    @MockitoBean
    private CreateOwnerUseCase createOwnerUseCase;

    // ApiRest ahora también necesita GetUserUseCase en su constructor: sin este mock el contexto no arranca.
    @MockitoBean
    private GetUserUseCase getUserUseCase;

    // HU-5: ApiRest ahora también recibe LoginUseCase.
    @MockitoBean
    private LoginUseCase loginUseCase;

    // HU-6: ApiRest ahora también recibe CreateEmployeeUseCase.
    @MockitoBean
    private CreateEmployeeUseCase createEmployeeUseCase;

    // HU-8: ApiRest ahora también recibe CreateClientUseCase.
    @MockitoBean
    private CreateClientUseCase createClientUseCase;

    // Cliente HTTP de pruebas: como hacer fetch() contra la API, pero en memoria.
    private RestTestClient client;

    @BeforeEach
    void setup() {
        // apply(springSecurity()): mete la cadena de filtros de seguridad en el MockMvc (sin esto, no hay 401/403).
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        // Por defecto, todas las peticiones van como ADMINISTRADOR: los tests de HU-1/HU-2 siguen igual.
        client = RestTestClient.bindTo(mvc).defaultHeader("Authorization", "Bearer " + token("ADMINISTRADOR")).build();
    }

    private MockMvc mvc;

    // Firma un JWT como lo haría Usuarios en el login: sub = id, claim "rol".
    static String token(String rol) {
        NimbusJwtEncoder encoder = NimbusJwtEncoder.withSecretKey(
                new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256")).build();
        JwtClaimsSet claims = JwtClaimsSet.builder().subject("1").claim("rol", rol)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(3600)).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    // Cliente "limpio", sin token por defecto: para probar 401 y el login.
    private RestTestClient anonymous() {
        return RestTestClient.bindTo(mvc).build();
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

    // ---------- GET /api/usuarios/{id} (HU-2: plazoleta consulta al usuario para validar que sea propietario) ----------

    @Test
    void shouldReturn200WithUserWhenIdExists() {
        // El mock responde como si el usuario 1 estuviera en la BD (con su clave encriptada y su rol).
        when(getUserUseCase.execute(1L)).thenReturn(User.builder()
                .id(1L).nombre("Ana").correo("ana@mail.com").clave("$2a$hash")
                .rol(Role.builder().nombre("PROPIETARIO").build()).build());

        // GET no lleva body: el id viaja en la URL y @PathVariable lo lee.
        client.get().uri(GET_URL, 1L)
                .exchange()
                .expectStatus().isOk()                                   // 200: lectura exitosa (no 302 FOUND)
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.rol").isEqualTo("PROPIETARIO")              // plazoleta usará este campo para validar el rol
                .jsonPath("$.clave").doesNotExist();                     // la clave tampoco sale al consultar

        // El id de la URL llegó convertido a Long al caso de uso.
        verify(getUserUseCase).execute(1L);
    }

    @Test
    void shouldReturn404WithMessageWhenUserDoesNotExist() {
        // El caso de uso no encuentra el id y lanza la excepción de "no existe".
        when(getUserUseCase.execute(999L)).thenThrow(new UserNotFoundException("Usuario no encontrado"));

        client.get().uri(GET_URL, 999L)
                .exchange()
                .expectStatus().isNotFound()                             // 404: su handler gana al de BusinessException
                .expectBody()
                .jsonPath("$.message").isEqualTo("Usuario no encontrado");
    }

    @Test
    void shouldReturn400AndNotCallUseCaseWhenIdIsNotANumber() {
        // "abc" no se puede convertir a Long: Spring rechaza antes de entrar al controller.
        client.get().uri("/api/usuarios/abc")
                .exchange()
                .expectStatus().isBadRequest();

        verify(getUserUseCase, never()).execute(any());
    }

    // ---------- HU-5: login y seguridad ----------

    @Test
    void shouldReturn200WithTokenWhenLoginIsValidWithoutToken() {
        when(loginUseCase.execute("admin@mail.com", "1234")).thenReturn("jwt-generado");

        // El login es público (permitAll): no lleva Authorization.
        anonymous().post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"correo\":\"admin@mail.com\",\"clave\":\"1234\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.token").isEqualTo("jwt-generado");
    }

    @Test
    void shouldReturn401WhenCredentialsAreWrong() {
        when(loginUseCase.execute("admin@mail.com", "mala"))
                .thenThrow(new InvalidCredentialsException("Credenciales inválidas"));

        anonymous().post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"correo\":\"admin@mail.com\",\"clave\":\"mala\"}")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.message").isEqualTo("Credenciales inválidas");
    }

    @Test
    void shouldReturn400WhenLoginFieldsAreMissing() {
        anonymous().post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{}")
                .exchange()
                .expectStatus().isBadRequest();
        verify(loginUseCase, never()).execute(any(), any());
    }

    @Test
    void shouldReturn401WhenCreatingOwnerWithoutToken() {
        anonymous().post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "ana@mail.com"))
                .exchange()
                .expectStatus().isUnauthorized();
        verify(createOwnerUseCase, never()).execute(any());
    }

    @Test
    void shouldReturn403WhenOwnerTriesToCreateOwner() {
        // R5: solo ADMINISTRADOR crea propietarios. Un PROPIETARIO autenticado recibe 403.
        anonymous().post().uri(URL)
                .header("Authorization", "Bearer " + token("PROPIETARIO"))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "ana@mail.com"))
                .exchange()
                .expectStatus().isForbidden();
        verify(createOwnerUseCase, never()).execute(any());
    }

    @Test
    void shouldReturn401WhenTokenIsInvalid() {
        anonymous().get().uri(GET_URL, 1L)
                .header("Authorization", "Bearer token-inventado")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void shouldAllowAnyAuthenticatedRoleToGetUser() {
        // Plazoleta consulta este endpoint con el token de quien llama (p. ej. un ADMINISTRADOR o PROPIETARIO).
        when(getUserUseCase.execute(1L)).thenReturn(User.builder().id(1L)
                .rol(Role.builder().nombre("PROPIETARIO").build()).build());

        anonymous().get().uri(GET_URL, 1L)
                .header("Authorization", "Bearer " + token("PROPIETARIO"))
                .exchange()
                .expectStatus().isOk();
    }

    // ---------- HU-6: POST /api/usuarios/empleado ----------

    private static final String EMPLOYEE_URL = "/api/usuarios/empleado";
    private static final String EMPLOYEE_JSON = """
            {"nombre":"Luis","apellido":"Rojas","documento":"123","celular":"+573001112233",
             "correo":"luis@mail.com","clave":"1234","idRestaurante":5}
            """;

    private RestTestClient.ResponseSpec postEmployee(String rol, String json) {
        return RestTestClient.bindTo(mvc).defaultHeader("Authorization", "Bearer " + token(rol)).build()
                .post().uri(EMPLOYEE_URL).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    @Test
    void shouldReturn201WhenOwnerCreatesEmployee() {
        when(createEmployeeUseCase.execute(any(User.class), eq(5L), eq(1L))).thenReturn(User.builder()
                .id(20L).nombre("Luis").correo("luis@mail.com").clave("$2a$hash")
                .rol(Role.builder().nombre("EMPLEADO").build()).build());

        postEmployee("PROPIETARIO", EMPLOYEE_JSON)
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(20)
                .jsonPath("$.rol").isEqualTo("EMPLEADO")
                .jsonPath("$.clave").doesNotExist();

        // No pide fecha de nacimiento (R1, R6) y el propietario sale del token (sub = 1).
        verify(createEmployeeUseCase).execute(any(User.class), eq(5L), eq(1L));
    }

    @Test
    void shouldReturn403WhenAdminTriesToCreateEmployee() {
        postEmployee("ADMINISTRADOR", EMPLOYEE_JSON).expectStatus().isForbidden();
        verify(createEmployeeUseCase, never()).execute(any(), any(), any());
    }

    @Test
    void shouldReturn400WhenRestaurantIsMissing() {
        postEmployee("PROPIETARIO", EMPLOYEE_JSON.replace(",\"idRestaurante\":5", ""))
                .expectStatus().isBadRequest();
        verify(createEmployeeUseCase, never()).execute(any(), any(), any());
    }

    @Test
    void shouldReturn403WhenRestaurantIsNotFromOwner() {
        when(createEmployeeUseCase.execute(any(User.class), eq(5L), eq(1L)))
                .thenThrow(new ForbiddenException("No eres el propietario de este restaurante"));

        postEmployee("PROPIETARIO", EMPLOYEE_JSON)
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.message").isEqualTo("No eres el propietario de este restaurante");
    }

    @Test
    void shouldReturn503WhenPlazoletaIsDown() {
        when(createEmployeeUseCase.execute(any(User.class), eq(5L), eq(1L)))
                .thenThrow(new ServiceUnavailableException("El servicio de plazoleta no está disponible"));

        postEmployee("PROPIETARIO", EMPLOYEE_JSON).expectStatus().isEqualTo(503);
    }

    @Test
    void shouldReturn409WhenDocumentAlreadyExists() {
        // El correo repetido y el documento repetido usan la misma excepción: los dos responden 409.
        when(createOwnerUseCase.execute(any(User.class)))
                .thenThrow(new UserAlreadyExistsException("El documento ya está registrado"));

        client.post().uri(URL).contentType(MediaType.APPLICATION_JSON)
                .body(body("123", "+573005698325", "ana@mail.com")).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.message").isEqualTo("El documento ya está registrado");
    }

    // ---------- HU-8: POST /api/usuarios/cliente (público) ----------

    private static final String CLIENT_URL = "/api/usuarios/cliente";
    private static final String CLIENT_JSON = """
            {"nombre":"Ana","apellido":"Pérez","documento":"123","celular":"+573001112233",
             "correo":"ana@mail.com","clave":"1234","idRol":1}
            """;

    private RestTestClient.ResponseSpec postClient(String json) {
        return anonymous().post().uri(CLIENT_URL).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    @Test
    void shouldReturn201WhenClientRegistersWithoutToken() {
        when(createClientUseCase.execute(any(User.class))).thenReturn(User.builder().id(30L).correo("ana@mail.com")
                .clave("$2a$hash").rol(Role.builder().nombre("CLIENTE").build()).build());

        postClient(CLIENT_JSON)
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(30)
                .jsonPath("$.rol").isEqualTo("CLIENTE")
                .jsonPath("$.clave").doesNotExist();

        // El "idRol" del JSON se ignora (el DTO no lo tiene): el User llega sin rol al caso de uso.
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(createClientUseCase).execute(captor.capture());
        assertNull(captor.getValue().getRol());
        assertEquals("123", captor.getValue().getDocumento());
    }

    @Test
    void shouldReturn400WhenClientDataIsInvalid() {
        postClient("{\"nombre\":\"Ana\"}").expectStatus().isBadRequest();
        postClient(CLIENT_JSON.replace("+573001112233", "+5730011122334")).expectStatus().isBadRequest();
        postClient(CLIENT_JSON.replace("ana@mail.com", "no-es-un-correo")).expectStatus().isBadRequest();
        postClient(CLIENT_JSON.replace("\"123\"", "\"ABC\"")).expectStatus().isBadRequest();
        verify(createClientUseCase, never()).execute(any());
    }

    @Test
    void shouldReturn409WhenClientEmailExists() {
        when(createClientUseCase.execute(any(User.class)))
                .thenThrow(new UserAlreadyExistsException("El correo ya está registrado"));

        postClient(CLIENT_JSON).expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.message").isEqualTo("El correo ya está registrado");
    }

    @Test
    void shouldKeepEmployeeCreationClosedForAnonymous() {
        // permitAll solo abre /cliente: crear empleado sigue exigiendo token.
        anonymous().post().uri(EMPLOYEE_URL).contentType(MediaType.APPLICATION_JSON).body(EMPLOYEE_JSON).exchange()
                .expectStatus().isUnauthorized();
        verify(createEmployeeUseCase, never()).execute(any(), any(), any());
    }
}
