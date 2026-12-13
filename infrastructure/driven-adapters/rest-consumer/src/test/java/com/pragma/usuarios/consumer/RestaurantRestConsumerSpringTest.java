package com.pragma.usuarios.consumer;

import com.pragma.usuarios.consumer.config.RestConsumerConfig;
import com.pragma.usuarios.model.exception.ServiceUnavailableException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Este test SÍ levanta Spring: @CircuitBreaker solo funciona a través del proxy que crea Spring.
// Usa el RestClient real de RestConsumerConfig contra un servidor falso.
@SpringBootTest(classes = RestaurantRestConsumerSpringTest.Config.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class RestaurantRestConsumerSpringTest {

    @Configuration
    @EnableAutoConfiguration
    @Import({RestConsumerConfig.class, RestaurantRestConsumer.class})
    static class Config {
    }

    private static final MockWebServer SERVER = new MockWebServer();

    @Autowired
    private RestaurantRestConsumer consumer;

    // Pone la URL del servidor falso donde la app real leería adapter.restconsumer.url del yaml.
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("adapter.restconsumer.url", () -> "http://localhost:" + SERVER.getPort());
    }

    @AfterAll
    static void tearDown() throws IOException {
        SERVER.shutdown();
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private void enqueue(int status, String json) {
        SERVER.enqueue(new MockResponse().setResponseCode(status)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE).setBody(json));
    }

    @Test
    void shouldForwardCallerTokenToTheOtherService() throws InterruptedException {
        // Simula la petición entrante con el token del usuario.
        MockHttpServletRequest incoming = new MockHttpServletRequest();
        incoming.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-de-prueba");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(incoming));
        enqueue(200, "{\"id\":5,\"idPropietario\":7}");

        consumer.isOwner(5L, 7L);

        // Sin el interceptor conectado en getRestClient, este header no viaja y el otro servicio responde 401.
        RecordedRequest request = SERVER.takeRequest();
        assertEquals("Bearer token-de-prueba", request.getHeader(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void shouldNotSendAuthorizationWhenThereIsNoIncomingRequest() throws InterruptedException {
        enqueue(200, "{\"id\":5,\"idPropietario\":7}");

        consumer.isOwner(5L, 7L);

        assertNull(SERVER.takeRequest().getHeader(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void shouldUseFallbackWhenOwnerCheckFails() throws InterruptedException {
        // Plazoleta falla: el fallback lo traduce a la excepción que termina en 503.
        enqueue(500, "{}");

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class, () -> consumer.isOwner(5L, 7L));

        assertEquals("El servicio de plazoleta no está disponible", ex.getMessage());
        SERVER.takeRequest();
    }

    @Test
    void shouldUseFallbackWhenRegisterEmployeeFails() throws InterruptedException {
        enqueue(500, "{}");

        assertThrows(ServiceUnavailableException.class, () -> consumer.registerEmployee(5L, 20L));
        SERVER.takeRequest();
    }
}
