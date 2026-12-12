package com.pragma.usuarios.model.restaurant.gateways;

public interface RestaurantGateway {


    boolean isOwner(Long idRestaurant, Long idPropietario);

    void registerEmployee(Long idRestaurante, Long idEmpleado);


}
