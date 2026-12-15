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

    public static final String NAME_REQUIRED = "El nombre es obligatorio";
    public static final String LAST_NAME_REQUIRED = "El apellido es obligatorio";
    public static final String DOCUMENT_REQUIRED = "El documento es obligatorio";
    public static final String DOCUMENT_NUMERIC = "El documento debe ser numérico";
    public static final String PHONE_REQUIRED = "El celular es obligatorio";
    public static final String PHONE_FORMAT = "El celular debe tener máximo 13 caracteres y puede iniciar con +";
    public static final String EMAIL_REQUIRED = "El correo es obligatorio";
    public static final String EMAIL_FORMAT = "El correo no es válido";
    public static final String PASSWORD_REQUIRED = "La clave es obligatoria";
    public static final String BIRTH_DATE_REQUIRED = "La fecha de nacimiento es obligatoria";
    public static final String RESTAURANT_REQUIRED = "El restaurante es obligatorio";

    private ErrorMessages() {
    }
}
