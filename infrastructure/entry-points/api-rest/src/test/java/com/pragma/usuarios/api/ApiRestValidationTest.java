package com.pragma.usuarios.api;

import com.pragma.usuarios.model.restaurant.gateways.RestaurantGateway;
import com.pragma.usuarios.model.role.Role;
import com.pragma.usuarios.model.role.gateways.RoleRepository;
import com.pragma.usuarios.model.user.User;
import com.pragma.usuarios.model.user.gateways.PasswordEncoder;
import com.pragma.usuarios.model.user.gateways.TokenGenerator;
import com.pragma.usuarios.model.user.gateways.UserRepository;
import com.pragma.usuarios.usecase.createclient.CreateClientUseCase;
import com.pragma.usuarios.usecase.createemployee.CreateEmployeeUseCase;
import com.pragma.usuarios.usecase.createowner.CreateOwnerUseCase;
import com.pragma.usuarios.usecase.getuser.GetUserUseCase;
import com.pragma.usuarios.usecase.login.LoginUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

// Validaciones de punta a punta: controller, DTO, caso de uso y modelo REALES; solo los gateways son mocks.
// Comprueba que cada dato inválido termine en 400 con su mensaje, sin importar en qué capa se valide.
@SpringBootTest(classes = {TestConfig.class, CreateOwnerUseCase.class, CreateEmployeeUseCase.class, CreateClientUseCase.class,
        GetUserUseCase.class, LoginUseCase.class}, properties = "jwt.secret=" + ApiRestTest.SECRET)
class ApiRestValidationTest {

    private static final String COMMON = "'nombre':'Ana','apellido':'Pérez','documento':'123','celular':'+573001112233','correo':'ana@mail.com','clave':'1234'";
    private static final String OWNER = "{" + COMMON + ",'fechaNacimiento':'2000-01-01'}";
    private static final String EMPLOYEE = "{" + COMMON + ",'idRestaurante':5}";
    private static final String CLIENT = "{" + COMMON + "}";

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private UserRepository userRepository;
    @MockitoBean
    private RoleRepository roleRepository;
    @MockitoBean
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private TokenGenerator tokenGenerator;
    @MockitoBean
    private RestaurantGateway restaurantGateway;

    private MockMvc mvc;

    // Todo lo demás es válido: si algo falla, es por el dato que cambia cada caso.
    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(roleRepository.findByNombre(anyString())).thenReturn(Optional.of(Role.builder().nombre("X").build()));
        when(restaurantGateway.isOwner(anyLong(), anyLong())).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private RestTestClient.ResponseSpec post(String uri, String rol, String json) {
        return RestTestClient.bindTo(mvc).defaultHeader("Authorization", "Bearer " + ApiRestTest.token(rol)).build()
                .post().uri(uri).contentType(MediaType.APPLICATION_JSON).body(json.replace('\'', '"')).exchange();
    }

    private void expect400(RestTestClient.ResponseSpec response, String message) {
        response.expectStatus().isBadRequest().expectBody().jsonPath("$.message").isEqualTo(message);
    }

    // Reglas comunes: las mismas para propietario, empleado y cliente.
    @ParameterizedTest
    @CsvSource(delimiter = ';', quoteCharacter = '`', value = {
            "'nombre':'Ana' ; 'nombre':null ; El nombre es obligatorio",
            "'nombre':'Ana' ; 'nombre':' ' ; El nombre es obligatorio",
            "'apellido':'Pérez' ; 'apellido':'' ; El apellido es obligatorio",
            "'documento':'123' ; 'documento':null ; El documento es obligatorio",
            "'documento':'123' ; 'documento':'ABC' ; El documento debe ser numérico",
            "'celular':'+573001112233' ; 'celular':null ; El celular es obligatorio",
            "'celular':'+573001112233' ; 'celular':'+5730011122334' ; El celular debe tener máximo 13 caracteres y puede iniciar con +",
            "'correo':'ana@mail.com' ; 'correo':null ; El correo es obligatorio",
            "'correo':'ana@mail.com' ; 'correo':'no-es-un-correo' ; El correo no es válido",
            "'correo':'ana@mail.com' ; 'correo':'ana@' ; El correo no es válido",
            "'correo':'ana@mail.com' ; 'correo':'a na@mail.com' ; El correo no es válido",
            "'clave':'1234' ; 'clave':'' ; La clave es obligatoria"})
    void shouldReject400InvalidUser(String field, String replacement, String message) {
        expect400(post("/api/usuarios/propietario", "ADMINISTRADOR", OWNER.replace(field, replacement)), message);
        expect400(post("/api/usuarios/empleado", "PROPIETARIO", EMPLOYEE.replace(field, replacement)), message);
        expect400(post("/api/usuarios/cliente", "ADMINISTRADOR", CLIENT.replace(field, replacement)), message);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldReject400WhenOwnerBirthDateIsMissingOrUnderage() {
        expect400(post("/api/usuarios/propietario", "ADMINISTRADOR", CLIENT), "La fecha de nacimiento es obligatoria");
        expect400(post("/api/usuarios/propietario", "ADMINISTRADOR", OWNER.replace("2000", "2990")), "El usuario debe ser mayor de edad");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldReject400WhenEmployeeRestaurantIsMissing() {
        expect400(post("/api/usuarios/empleado", "PROPIETARIO", CLIENT), "El restaurante es obligatorio");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldReject400WhenLoginIsIncomplete() {
        post("/api/auth/login", "CLIENTE", "{'clave':'1234'}").expectStatus().isBadRequest();
        post("/api/auth/login", "CLIENTE", "{'correo':'ana@mail.com'}").expectStatus().isBadRequest();
        verify(tokenGenerator, never()).generate(any());
    }

    @Test
    void shouldAcceptValidRequestsForEachRole() {
        post("/api/usuarios/propietario", "ADMINISTRADOR", OWNER).expectStatus().isCreated();
        post("/api/usuarios/empleado", "PROPIETARIO", EMPLOYEE).expectStatus().isCreated();
        post("/api/usuarios/cliente", "ADMINISTRADOR", CLIENT.replace("ana@mail.com", "ana.p+1@mail.com.co")).expectStatus().isCreated();
        verify(userRepository, times(3)).save(any(User.class));
    }
}
