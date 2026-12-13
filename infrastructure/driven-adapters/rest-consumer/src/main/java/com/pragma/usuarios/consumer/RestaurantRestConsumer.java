package com.pragma.usuarios.consumer;

import com.pragma.usuarios.model.constants.ErrorMessages;
import com.pragma.usuarios.model.exception.ServiceUnavailableException;
import com.pragma.usuarios.model.restaurant.gateways.RestaurantGateway;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
public class RestaurantRestConsumer implements RestaurantGateway {

    private static final String RESTAURANT_PATH = "/api/restaurantes/{id}";
    private static final String EMPLOYEES_PATH = "/api/restaurantes/{id}/empleados";
    private final RestClient restClient;

    @Override
    @CircuitBreaker(name = "plazoleta", fallbackMethod = "isOwnerFallback")
    public boolean isOwner(Long idRestaurante, Long idPropietario) {
        try {
            RestaurantApiResponse restaurant = restClient.get()
                    .uri(RESTAURANT_PATH, idRestaurante)
                    .retrieve()
                    .body(RestaurantApiResponse.class);
            return restaurant != null && idPropietario.equals(restaurant.idPropietario());
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        }
    }

    @Override
    @CircuitBreaker(name = "plazoleta", fallbackMethod = "registerEmployeeFallback")
    public void registerEmployee(Long idRestaurante, Long idEmpleado) {
        restClient.post()
                .uri(EMPLOYEES_PATH, idRestaurante)
                .body(new RegisterEmployeeApiRequest(idEmpleado))
                .retrieve()
                .toBodilessEntity();
    }

    private boolean isOwnerFallback(Long idRestaurante, Long idPropietario, Throwable error) {
        throw new ServiceUnavailableException(ErrorMessages.FOOD_COURT_SERVICE_UNAVAILABLE);
    }

    private void registerEmployeeFallback(Long idRestaurante, Long idEmpleado, Throwable error) {
        throw new ServiceUnavailableException(ErrorMessages.FOOD_COURT_SERVICE_UNAVAILABLE);
    }
}
