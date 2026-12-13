package com.pragma.usuarios.consumer;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// MockWebServer hace de "Plazoleta falsa": probamos URL, método y JSON sin levantar el otro microservicio.
class RestaurantRestConsumerTest {

    private static MockWebServer mockWebServer;
    private static RestaurantRestConsumer consumer;

    @BeforeAll
    static void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        RestClient restClient = RestClient.builder().baseUrl(mockWebServer.url("/").toString()).build();
        consumer = new RestaurantRestConsumer(restClient);
    }

    @AfterAll
    static void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    private void enqueue(HttpStatus status, String json) {
        mockWebServer.enqueue(new MockResponse().setResponseCode(status.value())
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE).setBody(json));
    }

    @Test
    void shouldReturnTrueWhenRestaurantBelongsToOwner() throws InterruptedException {
        // JSON tal cual lo devuelve RestaurantResponse en Plazoleta (con campos que aquí no se declaran).
        enqueue(HttpStatus.OK, "{\"id\":5,\"nombre\":\"Sabor\",\"nit\":\"900\",\"idPropietario\":7}");

        assertTrue(consumer.isOwner(5L, 7L));

        RecordedRequest request = mockWebServer.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/restaurantes/5", request.getPath());
    }

    @Test
    void shouldReturnFalseWhenRestaurantBelongsToAnotherOwner() throws InterruptedException {
        enqueue(HttpStatus.OK, "{\"id\":5,\"idPropietario\":7}");

        assertFalse(consumer.isOwner(5L, 8L));
        mockWebServer.takeRequest();
    }

    @Test
    void shouldReturnFalseWhenRestaurantDoesNotExist() throws InterruptedException {
        enqueue(HttpStatus.NOT_FOUND, "{\"message\":\"El restaurante no existe\"}");

        assertFalse(consumer.isOwner(99L, 7L));
        mockWebServer.takeRequest();
    }

    @Test
    void shouldPostEmployeeToRestaurant() throws InterruptedException {
        enqueue(HttpStatus.CREATED, "{\"id\":1,\"idEmpleado\":20,\"idRestaurante\":5}");

        consumer.registerEmployee(5L, 20L);

        RecordedRequest request = mockWebServer.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/restaurantes/5/empleados", request.getPath());
        assertEquals("{\"idEmpleado\":20}", request.getBody().readUtf8());
    }
}
