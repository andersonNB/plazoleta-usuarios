package com.pragma.usuarios.api.constants;

public final class ValidationConstants {

    public static final String NAME_REQUIRED = "El nombre es obligatorio";
    public static final String LAST_NAME_REQUIRED = "El apellido es obligatorio";
    public static final String DOCUMENT_NUMERIC = "El documento debe ser numérico";
    public static final String EMAIL_REQUIRED = "El correo es obligatorio";
    public static final String PASSWORD_REQUIRED = "La clave es obligatoria";
    public static final String RESTAURANT_REQUIRED = "El restaurante es obligatorio";
    public static final String INVALID_DATA = "Datos invalidos";

    public static final String ONLY_NUMBERS = "^\\d+$";
    public static final String PHONE = "^\\+?\\d{1,12}$";

    private ValidationConstants() {
    }
}
