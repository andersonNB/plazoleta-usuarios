package com.pragma.usuarios.model.constants;

public final class ErrorMessages {

    public static final String USER_UNDERAGE = "El usuario debe ser mayor de edad";
    public static final String EMAIL_ALREADY_EXISTS = "El correo ya está registrado";
    public static final String USER_NOT_FOUND = "Usuario no encontrado";
    public static final String INVALID_CREDENTIALS = "Credenciales inválidas";
    public static final String OWNER_ROLE_NOT_CONFIGURED = "El rol PROPIETARIO no está configurado";
    public static final String EMPLOYEE_ROLE_NOT_CONFIGURED = "El rol EMPLEADO no está configurado";
    public static final String NOT_RESTAURANT_OWNER = "No eres el propietario de este restaurante";
    public static final String FOOD_COURT_SERVICE_UNAVAILABLE = "El servicio de plazoleta no está disponible";
    public static final String DOCUMENT_ALREADY_EXISTS = "El documento ya está registrado";
    public static final String CLIENT_ROLE_NOT_CONFIGURED = "El rol CLIENTE no está configurado";

    private ErrorMessages() {
    }
}
